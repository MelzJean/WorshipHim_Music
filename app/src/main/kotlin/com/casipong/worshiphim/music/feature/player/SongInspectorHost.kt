package com.casipong.worshiphim.music.feature.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import com.casipong.worshiphim.music.feature.eq.EqualizerScreen
import com.casipong.worshiphim.music.feature.home.decodeWorshipTrack
import com.casipong.worshiphim.music.feature.home.encodeWorshipTrack
import com.casipong.worshiphim.music.feature.lyrics.SyncedLyricsScreen
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
import com.casipong.worshiphim.music.feature.soaking.SoakingTimerScreen

val LocalInspectTrack = staticCompositionLocalOf<(WorshipTrack) -> Unit> { {} }

private enum class InspectorSubScreen { CREDITS, EQ, LYRICS, SOAKING }

private val InspectorSubStackSaver: Saver<List<InspectorSubScreen>, Any> = Saver(
    save = { stack -> ArrayList(stack.map { it.name }) },
    restore = { raw ->
        (raw as? List<*>)?.mapNotNull { name ->
            (name as? String)?.let { runCatching { InspectorSubScreen.valueOf(it) }.getOrNull() }
        }.orEmpty()
    }
)

private val WorshipTrackNullableSaver: Saver<WorshipTrack?, Any> = Saver(
    save = { track -> track?.let(::encodeWorshipTrack) ?: false },
    restore = { raw ->
        @Suppress("UNCHECKED_CAST")
        (raw as? List<Any?>)?.let(::decodeWorshipTrack)
    }
)

@Composable
fun TrackActionMenuHost(
    track: WorshipTrack?,
    onPlayNow: (WorshipTrack) -> Unit,
    onOpenDetails: (WorshipTrack) -> Unit,
    onOpenMinistry: (WorshipMinistry) -> Unit,
    onDismiss: () -> Unit
) {
    var lastTrack by remember { mutableStateOf(track) }
    LaunchedEffect(track) { if (track != null) lastTrack = track }
    AnimatedVisibility(
        visible = track != null,
        enter = fadeIn(tween(240, easing = LinearOutSlowInEasing)),
        exit = fadeOut(tween(280, easing = FastOutLinearInEasing))
    ) {
        val active = lastTrack ?: return@AnimatedVisibility
        TrackActionMenuSheet(
            track = active,
            onPlayNow = onPlayNow,
            onOpenDetails = onOpenDetails,
            onOpenMinistry = { t -> onOpenMinistry(WorshipMinistry("artist-${t.artist.lowercase().replace(" ", "-")}", t.artist, t.artworkUrl, false, t.accentHue)) },
            onDismiss = onDismiss,
            sheetModifier = Modifier.animateEnterExit(
                enter = slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it },
                exit = slideOutVertically(tween(280, easing = FastOutLinearInEasing)) { it }
            )
        )
    }
}

