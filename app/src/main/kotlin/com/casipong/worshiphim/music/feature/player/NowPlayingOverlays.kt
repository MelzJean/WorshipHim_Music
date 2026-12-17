package com.casipong.worshiphim.music.feature.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.eq.EqualizerScreen
import com.casipong.worshiphim.music.feature.lyrics.KaraokeLyricsSheet
import com.casipong.worshiphim.music.feature.lyrics.SyncedLyricsScreen
import com.casipong.worshiphim.music.feature.soaking.SoakingTimerScreen

@Composable
fun NowPlayingOverlays(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    isEqOpen: Boolean,
    isLyricsOpen: Boolean,
    isQueueOpen: Boolean,
    isSoakingOpen: Boolean,
    isCreditsOpen: Boolean,
    isAudioOutputOpen: Boolean,
    isKaraokeOpen: Boolean,
    onProgressChange: (Float) -> Unit,
    onSeekTo: (Long) -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onOpenArtist: (WorshipMinistry) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissEq: () -> Unit,
    onDismissLyrics: () -> Unit,
    onDismissQueue: () -> Unit,
    onDismissSoaking: () -> Unit,
    onDismissCredits: () -> Unit,
    onOpenLyricsFromCredits: () -> Unit,
    onDismissAudioOutput: () -> Unit,
    onExitKaraoke: () -> Unit
) {
    AnimatedVisibility(
        visible = isEqOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        EqualizerScreen(
            onDismiss = onDismissEq,
            backHandlerEnabled = isEqOpen
        )
    }

    if (isLyricsOpen) {
        SyncedLyricsScreen(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            onProgressChange = onProgressChange,
            onTogglePlay = onTogglePlay,
            onDismiss = onDismissLyrics,
            backHandlerEnabled = isLyricsOpen
        )
    }

    AnimatedVisibility(
        visible = isQueueOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        QueueScreen(
            currentTrack = track,
            isPlaying = isPlaying,
            progress = progress,
            onSelectTrack = { selected ->
                onSelectTrack(selected)
                onDismissQueue()
            },
            onTogglePlay = onTogglePlay,
            onDismiss = onDismissQueue,
            backHandlerEnabled = isQueueOpen
        )
    }

    AnimatedVisibility(
        visible = isSoakingOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        SoakingTimerScreen(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            onTogglePlay = onTogglePlay,
            onTimerComplete = { if (isPlaying) onTogglePlay() },
            onOpenSettings = {
                onDismissSoaking()
                onOpenSettings()
            },
            onDismiss = onDismissSoaking,
            backHandlerEnabled = isSoakingOpen
        )
    }

    AnimatedVisibility(
        visible = isCreditsOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        SongCreditsScreen(
            track = track,
            onOpenLyrics = onOpenLyricsFromCredits,
            onArtistClick = {
                onDismissCredits()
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
            onDismiss = onDismissCredits,
            backHandlerEnabled = isCreditsOpen
        )
    }

    AnimatedVisibility(
        visible = isAudioOutputOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        AudioOutputScreen(
            isPlaying = isPlaying,
            onOpenSettings = {
                onDismissAudioOutput()
                onOpenSettings()
            },
            onDismiss = onDismissAudioOutput,
            backHandlerEnabled = isAudioOutputOpen
        )
    }

    AnimatedVisibility(
        visible = isKaraokeOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        KaraokeLyricsSheet(
            track = track,
            isPlaying = isPlaying,
            progress = progress,
            onProgressChange = onProgressChange,
            onTogglePlay = onTogglePlay,
            onNextTrack = onNextTrack,
            onExitKaraoke = onExitKaraoke,
            backHandlerEnabled = isKaraokeOpen
        )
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
