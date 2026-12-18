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
        "bethel", "planetshakers", "maverick", "ccf", "jcsgo", "jesus is lord",
        "yeti salma", "brandon lake", "phil wickham", "chris tomlin", "kari jobe",
        "cody carnes", "cece winans", "brooke ligertwood", "lauren daigle", "upperroom",
        "jesus culture", "passion", "housefires", "red rocks", "citipointe",
        "tasha cobbs", "naomi raine", "chandler moore", "dante bowe", "matt redman",
        "pat barrett", "mercyme", "casting crowns", "jeremy camp", "for king",
        "tobymac", "zach williams", "anne wilson", "josiah queen", "forrest frank",
        "cory asbury", "rommel guevara", "paul armesin", "reverb worship", "don moen",
        "sinach", "israel houghton", "himig heswita",
        "the belonging co", "belonging co", "gateway worship", "vertical worship",
        "life.church", "mosaic msc", "we the kingdom", "rend collective", "crowder",
        "shane & shane", "shane and shane", "getty", "sovereign grace",
        "steffany gretzinger", "josh baldwin", "kim walker", "benjamin william hastings",
        "tauren wells", "matthew west", "kirk franklin", "travis greene",
        "william mcdowell", "jonathan mcreynolds", "todd dulaney", "yolanda adams",
        "marvin sapp", "fred hammond"
    )

    private val KNOWN_WORSHIP_MINISTRIES = listOf(
        "mj flores", "musikatha", "victory worship", "faithmusic manila", "faithmusic",
        "malayang pilipino", "hope filipino", "papuri", "his life", "overflow",
        "shema", "testify", "weworship", "hillsong", "elevation worship", "elevation",
        "bethel music", "bethel", "planetshakers", "maverick city", "ccf", "jcsgo",
        "jesus is lord", "don moen", "sinach", "israel houghton", "himig heswita",
        "yeti salma", "brandon lake", "phil wickham", "chris tomlin", "kari jobe",
        "cody carnes", "cece winans", "brooke ligertwood", "lauren daigle", "upperroom",
        "jesus culture", "passion", "housefires", "red rocks worship", "citipointe",
        "tasha cobbs", "naomi raine", "chandler moore", "dante bowe", "matt redman",
        "pat barrett", "mercyme", "casting crowns", "jeremy camp", "josiah queen",
        "forrest frank", "cory asbury", "rommel guevara", "paul armesin", "reverb worship",
        "the belonging co", "gateway worship", "vertical worship", "life.church worship",
        "mosaic msc", "we the kingdom", "rend collective", "crowder", "shane & shane",
        "keith & kristyn getty", "sovereign grace", "steffany gretzinger", "josh baldwin",
        "kim walker-smith", "benjamin william hastings", "tauren wells", "matthew west",
        "kirk franklin", "travis greene", "william mcdowell", "jonathan mcreynolds",
        "todd dulaney", "yolanda adams", "marvin sapp", "fred hammond"
    )

    private val EXPLICIT_TITLE_WORSHIP_TERMS = listOf(
        "worship", "praise", "gospel", "hymn", "jesus", "christ", "lord", "holy spirit",
        "holy", "hallelujah", "alleluia", "hosanna", "savior", "saviour", "redeemer",
        "almighty", "salvation", "calvary", "amen", "psalm", "glory", "grace", "mercy",
        "diyos", "panginoon", "hesus", "espiritu santo", "papuri", "pagsamba",
        "banal", "kaligtasan", "gugma sa dios", "ginoo", "biyaya", "grasya",
        "luwalhati", "walang hanggan", "sambahin", "tapat"
    )

    private val CHRISTMAS_KEYWORDS = listOf(
        "christmas", "xmas", "pasko", "noel", "advent", "yuletide", "carol", "carols",
        "jingle", "silent night", "o holy night", "oh holy night", "joy to the world",
        "hark the herald", "hark! the herald", "o come all ye faithful", "o come, all ye faithful",
        "away in a manger", "the first noel", "angels we have", "little drummer boy",
        "deck the halls", "we three kings", "what child is this", "mary did you know",
        "mary, did you know", "o little town of bethlehem", "bethlehem", "nativity",
        "god rest ye merry", "midnight clear", "feliz navidad", "let it snow",
        "santa", "frosty", "rudolph", "winter wonderland", "mistletoe", "sleigh",
        "simbang gabi", "noche buena", "sa may bahay", "kumukutikutitap",
        "kampana ng simbahan", "himig ng pasko", "payapang daigdig", "tuloy na tuloy"
    )

    fun isChristmasTrack(title: String, artist: String): Boolean {
        val haystack = "$title $artist".lowercase()
        return CHRISTMAS_KEYWORDS.any { it in haystack }
    }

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

        // Step 1: Hard reject non-song / secular formats, blocked artists & seasonal Christmas tracks unless explicitly searched
        if (HARD_REJECT_KEYWORDS.any { it in haystack }) return false
        if (BLOCKED_ARTISTS.any { it in haystack }) return false
        val queryLower = searchQuery.lowercase()
        if (CHRISTMAS_KEYWORDS.any { it in haystack } && CHRISTMAS_KEYWORDS.none { it in queryLower }) {
            return false
        }

        // Step 2: Christian / Ministry channel & keyword verification
        if (MINISTRY_MARKERS.any { it in artistLower }) return true
        if (EXPLICIT_TITLE_WORSHIP_TERMS.any { it in titleLower }) return true

        val matchedSearchedMinistry = KNOWN_WORSHIP_MINISTRIES.firstOrNull { it in queryLower }
        if (matchedSearchedMinistry != null && matchedSearchedMinistry in artistLower) return true

        // Step 3: Default reject unverified secular results
        return false
    }

    fun isAllowedInAutoDiscovery(
        title: String,
        artist: String,
        durationSeconds: Long,
        @Suppress("UNUSED_PARAMETER") queryContext: String = ""
    ): Boolean {
        if (durationSeconds !in MIN_DURATION_SEC..MAX_DURATION_SEC) return false
        return matchesAutoDiscoveryRules(title, artist)
    }

    /** Re-validates cached tracks without requiring a non-zero duration. */
    fun isAllowedCachedTrack(title: String, artist: String, isLocal: Boolean): Boolean =
        isLocal || matchesAutoDiscoveryRules(title, artist)

    private fun matchesAutoDiscoveryRules(title: String, artist: String): Boolean {
        val haystack = "$title $artist".lowercase()
        if (AUTO_DISCOVERY_BLOCKED_KEYWORDS.any { it in haystack }) return false
        if (CHRISTMAS_KEYWORDS.any { it in haystack }) return false
        if (BLOCKED_ARTISTS.any { it in haystack }) return false
        if (WORSHIP_CONTEXT_KEYWORDS.any { it in haystack }) return true
        return "- topic" in artist.lowercase() && EXPLICIT_TITLE_WORSHIP_TERMS.any { it in haystack }
    }
}
