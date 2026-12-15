package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class LocalAudioFilter(val label: String) {
    ALL("All (16)"),
    LOSSLESS_FLAC("Lossless FLAC"),
    LOCAL_MP3("Local MP3"),
    SYNCED_LRC("Synced .lrc")
}

@Immutable
data class LocalAudioTrackItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val formatBadge: String,
    val isLossless: Boolean,
    val hasSyncedLyrics: Boolean,
    val track: WorshipTrack
)
