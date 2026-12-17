package com.casipong.worshiphim.music.core.audio

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.PI

/**
 * Pure-Kotlin real-time Mid/Side vocal attenuation processor with ~140 Hz low-pass bass preservation.
 */
@OptIn(UnstableApi::class)
class VocalCancelAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isEnabled: Boolean = _enabledFlow.value

    @Volatile
    var strength: Float = _strengthFlow.value

    private var alpha: Float = 0.02f
    private var lpState: Float = 0f

    init {
        activeInstance = this
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        val dt = 1f / sampleRate.toFloat()
        val rc = 1f / (2f * PI.toFloat() * BASS_CROSSOVER_HZ)
        alpha = (dt / (rc + dt)).coerceIn(0.001f, 0.5f)
        lpState = 0f
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val limit = inputBuffer.limit()
        val outputBuffer = replaceOutputBuffer(remaining)
        if (!isEnabled) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            inputBuffer.position(limit)
            return
        }

        val s = strength.coerceIn(0f, 1f)
        val dryWeight = if (s >= 0.999f) 0f else 1f - s
        while (inputBuffer.remaining() >= 4) {
            val l = inputBuffer.getShort().toFloat()
            val r = inputBuffer.getShort().toFloat()
            val low = lpState + alpha * ((l + r) * 0.5f - lpState)
            lpState = low
            val diff = (l - r) * 0.5f * s
            val outL = (l * dryWeight + diff + low).coerceIn(-32768f, 32767f)
            val outR = (r * dryWeight - diff + low).coerceIn(-32768f, 32767f)
            outputBuffer.putShort(outL.toInt().toShort())
            outputBuffer.putShort(outR.toInt().toShort())
        }
        if (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
        inputBuffer.position(limit)
    }

    override fun onFlush() {
        lpState = 0f
    }

    override fun onReset() {
        lpState = 0f
    }

    companion object {
        private const val BASS_CROSSOVER_HZ = 85f

        @Volatile
        private var activeInstance: VocalCancelAudioProcessor? = null

        private val _enabledFlow = MutableStateFlow(false)
        val enabledFlow: StateFlow<Boolean> = _enabledFlow.asStateFlow()

        private val _strengthFlow = MutableStateFlow(1.0f)
        val strengthFlow: StateFlow<Float> = _strengthFlow.asStateFlow()

        fun setEnabled(enabled: Boolean) {
            _enabledFlow.value = enabled
            activeInstance?.isEnabled = enabled
        }

        fun setStrength(value: Float) {
            val clamped = value.coerceIn(0f, 1f)
            _strengthFlow.value = clamped
            activeInstance?.strength = clamped
        }
    }
}

@OptIn(UnstableApi::class)
fun createVocalCancelRenderersFactory(context: Context): DefaultRenderersFactory =
    object : DefaultRenderersFactory(context) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean
        ): AudioSink = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            .setAudioProcessors(arrayOf(VocalCancelAudioProcessor()))
            .build()
    }
