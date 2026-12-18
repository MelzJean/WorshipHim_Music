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
    const val LATEST_VERSION_BADGE = "v3.0.1"
    const val RELEASE_TITLE = "WorshipHim Music v3.0.1"
    const val RELEASE_META = "Version 3.0.1 • Dec 2026"
    const val RELEASE_INSTALLED_META = "Installed • Version 3.0.1 (Build 5)"
    const val RELEASE_SUMMARY = "Minor bug fix."

    val highlights = listOf(
        ReleaseHighlightItem(
            id = "minor-bug-fix",
            title = "Minor Bug Fix",
            description = "Minor bug fix.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP
        )
    )

    val previousReleases = listOf(
        PreviousReleaseItem(
            versionBuild = "v3.0.1 • Build 5",
            dateLabel = "Dec 2026",
            summary = "Minor bug fix."
        ),
        PreviousReleaseItem(
            versionBuild = "v3.0.0 • Build 4",
            dateLabel = "Dec 2026",
            summary = "Background OTA pre-download, redesigned Update Available modal, edge-to-edge navigation & player dock, fluid Settings sub-screens, and splash version badge.",
            useSecondaryAccent = true
        ),
        PreviousReleaseItem(
            versionBuild = "v2.1.0 • Build 3",
            dateLabel = "Dec 2026",
            summary = "In-app APK downloader, guided install permission flow, red Settings update badge, What's New in-app updates, and deprecation fixes."
        ),
        PreviousReleaseItem(
            versionBuild = "v2.0.0 • Build 2",
            dateLabel = "Dec 2026",
            summary = "Live Worship Updates, 3-dots Track Action Menu, musical key detection & smart queue chaining, fluid Now Playing swipe gestures, and full Artist Profiles.",
            useSecondaryAccent = true
        ),
        PreviousReleaseItem(
            versionBuild = "v1.0.0 • Build 1",
            dateLabel = "Dec 2026",
            summary = "WorshipHim Music v1.0.0 with Liquid Glass & Pure OLED UI, 15-Band EQ, synced lyrics, live BPM, offline downloads, 24/7 radio, and Daily/Weekly/Monthly/Yearly Worship Recaps."
        )
    )
}
