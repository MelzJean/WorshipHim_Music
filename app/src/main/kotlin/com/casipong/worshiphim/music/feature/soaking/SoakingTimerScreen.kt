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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.FloatingCapsuleMiniPlayer
import com.casipong.worshiphim.music.feature.player.DynamicMeshBackdrop

@Composable
fun SoakingTimerScreen(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onTimerComplete: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val timer = remember(context) {
        (context.applicationContext as com.casipong.worshiphim.music.WorshipHimApplication).container.soakingTimerController
    }
    val timerState by timer.state.collectAsState()

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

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
                        selectedPreset = timerState.preset,
                        remainingSeconds = timerState.remainingSeconds,
                        isRunning = timerState.isRunning,
                        hasStarted = timerState.hasStarted,
                        onSelectPreset = timer::selectPreset,
                        onToggleTimer = timer::toggleTimer
                    )
                }

                item(key = "ambient-pads") {
                    AmbientSanctuaryPadsSection(
                        worshipPadLevel = timerState.worshipPadLevel,
                        eveningRainLevel = timerState.eveningRainLevel,
                        fadeOutEnabled = timerState.fadeOutEnabled,
                        onWorshipPadChange = timer::setWorshipPadLevel,
                        onEveningRainChange = timer::setEveningRainLevel,
                        onFadeOutChange = timer::setFadeOutEnabled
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
