package com.casipong.worshiphim.music.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import kotlinx.coroutines.launch
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.WorshipHaptics
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState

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
    onOpenTeamSync: () -> Unit = {},
    onOpenAlbum: (PlaylistDetailData) -> Unit = {},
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
    var overlayStack by rememberSaveable(stateSaver = NowPlayingOverlayStackSaver) { mutableStateOf(emptyList()) }
    val pushOverlay: (NowPlayingOverlay) -> Unit = { overlay ->
        if (overlayStack.lastOrNull() != overlay) overlayStack = overlayStack + overlay
    }
    val popOverlay: () -> Unit = {
        if (overlayStack.isNotEmpty()) overlayStack = overlayStack.dropLast(1)
    }

    BackHandler(
        enabled = backHandlerEnabled && overlayStack.isEmpty(),
        onBack = onDismiss
    )
    val colorScheme = MaterialTheme.colorScheme
    val hasSubOverlay = overlayStack.isNotEmpty()
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    var heartBurstTick by remember { mutableIntStateOf(0) }
    val liquidState = rememberLiquidState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .pointerInput(hasSubOverlay, track.id, isLiked) {
                if (hasSubOverlay) return@pointerInput
                detectTapGestures(
                    onDoubleTap = {
                        WorshipHaptics.tap(context)
                        if (!isLiked) appContainer?.audioController?.toggleLike(track)
                        heartBurstTick++
                    }
                )
            }
            .pointerInput(hasSubOverlay) {
                if (hasSubOverlay) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { verticalDragAccum = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDragAccum += dragAmount },
                    onDragEnd = {
                        val upThresholdPx = 56.dp.toPx()
                        val downThresholdPx = 96.dp.toPx()
                        when {
                            verticalDragAccum < -upThresholdPx -> pushOverlay(NowPlayingOverlay.QUEUE)
                            verticalDragAccum > downThresholdPx -> onDismiss()
                        }
                    }
                )
            }
    ) {
        Box(modifier = Modifier.fillMaxSize().liquefiable(liquidState)) {
            FullBleedArtworkHeader(
                track = track,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        DoubleTapHeartBurst(
            trigger = heartBurstTick,
            tint = colorScheme.secondary,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.62f).align(Alignment.TopCenter)
        )

        fun tap(action: () -> Unit): () -> Unit = { WorshipHaptics.tap(context); action() }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            NowPlayingTopBar(
                onDismiss = tap(onDismiss),
                onEqClick = tap { pushOverlay(NowPlayingOverlay.EQ) },
                onCreditsClick = { WorshipHaptics.longPress(context); pushOverlay(NowPlayingOverlay.INSPECTOR) }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.Bottom)
            ) {
                TrackInfoAndChordsSection(
                    track = track,
                    isLiked = isLiked,
                    isDownloaded = isDownloaded,
                    downloadStatus = downloadStatus,
                    onToggleLike = tap { appContainer?.audioController?.toggleLike(track) },
                    onDownloadClick = tap {
                        val dm = appContainer?.downloadManager ?: return@tap
                        if (isDownloaded) scope.launch { dm.deleteDownload(track.id) } else dm.enqueueDownload(track)
                    },
                    onArtistClick = tap {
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
                    onOutputClick = tap { pushOverlay(NowPlayingOverlay.AUDIO_OUTPUT) },
                    onSoakingClick = tap { pushOverlay(NowPlayingOverlay.SOAKING) },
                    onChordsClick = tap { launchWorshipHimChords(context, track.title) }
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
                    onToggleShuffle = tap { appContainer?.audioController?.toggleShuffle() },
                    onPreviousTrack = tap(onPreviousTrack),
                    onTogglePlay = tap(onTogglePlay),
                    onNextTrack = tap(onNextTrack),
                    onToggleRepeat = tap { appContainer?.audioController?.cycleRepeatMode() }
                )
            }

            PlaybackErrorBanner()
            PlayerBottomDock(
                onEqClick = tap { pushOverlay(NowPlayingOverlay.EQ) },
                onLyricsClick = tap { pushOverlay(NowPlayingOverlay.LYRICS) },
                onQueueClick = tap { pushOverlay(NowPlayingOverlay.QUEUE) },
                onOutputClick = tap { pushOverlay(NowPlayingOverlay.AUDIO_OUTPUT) },
                liquidState = liquidState
            )
        }

        NowPlayingOverlays(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            activeOverlay = overlayStack.lastOrNull(),
            stackDepth = overlayStack.size,
            parentBackEnabled = backHandlerEnabled,
            onProgressChange = onProgressChange,
            onSelectTrack = onSelectTrack,
            onTogglePlay = onTogglePlay,
            onOpenArtist = onOpenArtist,
            onOpenTeamSync = onOpenTeamSync,
            onOpenAlbum = onOpenAlbum,
            onOpenSettings = onOpenSettings,
            onPushOverlay = pushOverlay,
            onPopOverlay = popOverlay
        )
    }
}

@Composable
private fun DoubleTapHeartBurst(trigger: Int, tint: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    val scale = remember(trigger) { Animatable(0.4f) }
    val alpha = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        alpha.snapTo(1f)
        scale.animateTo(1.15f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        alpha.animateTo(0f, tween(360))
    }
    if (alpha.value > 0.01f) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            HeartIcon(filled = true, tint = tint.copy(alpha = alpha.value), size = (76f * scale.value).dp)
        }
    }
}
