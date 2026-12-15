package com.casipong.worshiphim.music.core.network

object WorshipSearchFilter {

    private const val MIN_DURATION_SEC = 60L
    private const val MAX_DURATION_SEC = 12 * 60L

    private val BLOCKED_KEYWORDS = listOf(
        "karaoke", "videoke", "hd karaoke", "minus one", "tiktok", "hugot",
        "love song", "opm love", "aegis", "angeline quinto", "moira", "ben&ben",
        "shean", "teacher dudes", "prank", "vlog",
        "sermon", "preaching", "full album", "nonstop", "1 hour", "2 hours",
        "children", "kids", "sunday school", "little praise", "nursery",
        "toddler", "bible songs for kids", "action song", "junior", "childrens choir"
    )

    private val WORSHIP_CONTEXT_KEYWORDS = listOf(
        "worship", "christian", "gospel", "papuri", "hymn", "jesus", "lord",
        "christ", "god", "panginoon", "diyos", "hesus", "praise"
    )

    private val KNOWN_MINISTRY_NAMES = listOf(
        "victory worship", "musikatha", "malayang pilipino", "hillsong",
        "elevation worship", "bethel music", "maverick city", "planetshakers",
        "phil wickham", "chris tomlin", "jesus image", "upperroom",
        "don moen", "sinach", "papuri", "faithmusic", "ccf", "israel houghton",
        "brooklyn tabernacle", "his life"
    )

    fun appendWorshipContext(userQuery: String): String {
        val trimmed = userQuery.trim()
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase()
        val hasContext = KNOWN_MINISTRY_NAMES.any { it in lower } ||
            WORSHIP_CONTEXT_KEYWORDS.any { it in lower }
        val wordCount = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        return if (hasContext || wordCount > 2) trimmed else "$trimmed worship"
    }

    fun isChristianWorshipTrack(
        title: String,
        artist: String,
        durationSec: Long,
        queryContext: String = ""
    ): Boolean {
        if (durationSec !in MIN_DURATION_SEC..MAX_DURATION_SEC) return false
        val haystack = "$title $artist".lowercase()
        if (BLOCKED_KEYWORDS.any { it in haystack }) return false
        return true
    }
}
