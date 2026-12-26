package com.casipong.worshiphim.music.core.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Zero-latency stereo vocal-suppression processor that preserves sub-bass (< 150 Hz)
 * and high-frequency air (> 3.8 kHz) so backing tracks stay warm and full instead of hollow.
 */
@OptIn(UnstableApi::class)
class MinusOneDspAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var enabled: Boolean = false

    private var lowPassL = BiquadFilter()
    private var lowPassR = BiquadFilter()
    private var highAirMid = BiquadFilter()
    private var frameOutL = 0.0f
    private var frameOutR = 0.0f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8_000).toDouble()
        lowPassL.configureLowPass(sr, LOW_CROSSOVER_HZ)
        lowPassR.configureLowPass(sr, LOW_CROSSOVER_HZ)
        highAirMid.configureHighPass(sr, AIR_CROSSOVER_HZ)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val out = replaceOutputBuffer(remaining)
        if (!enabled || inputAudioFormat.channelCount != 2) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    val l = inputBuffer.short.toFloat() / 32768f
                    val r = inputBuffer.short.toFloat() / 32768f
                    processFrame(l, r)
                    out.putShort((frameOutL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                    out.putShort((frameOutR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 8) {
                    val l = inputBuffer.float
                    val r = inputBuffer.float
                    processFrame(l, r)
                    out.putFloat(frameOutL)
                    out.putFloat(frameOutR)
                }
            }
        }
        out.flip()
    }

    private fun processFrame(l: Float, r: Float) {
        val lowL = lowPassL.process(l)
        val lowR = lowPassR.process(r)
        val highL = l - lowL
        val highR = r - lowR

        val mid = 0.5f * (highL + highR)
        val side = 0.5f * (highL - highR)
        val airMid = highAirMid.process(mid)
        val vocalMid = mid - airMid

        val centerKeep = vocalMid * VOCAL_CENTER_RESIDUAL + airMid * AIR_CENTER_KEEP
        val stereoWidth = side * SIDE_GAIN
        frameOutL = softClip(lowL * BASS_WARMTH_GAIN + centerKeep + stereoWidth)
        frameOutR = softClip(lowR * BASS_WARMTH_GAIN + centerKeep - stereoWidth)
    }

    private fun softClip(x: Float): Float =
        if (x in -0.92f..0.92f) x else tanh(x.toDouble()).toFloat()

    @Deprecated("Deprecated in BaseAudioProcessor")
    override fun onFlush() = resetFilters()

    override fun onReset() = resetFilters()

    private fun resetFilters() {
        lowPassL.reset()
        lowPassR.reset()
        highAirMid.reset()
    }

    private class BiquadFilter {
        private var b0 = 1.0f; private var b1 = 0.0f; private var b2 = 0.0f
        private var a1 = 0.0f; private var a2 = 0.0f
        private var z1 = 0.0f; private var z2 = 0.0f

        fun configureLowPass(sampleRate: Double, cutoffHz: Double) {
            val w0 = 2.0 * PI * cutoffHz / sampleRate
            val cosW0 = cos(w0)
            val alpha = sin(w0) / sqrt(2.0)
            val a0 = 1.0 + alpha
            b0 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
            b1 = ((1.0 - cosW0) / a0).toFloat()
            b2 = b0
            a1 = ((-2.0 * cosW0) / a0).toFloat()
            a2 = ((1.0 - alpha) / a0).toFloat()
            reset()
        }

        fun configureHighPass(sampleRate: Double, cutoffHz: Double) {
            val w0 = 2.0 * PI * cutoffHz / sampleRate
            val cosW0 = cos(w0)
            val alpha = sin(w0) / sqrt(2.0)
            val a0 = 1.0 + alpha
            b0 = (((1.0 + cosW0) / 2.0) / a0).toFloat()
            b1 = (-(1.0 + cosW0) / a0).toFloat()
            b2 = b0
            a1 = ((-2.0 * cosW0) / a0).toFloat()
            a2 = ((1.0 - alpha) / a0).toFloat()
            reset()
        }

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun reset() { z1 = 0.0f; z2 = 0.0f }
    }

    companion object {
        private const val LOW_CROSSOVER_HZ = 150.0
        private const val AIR_CROSSOVER_HZ = 3_800.0
        private const val BASS_WARMTH_GAIN = 1.08f
        private const val VOCAL_CENTER_RESIDUAL = 0.14f
        private const val AIR_CENTER_KEEP = 0.55f
        private const val SIDE_GAIN = 1.15f
    }
}
