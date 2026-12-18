package com.casipong.worshiphim.music.core.data

import android.content.Context
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

class WorshipPreferenceStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun recordInteraction(track: WorshipTrack, weight: Int = 1) {
        if (weight <= 0) return
        val editor = prefs.edit()
        val genreKey = "$GENRE_PREFIX${track.genre.name}"
        editor.putInt(genreKey, prefs.getInt(genreKey, 0) + weight)

        val cleanArtist = track.artist.trim()
        if (cleanArtist.isNotBlank() && !track.isLiveRadio && !cleanArtist.equals("Worship Artist", true)) {
            val artistKey = "$ARTIST_PREFIX${cleanArtist.lowercase()}"
            val count = prefs.getInt(artistKey, 0) + weight
            editor.putInt(artistKey, count)
            editor.putString("$ARTIST_LABEL_PREFIX${cleanArtist.lowercase()}", cleanArtist)
        }

        val total = prefs.getInt(KEY_TOTAL_SIGNALS, 0) + weight
        editor.putInt(KEY_TOTAL_SIGNALS, total)
        editor.apply()
    }

    @Synchronized
    fun recordPlayDuration(track: WorshipTrack, listenedMs: Long) {
        if (listenedMs < 10_000L) return
        val weight = (listenedMs / 30_000L).toInt().coerceIn(1, 5)
        recordInteraction(track, weight)
    }

    @Synchronized
    fun recordSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val current = recentSearchQueries(MAX_SEARCH_HISTORY).toMutableList()
        current.removeAll { it.equals(clean, ignoreCase = true) }
        current.add(0, clean)
        prefs.edit().putString(KEY_SEARCH_HISTORY, current.take(MAX_SEARCH_HISTORY).joinToString("\n")).apply()
    }

    fun recentSearchQueries(limit: Int = 8): List<String> =
        prefs.getString(KEY_SEARCH_HISTORY, "")
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(limit)
            .toList()

    @Synchronized
    fun removeSearchQuery(query: String) {
        val current = recentSearchQueries(MAX_SEARCH_HISTORY).toMutableList()
        current.removeAll { it.equals(query.trim(), ignoreCase = true) }
        prefs.edit().putString(KEY_SEARCH_HISTORY, current.joinToString("\n")).apply()
    }

    @Synchronized
    fun clearSearchHistory() {
        prefs.edit().remove(KEY_SEARCH_HISTORY).apply()
    }

    fun totalSignals(): Int = prefs.getInt(KEY_TOTAL_SIGNALS, 0)

    fun topGenres(limit: Int = 2): List<HomeGenre> =
        HomeGenre.entries
            .filter { it != HomeGenre.FOR_YOU }
            .map { genre -> genre to prefs.getInt("$GENRE_PREFIX${genre.name}", 0) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }

    fun topArtists(limit: Int = 3): List<String> =
        prefs.all.entries
            .filter { (key, value) -> key.startsWith(ARTIST_PREFIX) && value is Int && value > 0 }
            .sortedByDescending { it.value as Int }
            .take(limit)
            .mapNotNull { (key, _) ->
                val rawKey = key.removePrefix(ARTIST_PREFIX)
                prefs.getString("$ARTIST_LABEL_PREFIX$rawKey", rawKey)
            }

    /**
     * Keeps For You strictly Tagalog Christian worship, rotating daily
     * and only blending in Tagalog artists the user has interacted with.
     */
    fun personalizedQueries(): List<Pair<String, HomeGenre>> {
        val daySeed = dailySeed()
        val rotatedDefaults = TAGALOG_DEFAULT_QUERIES.shuffled(kotlin.random.Random(daySeed))
        val tagalogUserQueries = buildTagalogUserQueries()
        return if (tagalogUserQueries.isEmpty()) {
            rotatedDefaults
        } else {
            (rotatedDefaults.take(4) + tagalogUserQueries.take(2)).distinctBy { it.first.lowercase() }
        }
    }

    private fun dailySeed(): Long {
        val cal = java.util.Calendar.getInstance()
        return (cal.get(java.util.Calendar.YEAR) * 1000L) + cal.get(java.util.Calendar.DAY_OF_YEAR)
    }

    fun scoreTrack(track: WorshipTrack): Int {
        val signals = totalSignals()
        val isTagalog = isTagalogChristian(track)
        val genreHits = prefs.getInt("$GENRE_PREFIX${track.genre.name}", 0)
        val artistKey = "$ARTIST_PREFIX${track.artist.trim().lowercase()}"
        val artistHits = prefs.getInt(artistKey, 0)

        val tagalogBoost = when {
            !isTagalog -> 0
            signals < WARMUP_THRESHOLD -> 100
            signals < ADAPTED_THRESHOLD -> 40
            else -> 12
        }
        return tagalogBoost + (genreHits * 4) + (artistHits * 10)
    }

    private fun buildTagalogUserQueries(): List<Pair<String, HomeGenre>> =
        topArtists(6)
            .filter { isTagalogText(it) }
            .take(2)
            .map { artist -> "$artist Tagalog worship" to HomeGenre.CONTEMPORARY }

    private fun genreQuery(genre: HomeGenre): String = when (genre) {
        HomeGenre.CONTEMPORARY -> "Contemporary Christian worship songs"
        HomeGenre.GOSPEL_CHOIR -> "Gospel choir worship songs"
        HomeGenre.ANTHEMS -> "Praise and worship anthems"
        HomeGenre.HYMNS -> "Classic hymns worship"
        HomeGenre.ACOUSTIC -> "Christian acoustic worship"
        HomeGenre.SOAKING -> "Soaking worship instrumental"
        HomeGenre.FOR_YOU -> "Tagalog Christian worship songs"
    }

    companion object {
        private const val PREFS_NAME = "worshiphim_preferences"
        private const val KEY_TOTAL_SIGNALS = "total_signals"
        private const val KEY_SEARCH_HISTORY = "recent_search_queries"
        private const val MAX_SEARCH_HISTORY = 12
        private const val GENRE_PREFIX = "genre_"
        private const val ARTIST_PREFIX = "artist_"
        private const val ARTIST_LABEL_PREFIX = "artist_label_"
        private const val WARMUP_THRESHOLD = 3
        private const val ADAPTED_THRESHOLD = 8

        private val TAGALOG_KEYWORDS = listOf(
            "tagalog", "opm", "papuri", "victory worship", "filipino",
            "tapat", "ikaw", "diyos", "panginoon", "hesus", "walang hanggan",
            "malayang pilipino", "his life", "ccf", "music ministry",
            "salamat", "dakila", "banal", "awit", "buhay", "pag-ibig",
            "pagsamba", "pagpupuri", "pupurihin", "luwalhati", "kailanman",
            "tangi", "sa'yo", "sa iyo", "aking", "puso", "espiritu",
            "katapatan", "biyaya", "musikatha", "rommel guevara",
            "faithmusic", "papuri singers", "overflow tv", "kay buti",
            "kaluwalhatian", "manunubos", "kaligtasan", "pag-asa",
            "hesukristo", "walang imposible", "bagong awit", "hari ng mga hari"
        )

        val TAGALOG_DEFAULT_QUERIES: List<Pair<String, HomeGenre>> = listOf(
            "Tagalog Christian worship songs" to HomeGenre.CONTEMPORARY,
            "Victory Worship Tagalog" to HomeGenre.CONTEMPORARY,
            "OPM Christian praise and worship" to HomeGenre.ANTHEMS,
            "Musikatha worship songs" to HomeGenre.CONTEMPORARY,
            "Malayang Pilipino worship" to HomeGenre.CONTEMPORARY,
            "Tagalog Gospel songs papuri" to HomeGenre.GOSPEL_CHOIR,
            "Tagalog hymns acoustic worship" to HomeGenre.HYMNS
        )

        fun isTagalogText(text: String): Boolean {
            val lower = text.lowercase()
            return TAGALOG_KEYWORDS.any { it in lower }
        }

        fun isTagalogChristian(track: WorshipTrack): Boolean =
            isTagalogText("${track.title} ${track.artist} ${track.subtitle}")
    }
}
