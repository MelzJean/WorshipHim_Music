package com.casipong.worshiphim.music.core.domain.model

import androidx.compose.runtime.Immutable

enum class ReleaseHighlightIcon {
    ALBUM,
    EQUALIZER,
    LYRICS,
    GROUPS,
    DOWNLOAD,
    INSIGHTS,
    RADIO,
    PERFORMANCE,
    SPARKLE,
    NEW_RELEASES
}

@Immutable
data class DynamicReleaseHighlight(
    val icon: ReleaseHighlightIcon,
    val useSecondaryAccent: Boolean,
    val title: String,
    val description: String
)

@Immutable
data class DynamicReleaseNotes(
    val versionTag: String,
    val heading: String,
    val subtitle: String,
    val highlights: List<DynamicReleaseHighlight>
)

object ReleaseNotesParser {
    private const val DEFAULT_HEADING = "What's New in WorshipHim Music"
    private const val DEFAULT_SUBTITLE =
        "Fresh refinements to deepen your daily worship, tune your sound, and lead with your team."

    fun parseMarkdown(
        markdown: String,
        fallbackVersionTag: String,
        maxHighlights: Int = 5
    ): DynamicReleaseNotes {
        val lines = markdown.lines().map { it.trim() }
        val versionFromHeader = lines.firstOrNull { it.startsWith("#") }
            ?.let { Regex("""v\d+\.\d+\.\d+""").find(it)?.value }
            ?: fallbackVersionTag

        val highlightsIdx = lines.indexOfFirst { line ->
            line.startsWith("### ") && (
                line.contains("highlight", ignoreCase = true) ||
                    line.contains("what's new", ignoreCase = true) ||
                    line.contains("feature", ignoreCase = true) ||
                    line.contains("change", ignoreCase = true)
                )
        }
        val introLines = if (highlightsIdx > 0) lines.subList(0, highlightsIdx) else lines
        val subtitle = introLines.firstOrNull { line ->
            line.isNotBlank() && !line.startsWith("#") && !line.startsWith("-") && !line.startsWith("*")
        }?.replace("**", "") ?: DEFAULT_SUBTITLE

        val bulletSource = if (highlightsIdx >= 0) lines.drop(highlightsIdx + 1) else lines
        val parsedHighlights = bulletSource
            .filter { it.startsWith("- ") || it.startsWith("* ") }
            .mapIndexedNotNull { index, raw -> parseBullet(raw, index) }

        return if (parsedHighlights.isEmpty()) {
            fromCatalogFallback(versionFromHeader)
        } else {
            DynamicReleaseNotes(
                versionTag = versionFromHeader,
                heading = DEFAULT_HEADING,
                subtitle = subtitle,
                highlights = parsedHighlights.take(maxHighlights)
            )
        }
    }

    fun fromCatalogFallback(versionTag: String): DynamicReleaseNotes = DynamicReleaseNotes(
        versionTag = versionTag,
        heading = DEFAULT_HEADING,
        subtitle = WhatsNewCatalog.RELEASE_SUMMARY,
        highlights = WhatsNewCatalog.highlights.mapIndexed { index, item ->
            DynamicReleaseHighlight(
                icon = iconForText("${item.title} ${item.description}"),
                useSecondaryAccent = index % 2 == 1,
                title = item.title,
                description = item.description
            )
        }
    )

    private fun parseBullet(raw: String, index: Int): DynamicReleaseHighlight? {
        val cleaned = raw.removePrefix("- ").removePrefix("* ").trim()
        if (cleaned.isBlank()) return null

        val boldMatch = Regex("""^\*\*(.+?)\*\*[:\s—–-]*(.*)$""").find(cleaned)
        val (title, description) = if (boldMatch != null) {
            boldMatch.groupValues[1].trim() to boldMatch.groupValues[2].trim()
        } else {
            val colonIdx = cleaned.indexOf(':')
            if (colonIdx in 1..48) {
                cleaned.substring(0, colonIdx).replace("**", "").trim() to
                    cleaned.substring(colonIdx + 1).replace("**", "").trim()
            } else {
                "Release Update" to cleaned.replace("**", "")
            }
        }
        val finalDesc = description.ifBlank { title }
        return DynamicReleaseHighlight(
            icon = iconForText("$title $finalDesc"),
            useSecondaryAccent = index % 2 == 1,
            title = title,
            description = finalDesc
        )
    }

    internal fun iconForText(text: String): ReleaseHighlightIcon {
        val lower = text.lowercase()
        return when {
            lower.containsAny("download", "offline", "folder", "storage", "local", "cache", "apk", "install") ->
                ReleaseHighlightIcon.DOWNLOAD
            lower.containsAny("update", "release", "alert", "notification", "bell", "badge") ->
                ReleaseHighlightIcon.NEW_RELEASES
            lower.containsAny("lyric", "lyrics", "chords", "chord") -> ReleaseHighlightIcon.LYRICS
            lower.containsAny("radio", "station", "broadcast", "live christian") -> ReleaseHighlightIcon.RADIO
            lower.containsAny("eq", "equalizer", "reverb", "audio", "dac", "sound", "gapless", "crossfade", "loudness", "musical key", "bpm") ->
                ReleaseHighlightIcon.EQUALIZER
            lower.containsAny("recap", "insight", "stats", "minutes", "analytics") -> ReleaseHighlightIcon.INSIGHTS
            lower.containsAny("team", "lineup", "line-up", "group", "ministry", "artist", "follow", "share", "sync") ->
                ReleaseHighlightIcon.GROUPS
            lower.containsAny("album", "now playing", "wallpaper", "lockscreen", "artwork", "cover", "swipe", "full-bleed") ->
                ReleaseHighlightIcon.ALBUM
            lower.containsAny("fix", "bug", "crash", "performance", "faster", "speed", "smooth", "reliable", "playback", "pre-fetch", "queue", "search", "splash", "deprecation", "warning") ->
                ReleaseHighlightIcon.PERFORMANCE
            lower.containsAny("coffee", "gcash", "about", "support") ->
                ReleaseHighlightIcon.NEW_RELEASES
            else -> ReleaseHighlightIcon.SPARKLE
        }
    }

    fun destinationForText(text: String): Pair<WhatsNewDestination, String>? {
        val lower = text.lowercase()
        return when {
            lower.containsAny("equalizer", "15-band eq", "reverb") ->
                WhatsNewDestination.EQUALIZER to "Try in 15-Band EQ"
            lower.containsAny("team", "lineup", "line-up") ->
                WhatsNewDestination.TEAM_LINEUP to "Open Team Lineup"
            lower.containsAny("recap", "insight") ->
                WhatsNewDestination.WORSHIP_RECAP to "View Worship Recap"
            else -> null
        }
    }

    private fun String.containsAny(vararg tokens: String): Boolean = tokens.any { contains(it) }
}
