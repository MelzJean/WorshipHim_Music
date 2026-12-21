package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.domain.model.SoakingTimerPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SoakingTimerState(
    val preset: SoakingTimerPreset = SoakingTimerPreset.THIRTY_MIN,
    val remainingSeconds: Int = SoakingTimerPreset.THIRTY_MIN.initialSeconds,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val worshipPadLevel: Float = 45f,
    val eveningRainLevel: Float = 25f,
    val fadeOutEnabled: Boolean = true
)

class SoakingTimerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(SoakingTimerState())
    val state: StateFlow<SoakingTimerState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var onComplete: (() -> Unit)? = null

    fun setOnComplete(callback: (() -> Unit)?) {
        onComplete = callback
    }

    fun selectPreset(preset: SoakingTimerPreset) {
        stopTicker()
        _state.update {
            it.copy(preset = preset, remainingSeconds = preset.initialSeconds, isRunning = false, hasStarted = false)
        }
    }

    fun toggleTimer() {
        val current = _state.value
        val base = if (current.remainingSeconds <= 0) current.preset.initialSeconds else current.remainingSeconds
        if (current.isRunning) {
            stopTicker()
            _state.update { it.copy(isRunning = false, hasStarted = true, remainingSeconds = base) }
            return
        }
        _state.update { it.copy(isRunning = true, hasStarted = true, remainingSeconds = base) }
        startTicker()
    }

    fun setWorshipPadLevel(value: Float) = _state.update { it.copy(worshipPadLevel = value.coerceIn(0f, 100f)) }
    fun setEveningRainLevel(value: Float) = _state.update { it.copy(eveningRainLevel = value.coerceIn(0f, 100f)) }
    fun setFadeOutEnabled(enabled: Boolean) = _state.update { it.copy(fadeOutEnabled = enabled) }

    fun stopAndReset() {
        stopTicker()
        val preset = _state.value.preset
        _state.update { SoakingTimerState(preset = preset, remainingSeconds = preset.initialSeconds) }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (true) {
                delay(1_000L)
                var completed = false
                _state.update { current ->
                    if (!current.isRunning) return@update current
                    val next = (current.remainingSeconds - 1).coerceAtLeast(0)
                    if (next <= 0) {
                        completed = true
                        current.copy(remainingSeconds = 0, isRunning = false, hasStarted = true)
                    } else {
                        current.copy(remainingSeconds = next)
                    }
                }
                if (completed) {
                    onComplete?.invoke()
                    break
                }
                if (!_state.value.isRunning) break
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
