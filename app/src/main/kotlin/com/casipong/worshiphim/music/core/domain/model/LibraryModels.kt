package com.casipong.worshiphim.music.core.domain.model

enum class LibraryFilter(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    LIKED_SONGS("Liked Songs"),
    DOWNLOADED("Downloaded"),
    ARTISTS("Artists")
}

data class LibraryCollectionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val isDownloaded: Boolean,
    val filterCategory: LibraryFilter,
    val accentHue: Long
)

data class QueueEntry(
    val track: WorshipTrack,
    val durationLabel: String
)
