package com.casipong.worshiphim.music.core.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * In-pipeline PCM gain stage with soft-knee peak limiting so headphone/speaker boost
 * works reliably even on devices whose HAL ignores session audio effects.
 */
@OptIn(UnstableApi::class)
internal class PcmGainAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var gainLinear: Float = 1.0f

    @Volatile
    var uniformVolumeEnabled: Boolean = false

    private var smoothedRms: Float = TARGET_RMS

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        LivePcmTempoTracker.onFormat(
            sampleRate = inputAudioFormat.sampleRate,
            channels = inputAudioFormat.channelCount,
            floatEncoding = enc == C.ENCODING_PCM_FLOAT
        )
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        LivePcmTempoTracker.onPcmBuffer(inputBuffer)

        val uniform = uniformVolumeEnabled
        val agcMultiplier = if (uniform) computeUniformMultiplier(inputBuffer) else 1.0f
        val effectiveGain = gainLinear * agcMultiplier
        val out = replaceOutputBuffer(remaining)
        if (!uniform && effectiveGain <= 1.01f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 2) {
                    val sample = inputBuffer.short.toFloat() / 32768f
                    val boosted = softLimit(sample * effectiveGain)
                    val clamped = (boosted * 32767f).toInt().coerceIn(-32768, 32767)
                    out.putShort(clamped.toShort())
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 4) {
                    val sample = inputBuffer.float
                    out.putFloat(softLimit(sample * effectiveGain))
                }
            }
        }
        out.flip()
    }

    @Deprecated("Deprecated in BaseAudioProcessor")
    override fun onFlush() {
        smoothedRms = TARGET_RMS
        LivePcmTempoTracker.onReset()
    }

    override fun onReset() {
        smoothedRms = TARGET_RMS
        LivePcmTempoTracker.onReset()
    }

    private fun computeUniformMultiplier(buffer: ByteBuffer): Float {
        val dup = buffer.duplicate()
        var sumSq = 0.0
        var count = 0
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (dup.remaining() >= 2) {
                    val s = dup.short.toFloat() / 32768f
                    sumSq += s * s
                    count++
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                while (dup.remaining() >= 4) {
                    val s = dup.float
                    sumSq += s * s
                    count++
                }
            }
        }
        if (count == 0) return 1.0f
        val rms = sqrt((sumSq / count).toFloat())
        if (rms > SILENCE_FLOOR_RMS) {
            val alpha = if (rms > smoothedRms) 0.18f else 0.04f
            smoothedRms += (rms - smoothedRms) * alpha
        }
        return (TARGET_RMS / smoothedRms.coerceAtLeast(SILENCE_FLOOR_RMS)).coerceIn(0.45f, 2.5f)
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        if (ax <= KNEE_THRESHOLD) return x
        val excess = (ax - KNEE_THRESHOLD) / KNEE_HEADROOM
        return sign(x) * (KNEE_THRESHOLD + KNEE_HEADROOM * tanh(excess))
    }

    private companion object {
        const val KNEE_THRESHOLD = 0.80f
        const val KNEE_HEADROOM = 0.20f
        const val TARGET_RMS = 0.16f
        const val SILENCE_FLOOR_RMS = 0.004f
    }
}
