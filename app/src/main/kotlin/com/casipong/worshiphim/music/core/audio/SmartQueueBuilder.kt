package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipSearchFilter
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlin.math.abs

/**
 * Builds an era-, language-, and vibe-matched "Up Next" queue around a seed track.
 */
object SmartQueueBuilder {

    private const val MAX_QUEUE_SIZE = 25
    private const val MAX_CONSECUTIVE_SAME_ARTIST = 1

    private val CLASSIC_MARKERS = listOf(
        "musikatha", "malayang pilipino", "papuri", "himig heswita", "faithmusic",
        "don moen", "maranatha", "hymn", "classic", "oldies", "integrity"
    )
    private val MODERN_MARKERS = listOf(
        "testify worship", "mj flores", "victory worship", "ccf", "elevation",
        "maverick city", "upperroom", "planetshakers", "bethel", "live session", "worship ph"
    )
    private val TAGALOG_MARKERS = setOf(
        "ang", "ka", "mo", "sa", "ko", "ng", "na", "ikaw", "ako", "siya",
        "panginoon", "diyos", "hesus", "papuri", "salamat", "pagsamba",
        "dakila", "luwalhati", "walang", "hanggang", "biyaya", "tagalog", "opm"
    )
    private val BISAYA_MARKERS = setOf(
        "gugma", "ginhawa", "kinabuhi", "ikaw", "kanimo", "ginoo", "kalipay",
        "pagdayeg", "bisaya", "cebuano"
    )
    private val SOAKING_MARKERS = listOf("soaking", "instrumental", "piano", "ambient", "prayer", "meditation", "quiet")
    private val ACOUSTIC_MARKERS = listOf("acoustic", "unplugged", "stripped", "campfire")
    private val PRAISE_MARKERS = listOf("praise", "galak", "joy", "celebration", "victory", "upbeat", "dance", "shout")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private enum class WorshipLang { TAGALOG, BISAYA, ENGLISH }
    private enum class WorshipVibe { SOAKING, ACOUSTIC, HYMN, PRAISE, WORSHIP }

    data class TasteProfile(
        val favoriteIds: Set<String> = emptySet(),
        val topArtists: Set<String> = emptySet(),
        val topGenres: Set<HomeGenre> = emptySet()
    )

    @Volatile
    private var activeTasteProfile = TasteProfile()

    fun updateTasteProfile(
        favoriteIds: Set<String>,
        topArtists: List<String>,
        topGenres: List<HomeGenre>
    ) {
        activeTasteProfile = TasteProfile(
            favoriteIds = favoriteIds,
            topArtists = topArtists.map(::normalizeArtist).filter { it.isNotBlank() }.toSet(),
            topGenres = topGenres.toSet()
        )
    }

