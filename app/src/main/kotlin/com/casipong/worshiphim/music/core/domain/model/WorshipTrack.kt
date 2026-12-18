package com.casipong.worshiphim.music.core.domain.model

enum class HomeGenre(val label: String) {
    FOR_YOU("For You"),
    CONTEMPORARY("Contemporary"),
    GOSPEL_CHOIR("Tagalog Worship"),
    ANTHEMS("Praise & Worship"),
    HYMNS("Hymns"),
    ACOUSTIC("Acoustic"),
    SOAKING("Soaking")
}

enum class BottomNavTab(val label: String) {
    HOME("Home"),
    EXPLORE("Explore"),
    LIBRARY("Library")
}

data class WorshipTrack(
    val id: String,
    val title: String,
    val artist: String,
    val subtitle: String,
    val artworkUrl: String,
    val genre: HomeGenre,
    val accentHue: Long = 0xFF7C5CFF,
    val streamUrl: String = "",
    val lowBitrateUrl: String = "",
    val bitrateKbps: Int = 320,
    val durationMs: Long = 0L,
    val isLiveRadio: Boolean = false,
    val isLocal: Boolean = false,
    val releaseYear: Int? = null,
    val clipStartMs: Long? = null,
    val clipEndMs: Long? = null,
    val renditionTag: String? = null,
    val sourceBadge: String = "YouTube"
) {
    val isClippedSegment: Boolean
        get() = clipStartMs != null && clipEndMs != null

    val hasCoverPhoto: Boolean
        get() {
            val clean = artworkUrl.trim()
            if (clean.isEmpty()) return false
            val lower = clean.lowercase()
            if (lower == "null" || lower == "none" || lower == "n/a") return false
            return lower.startsWith("http://") ||
                lower.startsWith("https://") ||
                lower.startsWith("content://") ||
                lower.startsWith("file://")
        }
}

data class WorshipShelf(
    val id: String,
    val title: String,
    val genre: HomeGenre,
    val tracks: List<WorshipTrack>
)

data class HomeFeedContent(
    val spotlight: WorshipTrack?,
    val quickPicks: List<WorshipTrack>,
    val trending: List<WorshipTrack>,
    val devotionalHymns: List<WorshipTrack>,
    val extraShelves: List<WorshipShelf> = emptyList()
)
