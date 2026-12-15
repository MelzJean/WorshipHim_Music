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
    const val LATEST_VERSION_BADGE = "v2.5.0"
    const val RELEASE_TITLE = "Sanctuary Spatial Release"
    const val RELEASE_META = "Version 2.5.0 • Dec 15, 2026 • 42.8 MB"
    const val RELEASE_INSTALLED_META = "Installed • Version 2.5.0 (Build 2501)"
    const val RELEASE_SUMMARY =
        "Brings room-calibrated Sanctuary Spatial Reverb, real-time Worship Team Line-Up sync, and monthly Worship Recap insights."

    val highlights = listOf(
        ReleaseHighlightItem(
            id = "spatial-reverb",
            title = "Sanctuary Spatial Reverb",
            description = "Room-calibrated acoustic warmth tuned for live gospel choirs and acoustic sets.",
            actionLabel = "Try in 15-Band EQ",
            destination = WhatsNewDestination.EQUALIZER
        ),
        ReleaseHighlightItem(
            id = "team-sync",
            title = "Worship Team Line-Up Sync",
            description = "Share Sunday service setlists, song keys, and synced lyrics with your ministry team.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "worship-recap",
            title = "Worship Recap & Insights",
            description = "Review your monthly devotional listening minutes and top gospel ministries.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP
        )
    )

    val previousReleases = listOf(
        PreviousReleaseItem(
            versionBuild = "v2.4.0 • Build 2408",
            dateLabel = "Dec 2026",
            summary = "Liquid Glass redesign, 15-Band EQ, and USB DAC bit-perfect playback."
        ),
        PreviousReleaseItem(
            versionBuild = "v2.3.2 • Build 2320",
            dateLabel = "Nov 2026",
            summary = "Gapless worship transitions and custom offline download folder support.",
            useSecondaryAccent = true
        ),
        PreviousReleaseItem(
            versionBuild = "v2.3.0 • Build 2304",
            dateLabel = "Oct 2026",
            summary = "Offline synced lyrics cache and faster local FLAC library indexing."
        )
    )
}
