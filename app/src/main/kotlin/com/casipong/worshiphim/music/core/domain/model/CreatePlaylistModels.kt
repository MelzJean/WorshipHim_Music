package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class PlaylistVisibility(val label: String) {
    WORSHIP_TEAM("Worship Team"),
    PRIVATE("Private"),
    PUBLIC("Public")
}

@Immutable
data class SuggestedWorshipSong(
    val id: String,
    val track: WorshipTrack,
    val durationLabel: String
)
