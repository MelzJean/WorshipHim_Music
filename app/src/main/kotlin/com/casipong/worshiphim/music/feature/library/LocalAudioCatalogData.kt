package com.casipong.worshiphim.music.feature.library

import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.LocalAudioTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.HomeCatalogData

object LocalAudioCatalogData {
    val tracks: List<LocalAudioTrackItem> = listOf(
        LocalAudioTrackItem(
            id = "local-tapat-ka",
            title = "Tapat Ka Kailanman",
            subtitle = "Victory Worship • 98.4 MB",
            formatBadge = "FLAC 24b",
            isLossless = true,
            hasSyncedLyrics = true,
            track = HomeCatalogData.spotlightTrack
        ),
        LocalAudioTrackItem(
            id = "local-goodness",
            title = "Goodness of God",
            subtitle = "Bethel Music • 84.1 MB",
            formatBadge = "FLAC 24b",
            isLossless = true,
            hasSyncedLyrics = true,
            track = HomeCatalogData.quickPicks[2]
        ),
        LocalAudioTrackItem(
            id = "local-it-is-well",
            title = "It Is Well (Acoustic)",
            subtitle = "Local MP3 • 9.6 MB • .lrc",
            formatBadge = "MP3 320k",
            isLossless = false,
            hasSyncedLyrics = true,
            track = HomeCatalogData.devotionalHymns.firstOrNull() ?: WorshipTrack(
                id = "local-hymn-it-is-well",
                title = "It Is Well (Acoustic)",
                artist = "Norton Hall Band",
                subtitle = "Norton Hall Band • Acoustic Hymns",
                artworkUrl = HomeCatalogData.quickPicks[3].artworkUrl,
                genre = HomeGenre.HYMNS,
                accentHue = 0xFFB45309
            )
        ),
        LocalAudioTrackItem(
            id = "local-faithfulness",
            title = "Great Is Thy Faithfulness",
            subtitle = "Maranatha! Singers • 72.0 MB",
            formatBadge = "FLAC 16b",
            isLossless = true,
            hasSyncedLyrics = false,
            track = HomeCatalogData.devotionalHymns.lastOrNull() ?: HomeCatalogData.quickPicks[3]
        )
    )
}
