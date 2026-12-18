package com.casipong.worshiphim.music.core.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class LiveAudioFormat(
    val sampleRateHz: Int,
    val bitDepthBits: Int
)

/**
 * Lightweight, allocation-free ring-buffer collector attached to [PcmGainAudioProcessor]
 * so currently playing tracks can compute BPM and sample rate from ExoPlayer's live PCM
 * without opening a second network connection.
 */
internal object LivePcmTempoTracker {

    private const val MAX_HOPS = 2_200
    private const val MIN_HOPS_FOR_BPM = 640
    private const val MAX_MONO_DECIMATED = 32_768
    private const val MONO_DECIMATION = 4

    private val lock = Any()
    private val ring = FloatArray(MAX_HOPS)
    private var writeIdx = 0
    private var count = 0
    private val monoRing = FloatArray(MAX_MONO_DECIMATED)
    private var monoWriteIdx = 0
    private var monoCount = 0
    private var monoDecimateCounter = 0
    private var sampleRateHz = 44_100
    private var channelCount = 2
    private var isFloatEncoding = false
    private var hopSamples = 512
    private var sumSq = 0.0
    private var sampleAccum = 0

    fun onFormat(sampleRate: Int, channels: Int, floatEncoding: Boolean) {
        synchronized(lock) {
            sampleRateHz = sampleRate.coerceAtLeast(8_000)
            channelCount = channels.coerceAtLeast(1)
            isFloatEncoding = floatEncoding
            hopSamples = (sampleRateHz / 86).coerceAtLeast(128)
            resetLocked()
        }
    }

    fun onReset() {
        synchronized(lock) { resetLocked() }
    }

    private fun resetLocked() {
        writeIdx = 0
        count = 0
        monoWriteIdx = 0
        monoCount = 0
        monoDecimateCounter = 0
        sumSq = 0.0
        sampleAccum = 0
    }

    fun onPcmBuffer(input: ByteBuffer) {
        val dup = input.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        synchronized(lock) {
            val ch = channelCount
            if (isFloatEncoding) {
                while (dup.remaining() >= ch * 4) {
                    var mono = 0f
                    for (c in 0 until ch) mono += dup.float
                    accumulateSample(mono / ch)
                }
            } else {
                while (dup.remaining() >= ch * 2) {
                    var mono = 0f
                    for (c in 0 until ch) mono += dup.short.toFloat() / 32768f
                    accumulateSample(mono / ch)
                }
            }
        }
    }

    private fun accumulateSample(mono: Float) {
        monoDecimateCounter++
        if (monoDecimateCounter >= MONO_DECIMATION) {
            monoDecimateCounter = 0
            monoRing[monoWriteIdx] = mono
            monoWriteIdx = (monoWriteIdx + 1) % MAX_MONO_DECIMATED
            if (monoCount < MAX_MONO_DECIMATED) monoCount++
        }
        sumSq += mono * mono
        sampleAccum++
        if (sampleAccum >= hopSamples) {
            ring[writeIdx] = sqrt(sumSq / sampleAccum).toFloat()
            writeIdx = (writeIdx + 1) % MAX_HOPS
            if (count < MAX_HOPS) count++
            sumSq = 0.0
            sampleAccum = 0
        }
    }

    fun currentFormat(): LiveAudioFormat = synchronized(lock) {
        LiveAudioFormat(
            sampleRateHz = sampleRateHz,
            bitDepthBits = if (isFloatEncoding) 32 else 16
        )
    }

    fun snapshotEnvelope(): Pair<FloatArray, Float>? = synchronized(lock) {
        if (count < MIN_HOPS_FOR_BPM) return null
        val out = FloatArray(count)
        val start = if (count == MAX_HOPS) writeIdx else 0
        for (i in 0 until count) {
            out[i] = ring[(start + i) % MAX_HOPS]
        }
        val envRateHz = sampleRateHz.toFloat() / hopSamples.toFloat()
        out to envRateHz
    }

    fun snapshotDecimatedMono(): Pair<FloatArray, Int>? = synchronized(lock) {
        if (monoCount < 4_096) return null
        val out = FloatArray(monoCount)
        val start = if (monoCount == MAX_MONO_DECIMATED) monoWriteIdx else 0
        for (i in 0 until monoCount) {
            out[i] = monoRing[(start + i) % MAX_MONO_DECIMATED]
        }
        out to (sampleRateHz / MONO_DECIMATION).coerceAtLeast(2_000)
    }

    private const val MIN_BPM = 58f
    private const val MAX_BPM = 176f
    private const val PREFERRED_CENTER_BPM = 96f

    fun estimateBpmFromEnvelope(energies: FloatArray, envRateHz: Float): Int? {
        val n = energies.size
        val rawOnset = FloatArray(n)
        for (i in 1 until n) {
            rawOnset[i] = max(0f, ln(1f + 100f * energies[i]) - ln(1f + 100f * energies[i - 1]))
        }
        val halfWin = (envRateHz * 0.25f).toInt().coerceAtLeast(4)
        val onset = FloatArray(n)
        for (i in 0 until n) {
            val lo = (i - halfWin).coerceAtLeast(0)
            val hi = (i + halfWin).coerceAtMost(n - 1)
            var sum = 0f
            for (j in lo..hi) sum += rawOnset[j]
            onset[i] = max(0f, rawOnset[i] - sum / (hi - lo + 1))
        }
        val minLag = (envRateHz * 60f / MAX_BPM).toInt().coerceAtLeast(2)
        val maxLag = (envRateHz * 60f / MIN_BPM).toInt().coerceAtMost(n / 2 - 1)
        if (maxLag <= minLag) return null

        val corr = FloatArray(maxLag + 1)
        for (lag in minLag..maxLag) {
            var num = 0.0; var denA = 0.0; var denB = 0.0
            for (i in 0 until n - lag) {
                val a = onset[i].toDouble(); val b = onset[i + lag].toDouble()
                num += a * b; denA += a * a; denB += b * b
            }
            val denom = sqrt(denA * denB)
            corr[lag] = if (denom > 1e-9) (num / denom).toFloat() else 0f
        }
        var bestLag = minLag; var bestScore = Float.NEGATIVE_INFINITY
        for (lag in minLag..maxLag) {
            val bpm = envRateHz * 60f / lag.toFloat()
            val prior = exp(-0.5 * ((ln(bpm / PREFERRED_CENTER_BPM)) / 0.42).let { it * it }).toFloat()
            val h2 = if (lag * 2 <= maxLag) 0.45f * corr[lag * 2] else 0f
            val hHalf = if (lag / 2 >= minLag) 0.25f * corr[lag / 2] else 0f
            val score = (corr[lag] + h2 + hHalf) * prior
            if (score > bestScore) { bestScore = score; bestLag = lag }
        }
        if (bestScore <= 0.02f) return null

        val refinedLag = if (bestLag in (minLag + 1) until maxLag) {
            val denom = corr[bestLag - 1] - 2f * corr[bestLag] + corr[bestLag + 1]
            if (abs(denom) > 1e-6f) bestLag + 0.5f * (corr[bestLag - 1] - corr[bestLag + 1]) / denom else bestLag.toFloat()
        } else bestLag.toFloat()
        return (envRateHz * 60f / refinedLag).roundToInt().coerceIn(55, 180)
    }
}
