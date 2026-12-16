package com.casipong.worshiphim.music.core.network

object WorshipSearchFilter {

    private const val MIN_DURATION_SEC = 60L
    private const val MAX_DURATION_SEC = 12 * 60L

    private val BLOCKED_KEYWORDS = listOf(
        "hugot", "sawi", "crush", "jowa", "ligaw", "breakup", "heartbreak",
        "party", "club", "edm", "hip hop", "hiphop", "rap", "opm", "pinoy rock",
        "banda", "karaoke", "videoke", "minus one", "instrumental minus",
        "romance", "love song", "tiktok", "prank", "vlog", "podcast",
        "sermon", "preaching", "full album", "nonstop", "compilation",
        "1 hour", "2 hours", "3 hours",
        "children", "kids", "childrens", "children's", "sunday school",
        "toddler", "nursery", "little praise", "action song", "junior", "childrens choir"
    )

    private val BLOCKED_ARTISTS = listOf(
        "aegis", "angeline quinto", "moira", "ben&ben", "ben & ben", "shean",
        "francis m", "6cyclemind", "sb19", "bini", "zack tabudlo", "arthur nery",
        "juan karlos", "flow g", "skusta clee", "kyle echarri", "maki"
    )

    private val WORSHIP_CONTEXT_KEYWORDS = listOf(
        "worship", "praise", "gospel", "christian", "hymn", "jesus", "lord", "christ",
        "god", "spirit", "holy", "panginoon", "diyos", "hesus", "papuri", "luwalhati",
        "salamat", "nagkulang", "victory", "hillsong", "elevation", "bethel", "maverick",
        "musikatha", "malayang", "faithmusic", "jmcim", "maranatha", "planetshakers",
        "upperroom", "ccf", "don moen", "sinach", "israel houghton", "papuri singer",
        "inc", "himig heswita", "sambahin", "dakila", "awit ng pagsamba"
    )

    fun appendWorshipContext(userQuery: String): String {
        val trimmed = normalizeQuery(userQuery)
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase()
        val hasContext = WORSHIP_CONTEXT_KEYWORDS.any { it in lower }
        val wordCount = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        return if (hasContext || wordCount > 2) trimmed else "$trimmed worship"
    }

    fun normalizeQuery(raw: String): String {
        var q = raw.trim().replace(Regex("\\s+"), " ")
        val lower = " ${q.lowercase()} "
        val replacements = listOf("dika " to "di ka ", "dimo " to "di mo ", "sayo" to "sa yo", "sakanya" to "sa kanya")
        var out = " $lower"
        replacements.forEach { (from, to) -> out = out.replace(from, to) }
        // preserve original casing minimally by rebuilding from normalized lower when changed
        val normalized = out.trim()
        return if (normalized == q.lowercase()) q else normalized
    }

    fun isChristianWorshipTrack(
        title: String,
        artist: String,
        durationSec: Long,
        queryContext: String = ""
    ): Boolean {
        if (durationSec !in MIN_DURATION_SEC..MAX_DURATION_SEC) return false
        val haystack = "$title $artist".lowercase()
        val query = queryContext.lowercase()
        if (BLOCKED_KEYWORDS.any { it in haystack }) return false
        if (BLOCKED_ARTISTS.any { it in haystack }) return false
        val hasWorshipContext = WORSHIP_CONTEXT_KEYWORDS.any { it in haystack || it in query }
        val hasTopicWorship = "topic" in haystack && listOf("worship", "gospel", "christian", "praise", "hymn").any { it in haystack || it in query }
        return hasWorshipContext || hasTopicWorship
    }
}
