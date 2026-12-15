package com.casipong.worshiphim.music.core.audio

import android.media.audiofx.DynamicsProcessing
import android.os.Build
import com.casipong.worshiphim.music.core.domain.model.EqFrequencies
import com.casipong.worshiphim.music.core.domain.model.toGainList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WorshipEqualizerController {
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var currentSessionId: Int = -1

    private val _isAvailable = MutableStateFlow(false)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private var enabled: Boolean = true
    private var bandsDb: List<Int> = List(15) { 0 }

    fun attachToSession(audioSessionId: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId
        runCatching {
            val cfg = buildConfig()
            dynamicsProcessing = DynamicsProcessing(0, audioSessionId, cfg).apply {
                enabled = this@WorshipEqualizerController.enabled
            }
            _isAvailable.value = true
            applyBands()
        }.onFailure {
            dynamicsProcessing = null
            _isAvailable.value = false
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        runCatching { dynamicsProcessing?.enabled = value }
    }

    fun setBandsFromString(bands: String) {
        bandsDb = bands.toGainList()
        applyBands()
    }

    fun setBands(gainsDb: List<Int>) {
        bandsDb = gainsDb.take(15).map { it.coerceIn(-12, 12) }
        applyBands()
    }

    private fun applyBands() {
        val dp = dynamicsProcessing ?: return
        runCatching {
            val channelCount = dp.channelCount.coerceAtLeast(1)
            for (ch in 0 until channelCount) {
                val eq = dp.getPostEqByChannelIndex(ch)
                val count = eq.bandCount
                for (i in 0 until minOf(count, bandsDb.size)) {
                    val band = eq.getBand(i)
                    eq.setBand(i, DynamicsProcessing.EqBand(band.isEnabled, band.cutoffFrequency, bandsDb[i].toFloat()))
                }
                dp.setPostEqByChannelIndex(ch, eq)
            }
        }
    }

    private fun buildConfig(): DynamicsProcessing.Config {
        val freqs = EqFrequencies.hz
        val eq = DynamicsProcessing.Eq(true, true, freqs.size)
        for (i in freqs.indices) {
            eq.setBand(i, DynamicsProcessing.EqBand(true, freqs[i], bandsDb.getOrElse(i) { 0 }.toFloat()))
        }
        return DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            false, 0,
            false, 0,
            true, freqs.size,
            false
        ).setPostEqAllChannelsTo(eq).build()
    }

    fun release() {
        runCatching { dynamicsProcessing?.release() }
        dynamicsProcessing = null
        currentSessionId = -1
        _isAvailable.value = false
    }
}
