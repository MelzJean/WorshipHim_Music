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
    const val RELEASE_TITLE = "Initial WorshipHim Release"
    const val RELEASE_META = "Version 1.0.0 • Dec 2026"
    const val RELEASE_INSTALLED_META = "Installed • Version 1.0.0 (Build 1)"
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
            versionBuild = "v1.0.0 • Build 1",
            dateLabel = "Dec 2026",
            summary = "Initial release with Liquid Glass UI, 15-Band EQ, synced lyrics, offline downloads, and full-bleed lockscreen artwork."
        )
    )
}
