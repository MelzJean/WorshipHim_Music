package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.LrcParser
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlin.math.abs

internal data class VerifiedLrcMatch(
    val dto: LrcLibTrackDto,
    val allowSynced: Boolean,
    val score: Double
)

internal object WorshipLyricsMatcher {

    data class QuerySpec(
        val primaryTitle: String,
        val primaryArtist: String,
        val candidateTitles: List<String>,
        val candidateArtists: List<String>
    )

    fun buildQuerySpec(track: WorshipTrack): QuerySpec {
        val rawTitle = cleanWorshipTitle(track.title)
            .substringBefore("|")
            .replace(FEAT_REGEX, "")
            .trim()
            .ifBlank { track.title.trim() }
        val rawArtist = cleanArtist(track.artist)

        val titles = linkedSetOf<String>()
        val artists = linkedSetOf<String>()
        if (rawTitle.isNotBlank()) titles.add(rawTitle)
        if (rawArtist.isNotBlank()) artists.add(rawArtist)

        // Handle YouTube "Artist - Title" or "Title - Artist" naming
        if (" - " in rawTitle) {
            val left = rawTitle.substringBefore(" - ").trim()
            val right = rawTitle.substringAfter(" - ").trim()
            if (left.isNotBlank() && right.isNotBlank()) {
                if (rawArtist.isNotBlank() && artistsMatch(rawArtist, left)) {
                    titles.clear()
                    titles.add(right)
                } else if (rawArtist.isNotBlank() && artistsMatch(rawArtist, right)) {
                    titles.clear()
                    titles.add(left)
                } else {
                    titles.add(right)
                    artists.add(left)
                }
            }
        }

        return QuerySpec(
            primaryTitle = titles.firstOrNull().orEmpty(),
            primaryArtist = artists.firstOrNull().orEmpty(),
            candidateTitles = titles.filter { it.isNotBlank() },
            candidateArtists = artists.filter { it.isNotBlank() }
        )
    }

    fun selectVerifiedMatch(
        candidates: List<LrcLibTrackDto>,
        spec: QuerySpec,
        trackDurationMs: Long
    ): VerifiedLrcMatch? {
        if (spec.candidateTitles.isEmpty() || spec.candidateArtists.isEmpty()) return null
        // Require at least one distinctive artist token so generic channel names never match random songs
        val hasDistinctiveTarget = spec.candidateArtists.any { distinctiveArtistTokens(it).isNotEmpty() }
        if (!hasDistinctiveTarget) return null

        return candidates.asSequence()
            .mapNotNull { dto -> evaluateCandidate(dto, spec, trackDurationMs) }
            .sortedWith(
                compareByDescending<VerifiedLrcMatch> { it.allowSynced }
                    .thenByDescending { it.score }
            )
            .firstOrNull()
    }

    fun evaluateCandidate(
        dto: LrcLibTrackDto,
        spec: QuerySpec,
        trackDurationMs: Long
    ): VerifiedLrcMatch? {
        if (dto.instrumental == true || !dto.hasLyrics) return null
        val dtoTitle = cleanWorshipTitle(dto.trackName.orEmpty())
            .substringBefore("|")
            .replace(FEAT_REGEX, "")
            .trim()
        val dtoArtist = cleanArtist(dto.artistName.orEmpty())
        if (dtoTitle.isBlank() || dtoArtist.isBlank()) return null

        val bestTitleSim = spec.candidateTitles.maxOfOrNull { targetTitle ->
            val normTarget = normalizeText(targetTitle)
            val normDto = normalizeText(dtoTitle)
            if (normTarget.isBlank() || normDto.isBlank()) 0.0
            else if (normTarget.length <= 8 || normDto.length <= 8) {
                if (normTarget == normDto) 1.0 else 0.0
            } else {
                similarity(normTarget, normDto)
            }
        } ?: 0.0
        if (bestTitleSim < MIN_TITLE_SIMILARITY) return null

        val artistMatched = spec.candidateArtists.any { targetArtist ->
            artistsMatch(targetArtist, dtoArtist)
        }
        if (!artistMatched) return null

        var allowSynced = !dto.syncedLyrics.isNullOrBlank()
        val dtoDurationSec = dto.duration
        if (trackDurationMs > 0L && dtoDurationSec != null && dtoDurationSec > 0.0) {
            val diffSec = abs(trackDurationMs / 1000.0 - dtoDurationSec)
            if (diffSec > MAX_PLAIN_DURATION_DIFF_SEC) return null
            if (diffSec > MAX_SYNCED_DURATION_DIFF_SEC) {
                allowSynced = false
            }
        }

        val chosenRaw = if (allowSynced) dto.syncedLyrics.orEmpty() else dto.plainLyrics.orEmpty()
        if (!isValidLyricBody(chosenRaw)) {
            val fallbackPlain = dto.plainLyrics.orEmpty()
            if (allowSynced && isValidLyricBody(fallbackPlain)) {
                allowSynced = false
            } else {
                return null
            }
        }

        return VerifiedLrcMatch(dto = dto, allowSynced = allowSynced, score = bestTitleSim)
    }