@Composable
fun SongInspectorHost(
    inspectedTrack: WorshipTrack?,
    onDismiss: () -> Unit,
    onOpenTeamSync: () -> Unit,
    onOpenArtist: (WorshipMinistry) -> Unit,
    onOpenAlbum: (PlaylistDetailData) -> Unit,
    onOpenSettings: () -> Unit,
    backHandlerEnabled: Boolean = true
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    var lastTrack by rememberSaveable(stateSaver = WorshipTrackNullableSaver) { mutableStateOf(inspectedTrack) }
    var subStack by rememberSaveable(stateSaver = InspectorSubStackSaver) { mutableStateOf(emptyList()) }

    LaunchedEffect(inspectedTrack?.id) {
        if (inspectedTrack != null && inspectedTrack.id != lastTrack?.id) {
            subStack = emptyList()
        }
        if (inspectedTrack != null) {
            lastTrack = inspectedTrack
        }
    }

    val pushSub: (InspectorSubScreen) -> Unit = { screen ->
        if (subStack.lastOrNull() != screen) subStack = subStack + screen
    }
    val popSub: () -> Unit = {
        if (subStack.isNotEmpty()) subStack = subStack.dropLast(1)
    }

    val playbackState by container?.audioController?.uiState?.collectAsState()
        ?: remember { mutableStateOf(null) }
    val isPlaying = playbackState?.isPlaying == true
    val progress = playbackState?.let {
        if (it.durationMs > 0L) (it.positionMs.toFloat() / it.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    } ?: 0f

    AnimatedVisibility(
        visible = inspectedTrack != null,
        enter = ScreenTransitions.sheetEnter,
        exit = ScreenTransitions.sheetExit
    ) {
        val track = lastTrack ?: return@AnimatedVisibility
        val artistMinistry = WorshipMinistry(
            id = "artist-${track.artist.lowercase().replace(" ", "-")}",
            name = track.artist,
            avatarUrl = track.artworkUrl,
            useSecondaryRing = false,
            accentHue = track.accentHue
        )
        SongInspectorScreen(
            track = track,
            onDismiss = { subStack = emptyList(); onDismiss() },
            onOpenCredits = { pushSub(InspectorSubScreen.CREDITS) },
            onOpenTeamSync = onOpenTeamSync,
            onOpenSleepTimer = { pushSub(InspectorSubScreen.SOAKING) },
            onOpenArtist = { onOpenArtist(artistMinistry) },
            onOpenAlbum = {
                val sec = (track.durationMs / 1000L).coerceAtLeast(0L)
                val durLabel = if (sec > 0L) "%d:%02d".format(sec / 60L, sec % 60L) else "Worship"
                onOpenAlbum(
                    PlaylistCatalogData.forShelf(
                        title = SongInspectorCatalog.albumLabelFor(track),
                        tracks = listOf(track),
                        metaLabel = "${track.artist} • $durLabel"
                    )
                )
            },
            onOpenLyrics = { pushSub(InspectorSubScreen.LYRICS) },
            onOpenEqualizer = { pushSub(InspectorSubScreen.EQ) },
            backHandlerEnabled = backHandlerEnabled && inspectedTrack != null && subStack.isEmpty()
        )
    }

    val activeSub = if (inspectedTrack != null) subStack.lastOrNull() else null
    lastTrack?.let { track ->
        AnimatedContent(
            targetState = activeSub to subStack.size,
            contentKey = { (sub, _) -> sub?.name ?: "none" },
            transitionSpec = {
                when {
                    targetState.first == null -> EnterTransition.None togetherWith ScreenTransitions.sheetExit
                    initialState.first == null -> ScreenTransitions.sheetEnter togetherWith ExitTransition.None
                    targetState.second >= initialState.second ->
                        ScreenTransitions.sheetEnter togetherWith fadeOut(tween(180))
                    else -> fadeIn(tween(180)) togetherWith ScreenTransitions.sheetExit
                }
            },
            label = "inspectorSubScreens"
        ) { (sub, _) ->
            if (sub == null) return@AnimatedContent
            val subBackEnabled = backHandlerEnabled && inspectedTrack != null && sub == activeSub
            when (sub) {
                InspectorSubScreen.EQ -> EqualizerScreen(
                    onDismiss = popSub,
                    backHandlerEnabled = subBackEnabled
                )
                InspectorSubScreen.LYRICS -> SyncedLyricsScreen(
                    track = track,
                    isPlaying = isPlaying,
                    progress = progress,
                    onProgressChange = { frac ->
                        val dur = playbackState?.durationMs ?: 0L
                        if (dur > 0L) container?.audioController?.seekTo((frac * dur).toLong())
                    },
                    onTogglePlay = { container?.audioController?.playPause() },
                    onDismiss = popSub,
                    backHandlerEnabled = subBackEnabled
                )
                InspectorSubScreen.SOAKING -> SoakingTimerScreen(
                    track = track,
                    isPlaying = isPlaying,
                    progress = progress,
                    onTogglePlay = { container?.audioController?.playPause() },
                    onTimerComplete = { if (isPlaying) container?.audioController?.playPause() },
                    onOpenSettings = onOpenSettings,
                    onDismiss = popSub,
                    backHandlerEnabled = subBackEnabled
                )
                InspectorSubScreen.CREDITS -> SongCreditsScreen(
                    track = track,
                    onOpenLyrics = { pushSub(InspectorSubScreen.LYRICS) },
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
                    onDismiss = popSub,
                    backHandlerEnabled = subBackEnabled
                )
            }
        }
    }
}
