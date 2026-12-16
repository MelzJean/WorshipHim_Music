package com.casipong.worshiphim.music.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import kotlinx.coroutines.launch
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun NowPlayingScreen(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenArtist: (WorshipMinistry) -> Unit,
    onOpenSettings: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val scope = rememberCoroutineScope()
    val savedRecord = appContainer?.database?.savedTrackDao()?.observeById(track.id)?.collectAsState(initial = null)?.value
    val downloadMap = appContainer?.downloadManager?.downloadStates?.collectAsState()?.value.orEmpty()
    val downloadStatus = downloadMap[track.id]
    val isLiked = savedRecord?.isFavorite ?: false
    val isDownloaded = !savedRecord?.localUri.isNullOrBlank() || downloadStatus is DownloadStatus.Completed
    val positionMs = appContainer?.audioController?.currentPositionMs?.collectAsState()?.value ?: 0L
    val durationMs = appContainer?.audioController?.durationMs?.collectAsState()?.value ?: 0L
    val isShuffle = appContainer?.audioController?.shuffleEnabled?.collectAsState()?.value ?: false
    val repeatMode = appContainer?.audioController?.repeatMode?.collectAsState()?.value ?: Player.REPEAT_MODE_OFF
    var isEqOpen by rememberSaveable { mutableStateOf(false) }
    var isLyricsOpen by rememberSaveable { mutableStateOf(false) }
    var isQueueOpen by rememberSaveable { mutableStateOf(false) }
    var isSoakingOpen by rememberSaveable { mutableStateOf(false) }
    var isCreditsOpen by rememberSaveable { mutableStateOf(false) }
    var isAudioOutputOpen by rememberSaveable { mutableStateOf(false) }
    var showLyricsSheet by rememberSaveable { mutableStateOf(true) }

    BackHandler(
        enabled = backHandlerEnabled && !isEqOpen && !isLyricsOpen && !isQueueOpen && !isSoakingOpen && !isCreditsOpen && !isAudioOutputOpen,
        onBack = onDismiss
    )
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val hasSubOverlay = isEqOpen || isLyricsOpen || isQueueOpen || isSoakingOpen || isCreditsOpen || isAudioOutputOpen
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .pointerInput(hasSubOverlay) {
                if (hasSubOverlay) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { verticalDragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDragAccum += dragAmount },
                    onDragEnd = {
                        val upThresholdPx = 56.dp.toPx()
                        val downThresholdPx = 96.dp.toPx()
                        when {
                            verticalDragAccum < -upThresholdPx -> isQueueOpen = true
                            verticalDragAccum > downThresholdPx -> onDismiss()
                        }
                    }
                )
            }
    ) {
        DynamicMeshBackdrop(track = track, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            NowPlayingTopBar(
                onDismiss = onDismiss,
                onEqClick = { isEqOpen = true },
                onCreditsClick = { isCreditsOpen = true }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .widthIn(max = 310.dp)
                        .aspectRatio(1f)
                        .shadow(if (glass.isDark) 24.dp else 12.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            1.dp,
                            colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f),
                            RoundedCornerShape(28.dp)
                        )
                ) {
                    WorshipArtwork(
                        artworkUrl = track.artworkUrl,
                        contentDescription = "${track.title} album cover",
                        accentColor = Color(track.accentHue),
                        preferMaxRes = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                TrackInfoAndChordsSection(
                    track = track,
                    isLiked = isLiked,
                    isDownloaded = isDownloaded,
                    downloadStatus = downloadStatus,
                    onToggleLike = { appContainer?.audioController?.toggleLike(track) },
                    onDownloadClick = {
                        val dm = appContainer?.downloadManager ?: return@TrackInfoAndChordsSection
                        if (isDownloaded) scope.launch { dm.deleteDownload(track.id) } else dm.enqueueDownload(track)
                    },
                    onArtistClick = {
                        onOpenArtist(
                            WorshipMinistry(
                                id = "artist-${track.artist.lowercase().replace(" ", "-")}",
                                name = track.artist,
                                avatarUrl = track.artworkUrl,
                                useSecondaryRing = false,
                                accentHue = track.accentHue
                            )
                        )
                    },
                    onOutputClick = { isAudioOutputOpen = true },
                    onSoakingClick = { isSoakingOpen = true },
                    onChordsClick = { launchWorshipHimChords(context, track.title) }
                )

                WavyProgressSlider(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    onSeekTo = { ms -> appContainer?.audioController?.seekTo(ms) }
                )

                TransportControlsRow(
                    isPlaying = isPlaying,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    onToggleShuffle = { appContainer?.audioController?.toggleShuffle() },
                    onPreviousTrack = onPreviousTrack,
                    onTogglePlay = onTogglePlay,
                    onNextTrack = onNextTrack,
                    onToggleRepeat = { appContainer?.audioController?.cycleRepeatMode() }
                )
            }

            PlaybackErrorBanner()
            PlayerBottomDock(
                onEqClick = { isEqOpen = true },
                onLyricsClick = { showLyricsSheet = true; isLyricsOpen = true },
                onQueueClick = { isQueueOpen = true },
                onOutputClick = { isAudioOutputOpen = true }
            )
        }

        NowPlayingOverlays(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            isEqOpen = isEqOpen,
            isLyricsOpen = isLyricsOpen && showLyricsSheet,
            isQueueOpen = isQueueOpen,
            isSoakingOpen = isSoakingOpen,
            isCreditsOpen = isCreditsOpen,
            isAudioOutputOpen = isAudioOutputOpen,
            onProgressChange = onProgressChange,
            onSeekTo = { appContainer?.audioController?.seekTo(it) },
            onSelectTrack = onSelectTrack,
            onTogglePlay = onTogglePlay,
            onOpenArtist = onOpenArtist,
            onOpenSettings = onOpenSettings,
            onDismissEq = { isEqOpen = false },
            onDismissLyrics = { isLyricsOpen = false; showLyricsSheet = false },
            onDismissQueue = { isQueueOpen = false },
            onDismissSoaking = { isSoakingOpen = false },
            onDismissCredits = { isCreditsOpen = false },
            onOpenLyricsFromCredits = {
                isCreditsOpen = false
                showLyricsSheet = true
                isLyricsOpen = true
            },
            onDismissAudioOutput = { isAudioOutputOpen = false }
        )
    }
}
