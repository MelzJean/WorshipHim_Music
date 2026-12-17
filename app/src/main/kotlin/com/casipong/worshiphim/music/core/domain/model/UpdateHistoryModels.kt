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
        return listOf(
            ReleaseArchiveEntry(
                versionTag = currentVersionTag,
                buildLabel = "Build $currentBuild",
                dateLabel = "Dec 2026",
                title = "Initial WorshipHim Release",
                categories = inferCategories(currentHighlights),
                highlights = currentHighlights,
                isCurrent = true
            )
        )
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
