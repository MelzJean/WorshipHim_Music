package com.casipong.worshiphim.music.feature.player

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.audio.MinusOneDspAudioProcessor
import com.casipong.worshiphim.music.core.audio.MinusOneJobState
import com.casipong.worshiphim.music.core.audio.MinusOneModelManager
import com.casipong.worshiphim.music.core.audio.MinusOneModelState
import com.casipong.worshiphim.music.core.audio.MinusOneProcessor
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.components.LiquidGlassDialog

@Composable
fun MinusOneDownloadDialog(
    state: MinusOneModelState,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val (title, message, confirmLabel) = when (state) {
        is MinusOneModelState.Downloading -> Triple(
            "Downloading Minus-One AI",
            "Fetching offline vocal-removal model (${MinusOneModelManagerMb(state.downloadedBytes)} / ${MinusOneModelManagerMb(state.totalBytes)} MB)...",
            "Hide"
        )
        MinusOneModelState.Verifying -> Triple(
            "Verifying Model",
            "Checking SHA-256 integrity of UVR-MDX-NET-Inst_1.onnx...",
            "Hide"
        )
        is MinusOneModelState.Error -> Triple(
            "Download Failed",
            state.message,
            "Retry"
        )
        is MinusOneModelState.Ready -> Triple(
            "Minus-One Ready",
            "Offline AI vocal removal model is verified and ready.",
            "Done"
        )
        MinusOneModelState.NotDownloaded -> Triple(
            "Minus-One AI Model",
            "Downloads UVR-MDX-NET-Inst_1.onnx (~66.8 MB) once for offline vocal removal.",
            "Download"
        )
    }

    LiquidGlassDialog(
        title = title,
        message = message,
        confirmLabel = confirmLabel,
        onConfirm = {
            when (state) {
                is MinusOneModelState.Error, MinusOneModelState.NotDownloaded -> onRetry()
                else -> onDismiss()
            }
        },
        onDismiss = {
            if (state is MinusOneModelState.Downloading) onCancel() else onDismiss()
        },
        dismissLabel = if (state is MinusOneModelState.Downloading) "Cancel Download" else "Close"
    ) {
        when (state) {
            is MinusOneModelState.Downloading -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Text(
                        text = "${(state.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            MinusOneModelState.Verifying -> {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
            else -> Unit
        }
    }
}

private fun MinusOneModelManagerMb(bytes: Long): String = "%.1f".format(bytes / (1024f * 1024f))

@Composable
fun MinusOnePlaybackEffect(
    track: WorshipTrack,
    isMinusOneEnabled: Boolean,
    modelState: MinusOneModelState,
    jobState: MinusOneJobState,
    processor: MinusOneProcessor?,
    dspProcessor: MinusOneDspAudioProcessor?,
    audioController: WorshipAudioController?,
    minusOneManager: MinusOneModelManager? = null,
    onOpenKaraokeLyrics: () -> Unit = {},
    onSupportDeveloper: () -> Unit = {}
) {
    var appliedTrackId by remember { mutableStateOf<String?>(null) }
    val pendingOpenKaraoke = minusOneManager?.pendingOpenKaraokeLyrics?.collectAsState()?.value ?: false

    LaunchedEffect(pendingOpenKaraoke) {
        if (pendingOpenKaraoke && minusOneManager != null && minusOneManager.consumeOpenKaraokeLyrics()) {
            onOpenKaraokeLyrics()
        }
    }

    LaunchedEffect(track.id) {
        val activeId = minusOneManager?.activeMinusOneTrackId?.value
        if (activeId != null && activeId != track.id) {
            minusOneManager.clearIfDifferentTrack(track.id)
            processor?.cancel()
            appliedTrackId = null
        } else if (appliedTrackId != null && appliedTrackId != track.id) {
            appliedTrackId = null
        }
    }

    LaunchedEffect(track.id, isMinusOneEnabled) {
        if (processor == null || audioController == null) return@LaunchedEffect
        dspProcessor?.enabled = false
        if (isMinusOneEnabled) {
            val active = processor.jobState.value
            val isBusyOtherTrack = active is MinusOneJobState.Preparing && active.trackId != track.id
            val alreadyHandled = (active is MinusOneJobState.Preparing && active.trackId == track.id) ||
                (active is MinusOneJobState.Ready && active.trackId == track.id)
            if (appliedTrackId != track.id && !alreadyHandled && !isBusyOtherTrack) {
                processor.prepareMinusOne(track)
            }
        } else {
            processor.cancel()
            if (appliedTrackId != null) {
                appliedTrackId = null
                audioController.swapPlaybackSourceKeepingPosition(track, overrideUri = null)
            }
        }
    }

    LaunchedEffect(jobState, isMinusOneEnabled, track.id) {
        if (audioController == null || !isMinusOneEnabled) return@LaunchedEffect
        if (jobState is MinusOneJobState.Ready && jobState.trackId == track.id && appliedTrackId != track.id) {
            appliedTrackId = track.id
            dspProcessor?.enabled = false
            audioController.swapPlaybackSourceKeepingPosition(track, Uri.fromFile(jobState.stemFile).toString())
        }
    }

    if (jobState is MinusOneJobState.Error && jobState.isQuotaExceeded) {
        MinusOneQuotaDialog(
            rawErrorMessage = jobState.message,
            onSupportDeveloper = {
                minusOneManager?.disableMinusOne()
                processor?.cancel()
                onSupportDeveloper()
            },
            onDismiss = {
                minusOneManager?.disableMinusOne()
                processor?.cancel()
            }
        )
    }
}
