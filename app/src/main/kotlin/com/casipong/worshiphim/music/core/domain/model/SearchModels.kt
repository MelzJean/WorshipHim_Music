package com.casipong.worshiphim.music.core.domain.model

enum class SearchFilter(val label: String) {
    TOP("Top"),
    SONGS("Songs"),
    MINISTRIES("Ministries"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums")
}

data class SearchSongMatch(
    val track: WorshipTrack,
    val durationLabel: String
)
