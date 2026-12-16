package com.casipong.worshiphim.music.core.network

object WorshipSearchFilter {

    private const val MIN_DURATION_SEC = 60L
    private const val MAX_DURATION_SEC = 12 * 60L

    private val HARD_REJECT_KEYWORDS = listOf(
        "karaoke", "videoke", "minus one", "instrumental karaoke",
        "sermon", "preaching", "podcast", "full movie", "hugot", "sawi"
    )

    private val MINISTRY_MARKERS = listOf(
        "worship", "ministry", "ministries", "church", "gospel", "christian", "praise",
        "chapel", "cathedral", "fellowship", "papuri", "musikatha", "victory",
        "faithmusic", "malayang pilipino", "hope filipino", "mj flores", "overflow",
        "his life", "shema", "testify", "weworship", "hillsong", "elevation",
        "bethel", "planetshakers", "maverick", "ccf", "jcsgo", "jesus is lord"
    )

    private val KNOWN_WORSHIP_MINISTRIES = listOf(
        "mj flores", "musikatha", "victory worship", "faithmusic manila", "faithmusic",
        "malayang pilipino", "hope filipino", "papuri", "his life", "overflow",
        "shema", "testify", "weworship", "hillsong", "elevation worship", "elevation",
        "bethel music", "bethel", "planetshakers", "maverick city", "ccf", "jcsgo",
        "jesus is lord", "don moen", "sinach", "israel houghton", "himig heswita"
    )

    private val EXPLICIT_TITLE_WORSHIP_TERMS = listOf(
        "worship", "praise", "gospel", "hymn", "jesus", "christ", "lord", "holy spirit",
        "diyos", "panginoon", "hesus", "espiritu santo", "papuri", "pagsamba",
        "banal", "kaligtasan", "gugma sa dios", "ginoo"
    )

    private val AUTO_DISCOVERY_BLOCKED_KEYWORDS = listOf(
        "hugot", "sawi", "crush", "jowa", "ligaw", "breakup", "heartbreak",
        "nang iwan", "di na babalik", "kahit ayaw mo na",
        "party", "club", "edm", "hip hop", "hiphop", "rap", "pinoy rock",
        "banda", "karaoke", "videoke", "minus one", "instrumental minus",
        "romance", "love song", "tiktok", "prank", "vlog", "podcast",
        "sermon", "preaching", "full album", "nonstop", "compilation",
        "1 hour", "2 hours", "3 hours",
        "children", "kids", "childrens", "children's", "sunday school",
        "toddler", "nursery", "little praise", "action song", "junior", "childrens choir"
    )

    private val BLOCKED_ARTISTS = listOf(
        "noel cabangon", "this band", "december avenue", "silent sanctuary", "callalily",
        "aegis", "angeline quinto", "moira", "ben&ben", "ben & ben", "shean",
        "francis m", "6cyclemind", "sb19", "bini", "zack tabudlo", "arthur nery",
        "juan karlos", "flow g", "skusta clee", "kyle echarri", "maki", "air supply"
    )

    private val WORSHIP_CONTEXT_KEYWORDS = listOf(
        "worship", "praise", "gospel", "christian", "hymn", "jesus", "lord", "christ",
        "god", "spirit", "holy", "panginoon", "diyos", "hesus", "papuri", "luwalhati",
        "salamat", "nagkulang", "tapat", "banal", "kailanman", "walang hanggan",
        "victory", "hillsong", "elevation", "bethel", "maverick", "musikatha",
        "malayang", "faithmusic", "jmcim", "overflow", "his life", "hope filipino",
        "messiah", "maranatha", "planetshakers", "upperroom", "ccf", "don moen",
        "sinach", "israel houghton", "papuri singer", "himig heswita", "sambahin",
        "dakila", "awit ng pagsamba", "mj flores", "shema", "testify", "weworship"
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
        val q = raw.trim().replace(Regex("\\s+"), " ")
        val lower = " ${q.lowercase()} "
        val replacements = listOf("dika " to "di ka ", "dimo " to "di mo ", "sayo" to "sa yo", "sakanya" to "sa kanya")
        var out = lower
        replacements.forEach { (from, to) -> out = out.replace(from, to) }
        val normalized = out.trim()
        return if (normalized == q.lowercase()) q else normalized
    }

    fun isAllowedInUserSearch(
        title: String,
        artist: String,
        durationSeconds: Long,
        searchQuery: String = ""
    ): Boolean {
        if (durationSeconds !in MIN_DURATION_SEC..MAX_DURATION_SEC) return false
        val titleLower = title.lowercase()
        val artistLower = artist.lowercase()
        val haystack = "$titleLower $artistLower"

        // Step 1: Hard reject non-song / secular formats
        if (HARD_REJECT_KEYWORDS.any { it in haystack }) return false

        // Step 2: Christian / Ministry channel & keyword verification
        if (MINISTRY_MARKERS.any { it in artistLower }) return true
        if (EXPLICIT_TITLE_WORSHIP_TERMS.any { it in titleLower }) return true

        val queryLower = searchQuery.lowercase()
        val matchedSearchedMinistry = KNOWN_WORSHIP_MINISTRIES.firstOrNull { it in queryLower }
        if (matchedSearchedMinistry != null && matchedSearchedMinistry in artistLower) return true

        // Step 3: Default reject unverified secular results
        return false
    }

    fun isAllowedInAutoDiscovery(
        title: String,
        artist: String,
        durationSeconds: Long,
        queryContext: String = ""
    ): Boolean {
        if (durationSeconds !in MIN_DURATION_SEC..MAX_DURATION_SEC) return false
        val haystack = "$title $artist".lowercase()
        val query = queryContext.lowercase()
        if (AUTO_DISCOVERY_BLOCKED_KEYWORDS.any { it in haystack }) return false
        if (BLOCKED_ARTISTS.any { it in haystack }) return false
        val hasWorshipContext = WORSHIP_CONTEXT_KEYWORDS.any { it in haystack || it in query }
        val hasTopicWorship = "topic" in haystack && listOf("worship", "gospel", "christian", "praise", "hymn").any { it in haystack || it in query }
        return hasWorshipContext || hasTopicWorship
    }
}
