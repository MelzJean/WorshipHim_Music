package com.casipong.worshiphim.music.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import com.casipong.worshiphim.music.core.audio.MinusOneJobState
import com.casipong.worshiphim.music.core.audio.MinusOneModelState
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import kotlinx.coroutines.launch
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.WorshipHaptics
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
    onOpenArtist: (WorshipMinistry) -> Unit,
    onOpenTeamSync: () -> Unit = {},
    onOpenAlbum: (PlaylistDetailData) -> Unit = {},
    onOpenSettings: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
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
    val queue = appContainer?.audioController?.queue?.collectAsState()?.value.orEmpty()
    val minusOneManager = appContainer?.minusOneModelManager
    val minusOneState = minusOneManager?.modelState?.collectAsState()?.value ?: MinusOneModelState.NotDownloaded
    val isMinusOneEnabled = minusOneManager?.activeMinusOneTrackId?.collectAsState()?.value == track.id
    val minusOneJobState = appContainer?.minusOneProcessor?.jobState?.collectAsState()?.value ?: MinusOneJobState.Idle
    var showMinusOneDialog by rememberSaveable { mutableStateOf(false) }
    var overlayStack by rememberSaveable(stateSaver = NowPlayingOverlayStackSaver) { mutableStateOf(emptyList()) }
    val pushOverlay: (NowPlayingOverlay) -> Unit = { if (overlayStack.lastOrNull() != it) overlayStack = overlayStack + it }
    val popOverlay: () -> Unit = { if (overlayStack.isNotEmpty()) overlayStack = overlayStack.dropLast(1) }
    val selectInQueue: (WorshipTrack) -> Unit = { sel -> val ac = appContainer?.audioController; if (ac != null && queue.isNotEmpty()) ac.loadQueue(queue, sel, true) else onSelectTrack(sel) }
    BackHandler(enabled = backHandlerEnabled && overlayStack.isEmpty(), onBack = onDismiss)
    val colorScheme = MaterialTheme.colorScheme
    val hasSubOverlay = overlayStack.isNotEmpty()
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    var heartBurstTick by remember { mutableIntStateOf(0) }
    var isTopBarVisible by rememberSaveable { mutableStateOf(true) }
    var topBarInteractionTick by remember { mutableIntStateOf(0) }
    val liquidState = rememberLiquidState()

    LaunchedEffect(isTopBarVisible, topBarInteractionTick, hasSubOverlay) {
        if (isTopBarVisible && !hasSubOverlay) {
            kotlinx.coroutines.delay(3_000L)
            isTopBarVisible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .pointerInput(hasSubOverlay, track.id, isLiked) {
                if (hasSubOverlay) return@pointerInput
                detectTapGestures(
                    onTap = {
                        isTopBarVisible = true
                        topBarInteractionTick++
                    },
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
                        when {
                            verticalDragAccum < -56.dp.toPx() -> pushOverlay(NowPlayingOverlay.QUEUE)
                            verticalDragAccum > 96.dp.toPx() -> onDismiss()
                        }
                    }
                )
            }
    ) {
        NowPlayingSwipeArtworkDeck(
            track = track,
            queue = queue,
            enabled = !hasSubOverlay,
            liquidState = liquidState,
            onPreviousTrack = { WorshipHaptics.tap(context); onPreviousTrack() },
            onNextTrack = { WorshipHaptics.tap(context); onNextTrack() },
            onSelectTrack = selectInQueue
        )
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
            AnimatedVisibility(
                visible = isTopBarVisible,
                enter = fadeIn(tween(240)) + slideInVertically(tween(240)) { -it / 2 },
                exit = fadeOut(tween(320)) + slideOutVertically(tween(320)) { -it / 2 }
            ) {
                NowPlayingTopBar(
                    onDismiss = tap(onDismiss),
                    onEqClick = tap { topBarInteractionTick++; pushOverlay(NowPlayingOverlay.EQ) },
                    onCreditsClick = { topBarInteractionTick++; WorshipHaptics.longPress(context); pushOverlay(NowPlayingOverlay.INSPECTOR) }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.Bottom)
            ) {
                TrackInfoAndChordsSection(
                    track = track,
                    isLiked = isLiked,
                    isDownloaded = isDownloaded,
                    downloadStatus = downloadStatus,
                    isPlaying = isPlaying, isMinusOneEnabled = isMinusOneEnabled,
                    minusOneState = minusOneState,
                    minusOneJobState = minusOneJobState,
                    onToggleLike = tap { appContainer?.audioController?.toggleLike(track) },
                    onDownloadClick = tap {
                        val dm = appContainer?.downloadManager ?: return@tap
                        when {
                            isDownloaded -> scope.launch { dm.deleteDownload(track.id) }
                            downloadStatus is DownloadStatus.Downloading || downloadStatus is DownloadStatus.Queued -> Unit
                            else -> dm.enqueueDownload(track)
                        }
                    },
                    onMinusOneClick = tap {
                        if (!track.isLiveRadio && (isPlaying || isMinusOneEnabled)) {
                            if (minusOneManager?.toggleMinusOne(track.id) == true) pushOverlay(NowPlayingOverlay.LYRICS)
                        }
                    },
                    onArtistClick = tap {
                        onOpenArtist(WorshipMinistry("artist-${track.artist.lowercase().replace(" ", "-")}", track.artist, track.artworkUrl, false, track.accentHue))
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
            track = track, isPlaying = isPlaying, progress = progress, activeOverlay = overlayStack.lastOrNull(),
            stackDepth = overlayStack.size, parentBackEnabled = backHandlerEnabled, onProgressChange = onProgressChange,
            onSelectTrack = selectInQueue, onTogglePlay = onTogglePlay, onOpenArtist = onOpenArtist,
            onOpenTeamSync = onOpenTeamSync, onOpenAlbum = onOpenAlbum, onOpenSettings = onOpenSettings,
            onPushOverlay = pushOverlay, onPopOverlay = popOverlay, onClearOverlays = { overlayStack = emptyList() }
        )

        MinusOnePlaybackEffect(track, isMinusOneEnabled, minusOneState, minusOneJobState, appContainer?.minusOneProcessor, appContainer?.minusOneDspProcessor, appContainer?.audioController, minusOneManager, { pushOverlay(NowPlayingOverlay.LYRICS) }) { pushOverlay(NowPlayingOverlay.SUPPORT) }
        if (showMinusOneDialog) MinusOneDownloadDialog(minusOneState, { minusOneManager?.startDownload() }, { minusOneManager?.cancelDownload(); showMinusOneDialog = false }, { showMinusOneDialog = false })
    }
}
