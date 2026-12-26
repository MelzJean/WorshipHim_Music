package com.casipong.worshiphim.music.feature.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.saveable.Saver
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.ScreenTransitions
import com.casipong.worshiphim.music.feature.eq.EqualizerScreen
import com.casipong.worshiphim.music.feature.lyrics.SyncedLyricsScreen
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
import com.casipong.worshiphim.music.feature.soaking.SoakingTimerScreen
import com.casipong.worshiphim.music.feature.support.BuyMeACoffeeScreen

enum class NowPlayingOverlay {
    EQ, LYRICS, QUEUE, SOAKING, CREDITS, INSPECTOR, AUDIO_OUTPUT, SUPPORT
}

internal val NowPlayingOverlayStackSaver: Saver<List<NowPlayingOverlay>, Any> = Saver(
    save = { stack -> ArrayList(stack.map { it.name }) },
    restore = { raw ->
        (raw as? List<*>)?.mapNotNull { name ->
            (name as? String)?.let { runCatching { NowPlayingOverlay.valueOf(it) }.getOrNull() }
        }.orEmpty()
    }
)

@Composable
fun NowPlayingOverlays(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    activeOverlay: NowPlayingOverlay?,
    stackDepth: Int,
    parentBackEnabled: Boolean,
    onProgressChange: (Float) -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenArtist: (WorshipMinistry) -> Unit,
    onOpenTeamSync: () -> Unit = {},
    onOpenAlbum: (PlaylistDetailData) -> Unit = {},
    onOpenSettings: () -> Unit,
    onPushOverlay: (NowPlayingOverlay) -> Unit,
    onPopOverlay: () -> Unit,
    onClearOverlays: () -> Unit = onPopOverlay
) {
    AnimatedContent(
        targetState = activeOverlay to stackDepth,
        contentKey = { (overlay, _) -> overlay?.name ?: "none" },
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val transform = when {
                targetState.first == null -> EnterTransition.None togetherWith ScreenTransitions.sheetExit
                initialState.first == null -> ScreenTransitions.sheetEnter togetherWith ExitTransition.None
                targetState.second >= initialState.second ->
                    ScreenTransitions.sheetEnter togetherWith fadeOut(tween(180))
                else -> fadeIn(tween(180)) togetherWith ScreenTransitions.sheetExit
            }
            transform using SizeTransform(clip = false) { _, _ -> snap() }
        },
        label = "nowPlayingOverlays"
    ) { (overlay, _) ->
        if (overlay == null) {
            Box(modifier = Modifier.fillMaxSize())
            return@AnimatedContent
        }
        val backEnabled = parentBackEnabled && overlay == activeOverlay
        when (overlay) {
            NowPlayingOverlay.EQ -> EqualizerScreen(
                onDismiss = onPopOverlay,
                backHandlerEnabled = backEnabled
            )
            NowPlayingOverlay.LYRICS -> SyncedLyricsScreen(
                track = track,
                isPlaying = isPlaying,
                progress = progress,
                onProgressChange = onProgressChange,
                onTogglePlay = onTogglePlay,
                onDismiss = onPopOverlay,
                backHandlerEnabled = backEnabled
            )
            NowPlayingOverlay.QUEUE -> QueueScreen(
                currentTrack = track,
                isPlaying = isPlaying,
                progress = progress,
                onSelectTrack = { selected -> onSelectTrack(selected); onPopOverlay() },
                onTogglePlay = onTogglePlay,
                onDismiss = onPopOverlay,
                backHandlerEnabled = backEnabled
            )
            NowPlayingOverlay.SOAKING -> SoakingTimerScreen(
                track = track,
                isPlaying = isPlaying,
                progress = progress,
                onTogglePlay = onTogglePlay,
                onTimerComplete = { if (isPlaying) onTogglePlay() },
                onOpenSettings = { onClearOverlays(); onOpenSettings() },
                onDismiss = onPopOverlay,
                backHandlerEnabled = backEnabled
            )
            NowPlayingOverlay.CREDITS -> SongCreditsScreen(
                track = track,
                onOpenLyrics = { onPushOverlay(NowPlayingOverlay.LYRICS) },
                onArtistClick = {
                    onClearOverlays()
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
                onDismiss = onPopOverlay,
                backHandlerEnabled = backEnabled
            )
            NowPlayingOverlay.INSPECTOR -> {
                val artistMinistry = WorshipMinistry(
                    id = "artist-${track.artist.lowercase().replace(" ", "-")}",
                    name = track.artist,
                    avatarUrl = track.artworkUrl,
                    useSecondaryRing = false,
                    accentHue = track.accentHue
                )
                SongInspectorScreen(
                    track = track,
                    onDismiss = onPopOverlay,
                    onOpenCredits = { onPushOverlay(NowPlayingOverlay.CREDITS) },
                    onOpenTeamSync = { onClearOverlays(); onOpenTeamSync() },
                    onOpenSleepTimer = { onPushOverlay(NowPlayingOverlay.SOAKING) },
                    onOpenArtist = { onClearOverlays(); onOpenArtist(artistMinistry) },
                    onOpenAlbum = {
                        val albumTitle = SongInspectorCatalog.albumLabelFor(track)
                        val sec = (track.durationMs / 1000L).coerceAtLeast(0L)
                        val durLabel = if (sec > 0L) "%d:%02d".format(sec / 60L, sec % 60L) else "Worship"
                        onClearOverlays()
                        onOpenAlbum(
                            PlaylistCatalogData.forShelf(
                                title = albumTitle,
                                tracks = listOf(track),
                                metaLabel = "${track.artist} • $durLabel"
                            )
                        )
                    },
                    onOpenLyrics = { onPushOverlay(NowPlayingOverlay.LYRICS) },
                    onOpenEqualizer = { onPushOverlay(NowPlayingOverlay.EQ) },
                    backHandlerEnabled = backEnabled
                )
            }
            NowPlayingOverlay.AUDIO_OUTPUT -> AudioOutputScreen(
                isPlaying = isPlaying,
                onOpenSettings = { onClearOverlays(); onOpenSettings() },
                onDismiss = onPopOverlay,
                track = track,
                backHandlerEnabled = backEnabled
            )
            NowPlayingOverlay.SUPPORT -> BuyMeACoffeeScreen(
                onDismiss = onPopOverlay,
                backHandlerEnabled = backEnabled
            )
        }
    }
}

internal fun launchWorshipHimChords(context: android.content.Context, songTitle: String) {
    val pkg = "com.casipong.worshiphim"
    val launch = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtra("search_query", songTitle)
        putExtra("song_title", songTitle)
    } ?: Intent(Intent.ACTION_VIEW).apply {
        setPackage(pkg)
        putExtra("query", songTitle)
        putExtra("search_query", songTitle)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(launch) }.isFailure) {
        Toast.makeText(context, "WorshipHim app not installed", Toast.LENGTH_SHORT).show()
    }
}
