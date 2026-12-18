package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class WhatsNewDestination {
    EQUALIZER,
    TEAM_LINEUP,
    WORSHIP_RECAP
}

@Immutable
data class ReleaseHighlightItem(
    val id: String,
    val title: String,
    val description: String,
    val actionLabel: String,
    val destination: WhatsNewDestination,
    val useSecondaryAccent: Boolean = false
)

@Immutable
data class PreviousReleaseItem(
    val versionBuild: String,
    val dateLabel: String,
    val summary: String,
    val useSecondaryAccent: Boolean = false
)

object WhatsNewCatalog {
    const val LATEST_VERSION_BADGE = "v1.0.0"
    const val RELEASE_TITLE = "WorshipHim Music v1.0.0"
    const val RELEASE_META = "Version 1.0.0 • Dec 2026"
    const val RELEASE_INSTALLED_META = "Installed • Version 1.0.0 (Build 1)"
    const val RELEASE_SUMMARY =
        "Initial release — ad-free Gospel & CCM streaming, offline downloads, synced lyrics, 15-Band EQ, Pure OLED & worship palettes, live BPM inspector, and Daily/Weekly/Monthly/Yearly Worship Recaps."

    val highlights = listOf(
        ReleaseHighlightItem(
            id = "spatial-reverb",
            title = "Studio Audio & 15-Band Equalizer",
            description = "Sanctuary & AutoEQ presets, gapless playback, crossfade, loudness normalization, and USB DAC bit-perfect mode.",
            actionLabel = "Try in 15-Band EQ",
            destination = WhatsNewDestination.EQUALIZER
        ),
        ReleaseHighlightItem(
            id = "worship-recap",
            title = "Daily, Weekly, Monthly & Yearly Recaps",
            description = "Morning devotion recaps on first opening with streaks, top ministries, share cards, and automatic JSON reinstall backup.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "lyrics-heart",
            title = "Full-Bleed Now Playing & Synced Lyrics",
            description = "Double-tap album art to heart songs, follow time-synced lyrics, and inspect live-detected song BPM & audio specs.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP
        ),
        ReleaseHighlightItem(
            id = "themes-seasons",
            title = "Liquid Glass, Pure OLED & Seasonal Effects",
            description = "Dark Obsidian, Pure OLED, and Light Alabaster themes, five worship palettes, and subtle seasonal snow, dawn, summer, and rain.",
            actionLabel = "Try in 15-Band EQ",
            destination = WhatsNewDestination.EQUALIZER,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "offline-radio",
            title = "Offline Downloads & 24/7 Christian Radio",
            description = "Save worship sets to a custom folder, scan local audio, or stream live Gospel and Christian radio stations.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP
        ),
        ReleaseHighlightItem(
            id = "team-sync",
            title = "Worship Team Line-Up Sync",
            description = "Share Sunday service setlists, song keys, and synced lyrics with your ministry team.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP,
            useSecondaryAccent = true
        )
    )

    val previousReleases = listOf(
        PreviousReleaseItem(
            versionBuild = "v1.0.0 • Build 1",
            dateLabel = "Dec 2026",
            summary = "Initial release with Liquid Glass & Pure OLED UI, 15-Band EQ, synced lyrics, live BPM, offline downloads, 24/7 radio, and Daily/Weekly/Monthly/Yearly Worship Recaps."
        )
    )
}
