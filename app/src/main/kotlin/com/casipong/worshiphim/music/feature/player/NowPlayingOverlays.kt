package com.casipong.worshiphim.music.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.eq.EqualizerScreen
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.lyrics.SyncedLyricsSheet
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
    onProgressChange: (Float) -> Unit,
    onSeekTo: (Long) -> Unit,
    onSelectTrack: (WorshipTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenArtist: (WorshipMinistry) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissEq: () -> Unit,
    onDismissLyrics: () -> Unit,
    onDismissQueue: () -> Unit,
    onDismissSoaking: () -> Unit,
    onDismissCredits: () -> Unit,
    onOpenLyricsFromCredits: () -> Unit,
    onDismissAudioOutput: () -> Unit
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
        SyncedLyricsSheet(
            track = track,
            onSeekTo = onSeekTo,
            onDismiss = onDismissLyrics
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
                val ministry = ExploreCatalogData.ministries.firstOrNull {
                    track.artist.contains(it.name, ignoreCase = true)
                } ?: ExploreCatalogData.ministries.first()
                onOpenArtist(ministry)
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
}
