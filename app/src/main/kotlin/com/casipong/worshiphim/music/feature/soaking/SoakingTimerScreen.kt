package com.casipong.worshiphim.music.feature.soaking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.SoakingTimerPreset
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.FloatingCapsuleMiniPlayer
import com.casipong.worshiphim.music.feature.player.DynamicMeshBackdrop
import kotlinx.coroutines.delay

@Composable
fun SoakingTimerScreen(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onTimerComplete: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var selectedPreset by rememberSaveable { mutableStateOf(SoakingTimerPreset.THIRTY_MIN) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(SoakingTimerPreset.THIRTY_MIN.initialSeconds) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    var worshipPadLevel by rememberSaveable { mutableFloatStateOf(45f) }
    var eveningRainLevel by rememberSaveable { mutableFloatStateOf(25f) }
    var fadeOutEnabled by rememberSaveable { mutableStateOf(true) }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    LaunchedEffect(isRunning, remainingSeconds) {
        if (!isRunning) return@LaunchedEffect
        if (remainingSeconds <= 0) {
            isRunning = false
            onTimerComplete()
            return@LaunchedEffect
        }
        delay(1_000L)
        remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DynamicMeshBackdrop(
            track = track,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            SoakingTopBar(
                onBackClick = onDismiss,
                onSettingsClick = onOpenSettings
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 20.dp,
                    bottom = 128.dp
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item(key = "countdown-ring") {
                    CountdownRingCard(
                        selectedPreset = selectedPreset,
                        remainingSeconds = remainingSeconds,
                        isRunning = isRunning,
                        hasStarted = hasStarted,
                        onSelectPreset = { preset ->
                            selectedPreset = preset
                            remainingSeconds = preset.initialSeconds
                            isRunning = false
                            hasStarted = false
                        },
                        onToggleTimer = {
                            if (remainingSeconds <= 0) {
                                remainingSeconds = selectedPreset.initialSeconds
                            }
                            hasStarted = true
                            isRunning = !isRunning
                        }
                    )
                }

                item(key = "ambient-pads") {
                    AmbientSanctuaryPadsSection(
                        worshipPadLevel = worshipPadLevel,
                        eveningRainLevel = eveningRainLevel,
                        fadeOutEnabled = fadeOutEnabled,
                        onWorshipPadChange = { worshipPadLevel = it },
                        onEveningRainChange = { eveningRainLevel = it },
                        onFadeOutChange = { fadeOutEnabled = it }
                    )
                }
            }
        }

        FloatingCapsuleMiniPlayer(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            onTogglePlay = onTogglePlay,
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )
    }
}
