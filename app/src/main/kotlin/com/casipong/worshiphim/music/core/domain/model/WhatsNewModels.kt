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
    const val LATEST_VERSION_BADGE = "v2.0.0"
    const val RELEASE_TITLE = "WorshipHim Music v2.0.0"
    const val RELEASE_META = "Version 2.0.0 • Dec 2026"
    const val RELEASE_INSTALLED_META = "Installed • Version 2.0.0 (Build 2)"
    const val RELEASE_SUMMARY =
        "Live Worship Updates & release alerts, 3-dots Track Action Menu, musical key detection & smart queue chaining, fluid Now Playing swipe gestures, and full Artist Profiles."

    val highlights = listOf(
        ReleaseHighlightItem(
            id = "updates-alerts",
            title = "Live Worship Updates & Release Alerts",
            description = "Real-time Worship Updates feed with new ministry releases, unread bell dot, launch update dialog, and background new-version notifications.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP
        ),
        ReleaseHighlightItem(
            id = "track-action-menu",
            title = "Track Action Menu & Song Inspector",
            description = "Elevated 3-dots Liquid Glass action sheet for Play Next, Playlists, Downloads, Chords, Synced Lyrics, Share, and Heart/Like toggles.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "key-smart-queue",
            title = "Musical Key Detection & Smart Queue",
            description = "Pure-Kotlin musical key & BPM detection in Audio Specs and Track Menu, with harmonic key + tempo sequential queue chaining.",
            actionLabel = "Try in 15-Band EQ",
            destination = WhatsNewDestination.EQUALIZER
        ),
        ReleaseHighlightItem(
            id = "now-playing-gestures",
            title = "Fluid Now Playing Swipes & Full-Bleed Views",
            description = "Horizontal artwork swipe with next/prev peek, 3s auto-hiding top bar, swipe-down Queue sheet, and full-bleed backdrops on Lyrics & Output.",
            actionLabel = "View Worship Recap",
            destination = WhatsNewDestination.WORSHIP_RECAP,
            useSecondaryAccent = true
        ),
        ReleaseHighlightItem(
            id = "artist-profiles",
            title = "Artist Profiles & All Uploaded Songs",
            description = "Tap any artist from Now Playing or Search to browse Popular Songs, Albums, and All Uploaded Songs (Latest / A–Z) with artist-only queueing and persisted Follow.",
            actionLabel = "Open Team Lineup",
            destination = WhatsNewDestination.TEAM_LINEUP
        ),
        ReleaseHighlightItem(
            id = "search-eq-polish",
            title = "Adaptive Search Bar & Default-Off EQ",
            description = "Theme-adaptive taller search bar with end-of-text cursor fix, smoother splash docking, and 15-Band EQ & Loudness Boost off by default.",
            actionLabel = "Try in 15-Band EQ",
            destination = WhatsNewDestination.EQUALIZER,
            useSecondaryAccent = true
        )
    )

    val previousReleases = listOf(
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
