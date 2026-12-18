package com.casipong.worshiphim.music.core.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure-Kotlin musical key detector using a 12-bin Goertzel chromagram
 * matched against Krumhansl-Schmuckler major/minor pitch-class profiles.
 */
internal object AudioKeyDetector {

    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"
    )

    // Krumhansl-Kessler major & minor key profiles (starting at C = index 0)
    private val MAJOR_PROFILE = doubleArrayOf(
        6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88
    )
    private val MINOR_PROFILE = doubleArrayOf(
        6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17
    )

    private const val FRAME_SIZE = 2048
    private const val DECIMATION = 4
    private const val MAX_FRAMES = 24

    class ChromaAccumulator(sampleRateHz: Int) {
        private val effectiveRate = (sampleRateHz.coerceAtLeast(8_000) / DECIMATION).toDouble()
        private val frame = DoubleArray(FRAME_SIZE)
        private var framePos = 0
        private var decimateCounter = 0
        private val chroma = DoubleArray(12)
        private var framesProcessed = 0
        private val hann = DoubleArray(FRAME_SIZE) { i ->
            0.5 * (1.0 - cos(2.0 * PI * i / (FRAME_SIZE - 1)))
        }

        fun feed(mono: Float) {
            if (framesProcessed >= MAX_FRAMES) return
            decimateCounter++
            if (decimateCounter < DECIMATION) return
            decimateCounter = 0

            frame[framePos++] = mono.toDouble()
            if (framePos >= FRAME_SIZE) {
                accumulateFrame()
                framePos = 0
                framesProcessed++
            }
        }

        fun detectKey(): String? {
            if (framesProcessed < 3) return null
            val total = chroma.sum()
            if (total <= 1e-6) return null
            return matchKeyProfile(chroma)
        }

        private fun accumulateFrame() {
            val windowed = DoubleArray(FRAME_SIZE) { i -> frame[i] * hann[i] }
            // MIDI 36 (C2 ~65.4 Hz) through 83 (B5 ~987.8 Hz)
            for (midi in 36..83) {
                val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
                if (freq >= effectiveRate * 0.45) continue
                val energy = goertzelPower(windowed, freq, effectiveRate)
                chroma[midi % 12] += energy
            }
        }
    }

    fun detectKeyFromDecimatedMono(samples: FloatArray, effectiveSampleRateHz: Int): String? {
        if (samples.size < FRAME_SIZE * 2) return null
        val chroma = DoubleArray(12)
        val hann = DoubleArray(FRAME_SIZE) { i ->
            0.5 * (1.0 - cos(2.0 * PI * i / (FRAME_SIZE - 1)))
        }
        val step = ((samples.size - FRAME_SIZE) / MAX_FRAMES).coerceAtLeast(FRAME_SIZE)
        var pos = 0
        var frames = 0
        while (pos + FRAME_SIZE <= samples.size && frames < MAX_FRAMES) {
            val windowed = DoubleArray(FRAME_SIZE) { i -> samples[pos + i].toDouble() * hann[i] }
            for (midi in 36..83) {
                val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
                if (freq >= effectiveSampleRateHz * 0.45) continue
                chroma[midi % 12] += goertzelPower(windowed, freq, effectiveSampleRateHz.toDouble())
            }
            pos += step
            frames++
        }
        if (frames < 2 || chroma.sum() <= 1e-6) return null
        return matchKeyProfile(chroma)
    }

    private fun goertzelPower(samples: DoubleArray, targetFreq: Double, sampleRate: Double): Double {
        val omega = 2.0 * PI * targetFreq / sampleRate
        val coeff = 2.0 * cos(omega)
        var s0 = 0.0
        var s1 = 0.0
        var s2 = 0.0
        for (x in samples) {
            s0 = x + coeff * s1 - s2
            s2 = s1
            s1 = s0
        }
        return (s1 * s1 + s2 * s2 - coeff * s1 * s2).coerceAtLeast(0.0)
    }

    private fun matchKeyProfile(chroma: DoubleArray): String {
        var bestScore = Double.NEGATIVE_INFINITY
        var bestName = "C"
        for (root in 0 until 12) {
            val maj = pearsonCorrelation(chroma, MAJOR_PROFILE, root)
            if (maj > bestScore) {
                bestScore = maj
                bestName = NOTE_NAMES[root]
            }
            val min = pearsonCorrelation(chroma, MINOR_PROFILE, root)
            if (min > bestScore) {
                bestScore = min
                bestName = "${NOTE_NAMES[root]}m"
            }
        }
        return bestName
    }

    private fun pearsonCorrelation(chroma: DoubleArray, profile: DoubleArray, rootShift: Int): Double {
        var meanC = 0.0
        var meanP = 0.0
        for (i in 0 until 12) {
            meanC += chroma[(i + rootShift) % 12]
            meanP += profile[i]
        }
        meanC /= 12.0
        meanP /= 12.0

        var num = 0.0
        var denC = 0.0
        var denP = 0.0
        for (i in 0 until 12) {
            val dc = chroma[(i + rootShift) % 12] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-12) num / denom else 0.0
    }

    private val KEY_SEMITONES = mapOf(
        "C" to 0, "C#" to 1, "D" to 2, "Eb" to 3, "E" to 4, "F" to 5,
        "F#" to 6, "G" to 7, "Ab" to 8, "A" to 9, "Bb" to 10, "B" to 11
    )

    fun harmonicAndTempoBonus(seed: AudioAnalysisResult?, cand: AudioAnalysisResult?): Int {
        if (seed == null || cand == null) return 0
        var bonus = 0
        val seedBpm = seed.bpm
        val candBpm = cand.bpm
        if (seedBpm != null && candBpm != null) {
            val diff = kotlin.math.abs(seedBpm - candBpm)
            bonus += when {
                diff <= 8 -> 25
                diff <= 16 -> 12
                kotlin.math.abs(seedBpm * 2 - candBpm) <= 10 || kotlin.math.abs(candBpm * 2 - seedBpm) <= 10 -> 10
                diff >= 35 -> -15
                else -> 0
            }
        }
        val k1 = seed.musicalKey
        val k2 = cand.musicalKey
        if (k1 != null && k2 != null) {
            bonus += if (k1 == k2) 30 else if (isCompatibleKey(k1, k2)) 18 else 0
        }
        return bonus
    }

    private fun isCompatibleKey(k1: String, k2: String): Boolean {
        val r1 = KEY_SEMITONES[k1.removeSuffix("m")] ?: return false
        val r2 = KEY_SEMITONES[k2.removeSuffix("m")] ?: return false
        val m1 = k1.endsWith("m")
        val m2 = k2.endsWith("m")
        if (m1 != m2) return (m1 && (r1 + 3) % 12 == r2) || (m2 && (r2 + 3) % 12 == r1)
        val d = (r2 - r1 + 12) % 12
        return d == 5 || d == 7
    }
}
