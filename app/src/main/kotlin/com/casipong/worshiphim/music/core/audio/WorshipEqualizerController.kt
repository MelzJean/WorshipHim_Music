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

    private var enabled: Boolean = false
    private var loudnessBoostActive: Boolean = false
    private var wiredHeadphoneBoost: Boolean = false
    private var bandsDb: List<Int> = List(15) { 0 }

    fun attachToSession(audioSessionId: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId
        runCatching {
            val cfg = buildConfig()
            dynamicsProcessing = DynamicsProcessing(0, audioSessionId, cfg).apply {
                enabled = this@WorshipEqualizerController.enabled && bandsDb.any { it != 0 }
                configureLimiter(this)
            }
            _isAvailable.value = true
            applyPreampAndBands()
        }.onFailure {
            dynamicsProcessing = null
            _isAvailable.value = false
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        applyPreampAndBands()
    }

    fun setLoudnessBoostActive(active: Boolean) {
        loudnessBoostActive = active
        applyPreampAndBands()
    }

    fun setWiredHeadphoneBoost(active: Boolean) {
        if (wiredHeadphoneBoost == active) return
        wiredHeadphoneBoost = active
        applyPreampAndBands()
    }

    fun setBandsFromString(bands: String) {
        setBands(bands.toGainList())
    }

    fun setBands(gainsDb: List<Int>) {
        bandsDb = gainsDb.take(15).map { it.coerceIn(-12, 12) }
        applyPreampAndBands()
    }

    private fun computePreampDb(): Float {
        val maxBoost = if (enabled) (bandsDb.maxOrNull() ?: 0).coerceAtLeast(0) else 0
        val eqHeadroomCut = (maxBoost / 12f) * MAX_PREAMP_CUT_DB
        val boostDb = when {
            !loudnessBoostActive -> 0f
            wiredHeadphoneBoost -> WIRED_INPUT_BOOST_DB
            else -> SPEAKER_INPUT_BOOST_DB
        }
        return (boostDb - eqHeadroomCut).coerceIn(-MAX_PREAMP_CUT_DB, WIRED_INPUT_BOOST_DB)
    }

    private fun applyPreampAndBands() {
        val dp = dynamicsProcessing ?: return
        runCatching {
            dp.enabled = enabled && bandsDb.any { it != 0 }
            dp.setInputGainAllChannelsTo(computePreampDb())
            configureLimiter(dp)
            val channelCount = dp.channelCount.coerceAtLeast(1)
            for (ch in 0 until channelCount) {
                val eq = dp.getPostEqByChannelIndex(ch)
                val count = eq.bandCount
                for (i in 0 until minOf(count, bandsDb.size)) {
                    val band = eq.getBand(i)
                    val gain = if (enabled) bandsDb[i].toFloat() else 0f
                    eq.setBand(i, DynamicsProcessing.EqBand(band.isEnabled, band.cutoffFrequency, gain))
                }
                dp.setPostEqByChannelIndex(ch, eq)
            }
        }
    }

    private fun configureLimiter(dp: DynamicsProcessing) {
        val channelCount = dp.channelCount.coerceAtLeast(1)
        for (ch in 0 until channelCount) {
            val limiter = dp.getLimiterByChannelIndex(ch)
            dp.setLimiterByChannelIndex(
                ch,
                DynamicsProcessing.Limiter(
                    limiter.isInUse,
                    limiter.isEnabled,
                    limiter.linkGroup,
                    LIMITER_ATTACK_MS,
                    LIMITER_RELEASE_MS,
                    LIMITER_RATIO,
                    LIMITER_THRESHOLD_DB,
                    if (loudnessBoostActive) LIMITER_POST_GAIN_DB else 0f
                )
            )
        }
    }

    private fun buildConfig(): DynamicsProcessing.Config {
        val freqs = EqFrequencies.hz
        val eq = DynamicsProcessing.Eq(true, true, freqs.size)
        for (i in freqs.indices) {
            eq.setBand(i, DynamicsProcessing.EqBand(true, freqs[i], bandsDb.getOrElse(i) { 0 }.toFloat()))
        }
        val limiter = DynamicsProcessing.Limiter(true, true, 0, LIMITER_ATTACK_MS, LIMITER_RELEASE_MS, LIMITER_RATIO, LIMITER_THRESHOLD_DB, LIMITER_POST_GAIN_DB)
        return DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            false, 0,
            false, 0,
            true, freqs.size,
            true
        ).setPostEqAllChannelsTo(eq).setLimiterAllChannelsTo(limiter).build()
    }

    fun release() {
        runCatching { dynamicsProcessing?.release() }
        dynamicsProcessing = null
        currentSessionId = -1
        _isAvailable.value = false
    }

    private companion object {
        const val MAX_PREAMP_CUT_DB = 2.0f
        const val SPEAKER_INPUT_BOOST_DB = 0.0f
        const val WIRED_INPUT_BOOST_DB = 0.0f
        const val LIMITER_ATTACK_MS = 2f
        const val LIMITER_RELEASE_MS = 80f
        const val LIMITER_RATIO = 2.5f
        const val LIMITER_THRESHOLD_DB = 0.0f
        const val LIMITER_POST_GAIN_DB = 0.0f
    }
}
