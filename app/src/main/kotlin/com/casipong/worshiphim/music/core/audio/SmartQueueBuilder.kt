package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipSearchFilter
import kotlin.math.abs

/**
 * Builds an era-matched, style-consistent "Up Next" queue around a seed track.
 */
object SmartQueueBuilder {

    private const val MAX_QUEUE_SIZE = 25
    private const val MAX_CONSECUTIVE_SAME_ARTIST = 2

    private val CLASSIC_MARKERS = listOf(
        "musikatha", "malayang pilipino", "papuri", "himig heswita", "faithmusic",
        "don moen", "maranatha", "hymn", "classic", "oldies", "integrity"
    )
    private val MODERN_MARKERS = listOf(
        "testify worship", "mj flores", "victory worship", "ccf", "elevation",
        "maverick city", "upperroom", "planetshakers", "bethel", "live session", "worship ph"
    )
    private val FILIPINO_WORD_MARKERS = setOf(
        "ang", "ka", "mo", "sa", "ko", "ng", "na", "ikaw", "ako", "siya",
        "gugma", "panginoon", "diyos", "hesus", "papuri", "salamat", "pagsamba",
        "dakila", "luwalhati", "walang", "hanggang", "ginhawa", "kinabuhi",
        "tagalog", "bisaya", "cebuano", "filipino", "opm"
    )
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun buildUpNextQueue(
        seedTrack: WorshipTrack,
        poolTracks: List<WorshipTrack>,
        relatedTracks: List<WorshipTrack> = emptyList()
    ): List<WorshipTrack> {
        val seedYear = resolveTrackYear(seedTrack)
        val seedArtist = normalizeArtist(seedTrack.artist)
        val seedTitle = normalizeTitle(seedTrack.title)
        val seedIsFilipino = isFilipinoWorship(seedTrack)
        val relatedIds = relatedTracks.asSequence()
            .filter { passesFilter(it) }
            .map { it.id }
            .toSet()

        val seenVariants = hashSetOf("$seedTitle|${normalizeArtist(seedTrack.artist)}|${seedTrack.renditionTag.orEmpty().lowercase()}")
        val candidates = (relatedTracks + poolTracks)
            .asSequence()
            .filter { it.id != seedTrack.id }
            .filter { passesFilter(it) }
            .distinctBy { it.id }
            .filter {
                val key = "${normalizeTitle(it.title)}|${normalizeArtist(it.artist)}|${it.renditionTag.orEmpty().lowercase()}"
                seenVariants.add(key)
            }
            .map { candidate ->
                val score = scoreCandidate(
                    candidate = candidate,
                    seedYear = seedYear,
                    seedArtist = seedArtist,
                    seedTitle = seedTitle,
                    seedIsFilipino = seedIsFilipino,
                    isRelated = candidate.id in relatedIds
                )
                candidate to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .toList()

        return interleaveArtists(candidates, MAX_CONSECUTIVE_SAME_ARTIST, seedTitle).take(MAX_QUEUE_SIZE)
    }

    fun resolveTrackYear(track: WorshipTrack): Int =
        track.releaseYear ?: inferEraYear(track.title, track.artist)

    fun inferEraYear(title: String, artist: String): Int {
        val haystack = "$title $artist".lowercase()
        return when {
            CLASSIC_MARKERS.any { it in haystack } -> 2011
            MODERN_MARKERS.any { it in haystack } -> 2025
            else -> 2024
        }
    }

    private fun scoreCandidate(
        candidate: WorshipTrack,
        seedYear: Int,
        seedArtist: String,
        seedTitle: String,
        seedIsFilipino: Boolean,
        isRelated: Boolean
    ): Int {
        var score = 0
        if (seedTitle.isNotBlank() && normalizeTitle(candidate.title) == seedTitle) {
            score -= 40
        }
        val candidateYear = resolveTrackYear(candidate)
        val yearDiff = abs(candidateYear - seedYear)
        score += when {
            yearDiff == 0 -> 50
            yearDiff <= 2 -> 40
            yearDiff <= 4 -> 25
            yearDiff >= 7 -> -30
            else -> 0
        }

        val candidateArtist = normalizeArtist(candidate.artist)
        if (seedArtist.isNotBlank() && candidateArtist == seedArtist) {
            score += 35
        }
        if (isFilipinoWorship(candidate) == seedIsFilipino) {
            score += 25
        }
        if (isRelated) {
            score += 20
        }
        return score
    }

    private fun passesFilter(track: WorshipTrack): Boolean {
        val durationSec = if (track.durationMs > 0L) track.durationMs / 1_000L else 240L
        return WorshipSearchFilter.isAllowedInAutoDiscovery(
            title = track.title,
            artist = track.artist,
            durationSeconds = durationSec,
            queryContext = "worship"
        )
    }

    private fun isFilipinoWorship(track: WorshipTrack): Boolean {
        val haystack = "${track.title} ${track.artist} ${track.subtitle}".lowercase()
        if ("worship ph" in haystack) return true
        val tokens = haystack.replace(NON_ALNUM_REGEX, " ").split(MULTI_SPACE_REGEX)
        return tokens.any { it in FILIPINO_WORD_MARKERS }
    }

    private fun normalizeArtist(artist: String): String =
        artist.lowercase()
            .replace(" - topic", "")
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    private fun normalizeTitle(title: String): String =
        title.lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    private fun interleaveArtists(
        sorted: List<WorshipTrack>,
        maxConsecutive: Int,
        seedTitle: String
    ): List<WorshipTrack> {
        if (sorted.size <= maxConsecutive) return sorted
        val remaining = sorted.toMutableList()
        val result = ArrayList<WorshipTrack>(sorted.size)
        var lastArtist = ""
        var lastTitle = seedTitle
        var streak = 0

        while (remaining.isNotEmpty()) {
            val pickIndex = remaining.indexOfFirst { track ->
                val artistKey = normalizeArtist(track.artist)
                val titleKey = normalizeTitle(track.title)
                (artistKey.isBlank() || artistKey != lastArtist || streak < maxConsecutive) &&
                    (titleKey.isBlank() || titleKey != lastTitle)
            }.let { if (it >= 0) it else remaining.indexOfFirst { track ->
                val artistKey = normalizeArtist(track.artist)
                artistKey.isBlank() || artistKey != lastArtist || streak < maxConsecutive
            }.coerceAtLeast(0) }

            val picked = remaining.removeAt(pickIndex)
            val artistKey = normalizeArtist(picked.artist)
            lastTitle = normalizeTitle(picked.title)
            if (artistKey.isNotBlank() && artistKey == lastArtist) {
                streak++
            } else {
                lastArtist = artistKey
                streak = 1
            }
            result += picked
        }
        return result
    }
}
