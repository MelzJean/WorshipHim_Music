package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class ReleaseArchiveCategory(val label: String) {
    ALL("All Releases"),
    AUDIO("Audio"),
    LYRICS("Lyrics"),
    DESIGN("Design")
}

@Immutable
data class ReleaseArchiveEntry(
    val versionTag: String,
    val buildLabel: String,
    val dateLabel: String,
    val title: String,
    val categories: Set<ReleaseArchiveCategory>,
    val highlights: List<DynamicReleaseHighlight>,
    val isCurrent: Boolean = false
)

object UpdateHistoryCatalog {

    fun fromReleaseMarkdown(
        tagName: String,
        releaseName: String,
        publishedDate: String,
        body: String,
        currentVersionTag: String
    ): ReleaseArchiveEntry {
        val cleanTag = if (tagName.startsWith("v", ignoreCase = true)) tagName else "v$tagName"
        val parsed = ReleaseNotesParser.parseMarkdown(body, cleanTag, maxHighlights = 8)
        val categories = inferCategories(parsed.highlights)
        val dateText = publishedDate.take(10).ifBlank { "Recent" }
        return ReleaseArchiveEntry(
            versionTag = cleanTag,
            buildLabel = if (cleanTag == currentVersionTag) "Current" else "GitHub",
            dateLabel = dateText,
            title = releaseName.ifBlank { "WorshipHim Music $cleanTag" },
            categories = categories,
            highlights = parsed.highlights,
            isCurrent = cleanTag.equals(currentVersionTag, ignoreCase = true)
        )
    }

    fun fallbackEntries(currentVersionTag: String, currentBuild: Int): List<ReleaseArchiveEntry> {
        val currentHighlights = ReleaseNotesParser.fromCatalogFallback(currentVersionTag).highlights
        val v1Highlights = listOf(
            DynamicReleaseHighlight(
                icon = ReleaseHighlightIcon.SPARKLE,
                useSecondaryAccent = false,
                title = "Pure Gospel & CCM Discovery",
                description = "Browse curated worship tracks, anthems, hymns, and acoustic sessions without needing to sign in."
            ),
            DynamicReleaseHighlight(
                icon = ReleaseHighlightIcon.ALBUM,
                useSecondaryAccent = true,
                title = "Full-Bleed Now Playing & Synced Lyrics",
                description = "Edge-to-edge album artwork, double-tap to heart, live time-synced lyrics, and optional lockscreen wallpaper."
            ),
            DynamicReleaseHighlight(
                icon = ReleaseHighlightIcon.INSIGHTS,
                useSecondaryAccent = false,
                title = "Daily, Weekly, Monthly & Yearly Recaps",
                description = "Automatic morning devotion recaps on first opening with share cards and JSON device backup & restore."
            ),
            DynamicReleaseHighlight(
                icon = ReleaseHighlightIcon.EQUALIZER,
                useSecondaryAccent = true,
                title = "15-Band Equalizer & Studio Audio",
                description = "Sanctuary & AutoEQ presets, gapless playback, crossfade, loudness normalization, and USB DAC bit-perfect mode."
            ),
            DynamicReleaseHighlight(
                icon = ReleaseHighlightIcon.RADIO,
                useSecondaryAccent = false,
                title = "Offline Downloads & 24/7 Christian Radio",
                description = "Custom download folder support, local audio scanning, and live Christian, Gospel & Worship radio stations."
            )
        )
        val currentEntry = ReleaseArchiveEntry(
            versionTag = currentVersionTag,
            buildLabel = "Build $currentBuild",
            dateLabel = "Dec 2026",
            title = "WorshipHim Music $currentVersionTag",
            categories = inferCategories(currentHighlights),
            highlights = currentHighlights,
            isCurrent = true
        )
        return if (currentVersionTag == "v1.0.0") {
            listOf(currentEntry)
        } else {
            listOf(
                currentEntry,
                ReleaseArchiveEntry(
                    versionTag = "v1.0.0",
                    buildLabel = "Build 1",
                    dateLabel = "Dec 2026",
                    title = "WorshipHim Music v1.0.0",
                    categories = inferCategories(v1Highlights),
                    highlights = v1Highlights,
                    isCurrent = false
                )
            )
        }
    }

    private fun inferCategories(highlights: List<DynamicReleaseHighlight>): Set<ReleaseArchiveCategory> {
        val result = mutableSetOf<ReleaseArchiveCategory>()
        highlights.forEach { item ->
            when (item.icon) {
                ReleaseHighlightIcon.EQUALIZER,
                ReleaseHighlightIcon.RADIO,
                ReleaseHighlightIcon.DOWNLOAD,
                ReleaseHighlightIcon.PERFORMANCE -> result += ReleaseArchiveCategory.AUDIO
                ReleaseHighlightIcon.LYRICS -> result += ReleaseArchiveCategory.LYRICS
                ReleaseHighlightIcon.ALBUM,
                ReleaseHighlightIcon.SPARKLE,
                ReleaseHighlightIcon.GROUPS,
                ReleaseHighlightIcon.INSIGHTS,
                ReleaseHighlightIcon.NEW_RELEASES -> result += ReleaseArchiveCategory.DESIGN
            }
        }
        if (result.isEmpty()) result += ReleaseArchiveCategory.DESIGN
        return result
    }
}