    fun buildUpNextQueue(
        seedTrack: WorshipTrack,
        poolTracks: List<WorshipTrack>,
        relatedTracks: List<WorshipTrack> = emptyList(),
        recentlyPlayedIds: Set<String> = emptySet(),
        tasteProfile: TasteProfile = activeTasteProfile
    ): List<WorshipTrack> {
        val seedYear = resolveTrackYear(seedTrack)
        val seedArtist = normalizeArtist(seedTrack.artist)
        val seedTitle = cleanBaseTitleKey(seedTrack.title)
        val seedLang = detectLanguage(seedTrack)
        val seedVibe = detectVibe(seedTrack)
        val seedAnalysis = AudioBpmAnalyzer.getCachedAnalysis(seedTrack.id)
        val seedIsLive = isLiveRecording(seedTrack)
        val relatedIds = relatedTracks.asSequence().filter { passesFilter(it) }.map { it.id }.toSet()

        val seenBaseTitles = hashSetOf<String>().apply { if (seedTitle.isNotBlank()) add(seedTitle) }
        val scoredCandidates = (relatedTracks + poolTracks)
            .asSequence()
            .filter { it.id != seedTrack.id && passesFilter(it) }
            .distinctBy { it.id }
            .filter { candidate ->
                val baseTitle = cleanBaseTitleKey(candidate.title)
                baseTitle.isBlank() || seenBaseTitles.add(baseTitle)
            }
            .map { candidate ->
                val score = scoreCandidate(
                    candidate = candidate,
                    seedYear = seedYear,
                    seedArtist = seedArtist,
                    seedTitle = seedTitle,
                    seedGenre = seedTrack.genre,
                    seedLang = seedLang,
                    seedVibe = seedVibe,
                    seedAnalysis = seedAnalysis,
                    seedIsLive = seedIsLive,
                    isRelated = candidate.id in relatedIds,
                    wasRecentlyPlayed = candidate.id in recentlyPlayedIds,
                    taste = tasteProfile
                )
                candidate to score
            }
            .sortedByDescending { it.second }
            .take(MAX_QUEUE_SIZE * 2)
            .toList()

        return SmartQueueChainer.chain(
            seedTrack = seedTrack,
            scored = scoredCandidates,
            maxSize = MAX_QUEUE_SIZE,
            normalizeArtist = ::normalizeArtist,
            vibeScore = { prev, cand ->
                val p = detectVibe(prev)
                val c = detectVibe(cand)
                when {
                    c == p -> 12
                    (p == WorshipVibe.SOAKING && c == WorshipVibe.PRAISE) ||
                        (p == WorshipVibe.PRAISE && c == WorshipVibe.SOAKING) -> -25
                    else -> 0
                }
            }
        ).take(MAX_QUEUE_SIZE)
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
        seedGenre: HomeGenre,
        seedLang: WorshipLang,
        seedVibe: WorshipVibe,
        seedAnalysis: AudioAnalysisResult?,
        seedIsLive: Boolean,
        isRelated: Boolean,
        wasRecentlyPlayed: Boolean,
        taste: TasteProfile
    ): Int {
        var score = if (wasRecentlyPlayed) -80 else 0
        if (seedTitle.isNotBlank() && cleanBaseTitleKey(candidate.title) == seedTitle) score -= 50
        val yearDiff = abs(resolveTrackYear(candidate) - seedYear)
        score += when {
            yearDiff == 0 -> 40; yearDiff <= 2 -> 30; yearDiff <= 4 -> 15; yearDiff >= 7 -> -25; else -> 0
        }
        if (isSameArtist(seedArtist, normalizeArtist(candidate.artist))) score += 55
        if (candidate.genre == seedGenre) score += 20
        if (detectLanguage(candidate) == seedLang) score += 30
        val candVibe = detectVibe(candidate)
        score += when {
            candVibe == seedVibe -> 30
            (seedVibe == WorshipVibe.SOAKING && candVibe == WorshipVibe.PRAISE) ||
                (seedVibe == WorshipVibe.PRAISE && candVibe == WorshipVibe.SOAKING) -> -35
            else -> 0
        }
        if (isRelated) score += 30
        if (seedIsLive && isLiveRecording(candidate)) score += 12
        if (candidate.id in taste.favoriteIds) score += 24
        if (normalizeArtist(candidate.artist) in taste.topArtists) score += 18
        if (candidate.genre in taste.topGenres) score += 12
        val durMin = candidate.durationMs / 60_000L
        if (durMin in 2L..9L) score += 10 else if (durMin > 18L) score -= 25
        score += AudioKeyDetector.harmonicAndTempoBonus(seedAnalysis, AudioBpmAnalyzer.getCachedAnalysis(candidate.id))
        return score
    }

    private fun isLiveRecording(track: WorshipTrack): Boolean {
        val hay = "${track.title} ${track.renditionTag.orEmpty()}".lowercase()
        return "live" in hay || "session" in hay || "worship night" in hay
    }

    private fun isSameArtist(seedArtist: String, candidateArtist: String): Boolean {
        if (seedArtist.isBlank() || candidateArtist.isBlank()) return false
        if (seedArtist == candidateArtist) return true
        return (seedArtist.length >= 4 && candidateArtist.contains(seedArtist)) ||
            (candidateArtist.length >= 4 && seedArtist.contains(candidateArtist))
    }

    private fun passesFilter(track: WorshipTrack): Boolean {
        if (!track.hasCoverPhoto) return false
        val durationSec = if (track.durationMs > 0L) track.durationMs / 1_000L else 240L
        return WorshipSearchFilter.isAllowedInAutoDiscovery(
            title = track.title,
            artist = track.artist,
            durationSeconds = durationSec,
            queryContext = "worship"
        )
    }

    private fun detectLanguage(track: WorshipTrack): WorshipLang {
        val haystack = "${track.title} ${track.artist} ${track.subtitle}".lowercase()
        val tokens = haystack.replace(NON_ALNUM_REGEX, " ").split(MULTI_SPACE_REGEX)
        return when {
            tokens.any { it in BISAYA_MARKERS } -> WorshipLang.BISAYA
            "worship ph" in haystack || tokens.any { it in TAGALOG_MARKERS } -> WorshipLang.TAGALOG
            else -> WorshipLang.ENGLISH
        }
    }

    private fun detectVibe(track: WorshipTrack): WorshipVibe {
        val hay = "${track.title} ${track.renditionTag.orEmpty()}".lowercase()
        return when {
            track.genre == HomeGenre.SOAKING || SOAKING_MARKERS.any { it in hay } -> WorshipVibe.SOAKING
            track.genre == HomeGenre.ACOUSTIC || ACOUSTIC_MARKERS.any { it in hay } -> WorshipVibe.ACOUSTIC
            track.genre == HomeGenre.HYMNS || "hymn" in hay -> WorshipVibe.HYMN
            track.genre == HomeGenre.GOSPEL_CHOIR || PRAISE_MARKERS.any { it in hay } -> WorshipVibe.PRAISE
            else -> WorshipVibe.WORSHIP
        }
    }

    internal fun cleanBaseTitleKey(title: String): String =
        normalizeTitle(WorshipStreamDataSource.cleanWorshipTitle(title))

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
}
