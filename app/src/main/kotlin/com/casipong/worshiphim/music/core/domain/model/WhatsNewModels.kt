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
    const val LATEST_VERSION_BADGE = "v2.1.0"
    const val RELEASE_TITLE = "WorshipHim Music v2.1.0"
    const val RELEASE_META = "Version 2.1.0 • Dec 2026"
    const val RELEASE_INSTALLED_META = "Installed • Version 2.1.0 (Build 3)"
    const val RELEASE_SUMMARY =
        "Seamless in-app APK updates with live progress, guided install permission prompts, a red Settings update badge, and cleaner Kotlin code."

    val highlights = listOf(
        ReleaseHighlightItem(
            id = "in-app-downloader",
            title = "In-App APK Downloader",
            description = "Download new WorshipHim Music releases directly inside the app with a live progress bar—no browser needed.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP
        ),
        ReleaseHighlightItem(
            id = "install-permission",
            title = "Guided Install Permission",
            description = "Checks app install permission automatically, guides you to Allow from this source when needed, and opens the installer right away.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "settings-update-dot",
            title = "Settings Update Badge",
            description = "Shows a red notification dot on the Settings gear icon across screens whenever an update is waiting, even if you tap Later.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP
        ),
        ReleaseHighlightItem(
            id = "whats-new-in-app",
            title = "What's New In-App Updates",
            description = "Download, track progress, and install new releases directly from the What's New hero card.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "deprecation-cleanup",
            title = "Deprecation & Warning Fixes",
            description = "Resolved Media3, Room, NewPipe, and Kotlin compiler deprecation and null-safety warnings for cleaner builds.",
            actionLabel = "Try in 15-Band EQ",
            destination = WhatsNewDestination.EQUALIZER
        )
    )

    val previousReleases = listOf(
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
