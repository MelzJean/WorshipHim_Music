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
     * Starts 100% Tagalog Christian music on first launch, then gradually
     * blends in the user's most-played artists and genres over time.
     */
    fun personalizedQueries(): List<Pair<String, HomeGenre>> {
        val signals = totalSignals()
        val userQueries = buildUserQueries()
        return when {
            signals < WARMUP_THRESHOLD || userQueries.isEmpty() -> TAGALOG_DEFAULT_QUERIES
            signals < ADAPTED_THRESHOLD -> (TAGALOG_DEFAULT_QUERIES.take(3) + userQueries.take(2)).distinctBy { it.first }
            else -> (TAGALOG_DEFAULT_QUERIES.take(1) + userQueries.take(4)).distinctBy { it.first }
        }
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

    private fun buildUserQueries(): List<Pair<String, HomeGenre>> {
        val fromArtists = topArtists(3).map { artist -> "$artist worship songs" to HomeGenre.CONTEMPORARY }
        val fromGenres = topGenres(2).map { genre -> genreQuery(genre) to genre }
        return (fromArtists + fromGenres).distinctBy { it.first }
    }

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
        private const val GENRE_PREFIX = "genre_"
        private const val ARTIST_PREFIX = "artist_"
        private const val ARTIST_LABEL_PREFIX = "artist_label_"
        private const val WARMUP_THRESHOLD = 3
        private const val ADAPTED_THRESHOLD = 8

        private val TAGALOG_KEYWORDS = listOf(
            "tagalog", "opm", "papuri", "victory worship", "filipino",
            "tapat", "ikaw", "diyos", "panginoon", "hesus", "walang hanggan",
            "malayang pilipino", "his life", "ccf", "music ministry",
            "salamat", "dakila", "banal", "puri", "awit", "buhay", "pag-ibig",
            "pagsamba", "luwalhati", "kailanman", "tangi", "ako", "sa'yo", "sa iyo",
            "aking", "puso", "espiritu", "katapatan", "biyaya", "musikatha",
            "rommel guevara", "faithmusic", "papuri singers"
        )

        val TAGALOG_DEFAULT_QUERIES: List<Pair<String, HomeGenre>> = listOf(
            "Tagalog Christian worship songs" to HomeGenre.CONTEMPORARY,
            "Victory Worship Tagalog official audio" to HomeGenre.CONTEMPORARY,
            "OPM Christian praise and worship" to HomeGenre.ANTHEMS,
            "Tagalog Gospel songs papuri" to HomeGenre.GOSPEL_CHOIR,
            "Tagalog hymns acoustic worship" to HomeGenre.HYMNS
        )

        fun isTagalogChristian(track: WorshipTrack): Boolean {
            val haystack = "${track.title} ${track.artist} ${track.subtitle}".lowercase()
            return TAGALOG_KEYWORDS.any { it in haystack }
        }
    }
}
