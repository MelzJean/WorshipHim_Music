package com.casipong.worshiphim.music.core.domain.model

enum class ExploreCategoryIcon {
    CELEBRATION,
    GROUPS,
    SUNNY,
    BOOK,
    MUSIC_NOTE,
    PIANO,
    HEADPHONES
}

data class ExploreCategory(
    val id: String,
    val title: String,
    val icon: ExploreCategoryIcon,
    val useSecondaryAccent: Boolean,
    val targetGenre: HomeGenre
)

data class WorshipMinistry(
    val id: String,
    val name: String,
    val avatarUrl: String,
    val useSecondaryRing: Boolean,
    val accentHue: Long
)

data class ExplorePlaylistItem(
    val id: String,
    val title: String,
    val curator: String,
    val trackCount: Long,
    val artworkUrl: String,
    val playlistUrl: String
)