    fun isValidLyricBody(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return false
        if (EXPLICIT_REGEX.containsMatchIn(trimmed)) return false
        val lines = LrcParser.plainLines(trimmed)
            .map { it.trim() }
            .filter { it.isNotBlank() && !NOISE_LINE_REGEX.matches(it) }
        return lines.size >= MIN_VALID_LINES
    }

    fun cleanArtist(raw: String): String =
        raw.replace(" - Topic", "", ignoreCase = true)
            .replace(FEAT_REGEX, "")
            .substringBefore("|")
            .trim()

    fun normalizeText(value: String): String =
        value.lowercase().replace(NON_ALNUM_REGEX, " ").replace(MULTI_SPACE_REGEX, " ").trim()

    private fun artistsMatch(targetArtist: String, candidateArtist: String): Boolean {
        val normA = normalizeText(targetArtist)
        val normB = normalizeText(candidateArtist)
        if (normA.isBlank() || normB.isBlank()) return false
        if (normA == normB) return true

        val tokensA = distinctiveArtistTokens(normA)
        val tokensB = distinctiveArtistTokens(normB)
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false

        val cleanJoinA = tokensA.joinToString(" ")
        val cleanJoinB = tokensB.joinToString(" ")
        if (cleanJoinA == cleanJoinB) return true
        if (similarity(cleanJoinA, cleanJoinB) >= MIN_ARTIST_SIMILARITY) return true

        val overlap = tokensA.intersect(tokensB)
        val smallerSize = minOf(tokensA.size, tokensB.size)
        return overlap.isNotEmpty() && overlap.size.toDouble() / smallerSize >= 0.75
    }

    private fun distinctiveArtistTokens(artist: String): Set<String> =
        normalizeText(artist)
            .split(' ')
            .filter { it.length >= 2 && it !in GENERIC_ARTIST_STOP_WORDS }
            .toSet()

    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            curr.copyInto(prev)
        }
        return 1.0 - prev[b.length].toDouble() / maxOf(a.length, b.length)
    }

    private const val MIN_TITLE_SIMILARITY = 0.88
    private const val MIN_ARTIST_SIMILARITY = 0.82
    private const val MAX_SYNCED_DURATION_DIFF_SEC = 18.0
    private const val MAX_PLAIN_DURATION_DIFF_SEC = 40.0
    private const val MIN_VALID_LINES = 4

    private val FEAT_REGEX = Regex("""\s*[\(\[]?\b(feat\.?|ft\.?|featuring)\b[^\)\]]*[\)\]]?""", RegexOption.IGNORE_CASE)
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val NOISE_LINE_REGEX = Regex("""^[\[\(]?(music|instrumental|applause|intro|outro)[\]\)]?$""", RegexOption.IGNORE_CASE)
    private val EXPLICIT_REGEX = Regex("""\b(fuck|fucking|motherfucker|shit|bitch|nigga|asshole|pussy)\b""", RegexOption.IGNORE_CASE)

    private val GENERIC_ARTIST_STOP_WORDS = setOf(
        "worship", "praise", "music", "ministry", "ministries", "official",
        "channel", "topic", "live", "band", "church", "christian", "gospel",
        "records", "vevo", "tv", "audio", "lyrics", "lyric", "video", "songs",
        "song", "tagalog", "opm", "nonstop", "the", "and", "collective", "movement"
    )
}
