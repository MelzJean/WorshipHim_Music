package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfo

object WorshipCompilationSplitter {

    private const val MIN_SEGMENT_MS = 45_000L
    private const val COMMENT_TIMEOUT_MS = 2_500L
    private const val LONG_TRACK_THRESHOLD_MS = 9L * 60_000L

    private val COMPILATION_TITLE_MARKERS = listOf(
        "medley", "compilation", "album", "nonstop", "non-stop", "setlist", "set list", "worship set"
    )
    private val NON_SONG_MARKERS = listOf("intro", "outro", "preaching", "exhortation", "prayer", "talk", "interlude")
    private val TIMESTAMP_REGEX = Regex("""(?<!\d)(?:(\d{1,2}):)?(\d{1,2}):(\d{2})(?!\d)""")
    private val LEADING_INDEX_REGEX = Regex("""^\s*(?:\d{1,2}\s*[.):\-–—]\s*|[-–—•|]+\s*)""")
    private val TRAILING_PARENS_REGEX = Regex("""\s*[\(\[]\s*[\)\]]\s*$""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val SLASH_PIPE_SPLIT_REGEX = Regex("""\s*(?:/|\|)\s*""")
    private val IGNORED_TITLE_PARTS = listOf(
        "official", "lyric", "audio", "video", "worship", "full album", "compilation", "medley", "nonstop", "live"
    )
    private val RENDITION_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("""\b(male\s+key)\b""", RegexOption.IGNORE_CASE) to "Male Key",
        Regex("""\b(female\s+key)\b""", RegexOption.IGNORE_CASE) to "Female Key",
        Regex("""\b(acoustic(\s+version)?)\b""", RegexOption.IGNORE_CASE) to "Acoustic",
        Regex("""\b(studio(\s+version)?)\b""", RegexOption.IGNORE_CASE) to "Studio",
        Regex("""\b(instrumental)\b""", RegexOption.IGNORE_CASE) to "Instrumental",
        Regex("""\b(choir(\s+version)?)\b""", RegexOption.IGNORE_CASE) to "Choir",
        Regex("""\b(cover)\b""", RegexOption.IGNORE_CASE) to "Cover",
        Regex("""\b(live(\s+(at|in|version|session|recording))?)\b""", RegexOption.IGNORE_CASE) to "Live"
    )

    fun isLikelyCompilation(track: WorshipTrack): Boolean {
        if (track.isClippedSegment || track.isLiveRadio) return false
        return track.durationMs > LONG_TRACK_THRESHOLD_MS ||
            isLikelyCompilationTitle(track.title) ||
            extractSlashPipeParts(track.title, track.artist).size in 2..6
    }

    internal fun isLikelyCompilationTitle(title: String): Boolean {
        val lower = title.lowercase()
        return COMPILATION_TITLE_MARKERS.any { it in lower }
    }

    fun extractSubTracks(info: StreamInfo, baseTrack: WorshipTrack): List<WorshipTrack> {
        if (baseTrack.isClippedSegment) return emptyList()
        val totalMs = (info.duration * 1000L).takeIf { it > 0L } ?: baseTrack.durationMs
        if (totalMs <= MIN_SEGMENT_MS * 2) return emptyList()

        val segments = info.streamSegments.orEmpty()
        if (segments.size >= 2) {
            val fromChapters = segments.mapIndexedNotNull { idx, seg ->
                val startMs = (seg.startTimeSeconds * 1000L).coerceAtLeast(0L)
                val endMs = segments.getOrNull(idx + 1)?.startTimeSeconds?.times(1000L) ?: totalMs
                val rawTitle = seg.title?.trim().orEmpty()
                if (rawTitle.isBlank() || endMs - startMs < MIN_SEGMENT_MS || isNonSongMarker(rawTitle)) null
                else buildClippedTrack(baseTrack, rawTitle, startMs, endMs)
            }
            if (fromChapters.size >= 2) return fromChapters
        }

        val desc = info.description?.content.orEmpty()
        val fromDesc = parseTimestampText(desc, totalMs, baseTrack)
        return if (fromDesc.size >= 2) fromDesc else emptyList()
    }

    suspend fun extractSubTracksWithFallbacks(
        info: StreamInfo,
        baseTrack: WorshipTrack,
        streamDataSource: WorshipStreamDataSource? = null
    ): List<WorshipTrack> {
        val primary = extractSubTracks(info, baseTrack)
        if (primary.size >= 2) return primary

        val totalMs = (info.duration * 1000L).takeIf { it > 0L } ?: baseTrack.durationMs
        if (totalMs <= MIN_SEGMENT_MS * 2) return emptyList()

        val fromComments = extractFromTopComments(baseTrack, totalMs)
        if (fromComments.size >= 2) return fromComments

        val fromSubtitles = WorshipLyricBoundaryParser.segmentBySubtitles(info, baseTrack, streamDataSource)
        if (fromSubtitles.size >= 2) return fromSubtitles

        return parseSlashOrPipeTitleSegments(info, baseTrack, totalMs)
    }

    private suspend fun extractFromTopComments(baseTrack: WorshipTrack, totalMs: Long): List<WorshipTrack> =
        withContext(Dispatchers.IO) {
            val pageUrl = baseTrack.streamUrl.trim()
            if (!WorshipStreamDataSource.isYouTubePageUrl(pageUrl)) return@withContext emptyList()
            val commentsInfo = withTimeoutOrNull(COMMENT_TIMEOUT_MS) {
                runCatching {
                    NewPipeDownloader.ensureInitialized()
                    CommentsInfo.getInfo(ServiceList.YouTube, pageUrl)
                }.getOrNull()
            } ?: return@withContext emptyList()

            val topComments = commentsInfo.relatedItems
                .filterIsInstance<CommentsInfoItem>()
                .take(3)
            for (comment in topComments) {
                val text = comment.commentText?.content.orEmpty()
                val parsed = parseTimestampText(text, totalMs, baseTrack)
                if (parsed.size >= 2) return@withContext parsed
            }
            emptyList()
        }

    internal fun parseTimestampText(rawText: String, totalMs: Long, baseTrack: WorshipTrack): List<WorshipTrack> {
        if (rawText.isBlank()) return emptyList()
        val entries = rawText.lines().mapNotNull { line ->
            val match = TIMESTAMP_REGEX.find(line) ?: return@mapNotNull null
            val startMs = parseTimestampMs(match)
            val strippedTitle = line.removeRange(match.range).trim()
            if (strippedTitle.isBlank()) return@mapNotNull null
            startMs to strippedTitle
        }.distinctBy { it.first }.sortedBy { it.first }

        if (entries.size < 2) return emptyList()

        val tracks = entries.mapIndexedNotNull { idx, (startMs, rawTitle) ->
            val endMs = entries.getOrNull(idx + 1)?.first ?: totalMs
            if (endMs - startMs < MIN_SEGMENT_MS || isNonSongMarker(rawTitle)) null
            else buildClippedTrack(baseTrack, rawTitle, startMs, endMs)
        }
        return if (tracks.size >= 2) tracks else emptyList()
    }

    private fun parseSlashOrPipeTitleSegments(
        info: StreamInfo,
        baseTrack: WorshipTrack,
        totalMs: Long
    ): List<WorshipTrack> {
        val rawName = info.name?.takeIf { it.isNotBlank() } ?: baseTrack.title
        val parts = extractSlashPipeParts(rawName, baseTrack.artist)
        if (parts.size !in 2..6) return emptyList()
        val segmentMs = totalMs / parts.size
        if (segmentMs < MIN_SEGMENT_MS) return emptyList()
        return parts.mapIndexed { idx, partTitle ->
            val startMs = idx * segmentMs
            val endMs = if (idx == parts.lastIndex) totalMs else (idx + 1) * segmentMs
            buildClippedTrack(baseTrack, partTitle, startMs, endMs)
        }
    }

    private fun extractSlashPipeParts(title: String, artist: String): List<String> {
        if (!title.contains('/') && !title.contains('|')) return emptyList()
        val artistLower = artist.lowercase().trim()
        return title.split(SLASH_PIPE_SPLIT_REGEX)
            .map { cleanSegmentTitle(it, artist) }
            .filter { part ->
                val lower = part.lowercase()
                part.length >= 3 &&
                    (artistLower.isBlank() || lower != artistLower) &&
                    IGNORED_TITLE_PARTS.none { marker -> lower == marker }
            }
            .distinctBy { it.lowercase() }
    }

    internal fun buildClippedTrack(
        baseTrack: WorshipTrack,
        rawTitle: String,
        startMs: Long,
        endMs: Long
    ): WorshipTrack {
        val rendition = extractRenditionTag(rawTitle) ?: baseTrack.renditionTag
        val cleaned = cleanSegmentTitle(rawTitle, baseTrack.artist)
        return baseTrack.copy(
            id = "${baseTrack.id}#$startMs",
            title = cleaned.ifBlank { baseTrack.title },
            durationMs = (endMs - startMs).coerceAtLeast(1_000L),
            clipStartMs = startMs,
            clipEndMs = endMs,
            renditionTag = rendition
        )
    }

    internal fun cleanSegmentTitle(raw: String, artist: String): String {
        var out = raw.replace(TIMESTAMP_REGEX, " ")
            .replace(LEADING_INDEX_REGEX, "")
            .replace(TRAILING_PARENS_REGEX, "")
            .trim(' ', '-', '–', '—', '•', '|', ':')
        val artistTrimmed = artist.trim()
        if (artistTrimmed.length >= 3) {
            out = out.replace(Regex("""\s*[-–—|•]\s*${Regex.escape(artistTrimmed)}\s*$""", RegexOption.IGNORE_CASE), "")
        }
        out = cleanWorshipTitle(out).replace(MULTI_SPACE_REGEX, " ").trim()
        return out.ifBlank { raw.trim() }
    }

    internal fun extractRenditionTag(rawTitle: String): String? {
        for ((pattern, label) in RENDITION_PATTERNS) {
            if (pattern.containsMatchIn(rawTitle)) return label
        }
        return null
    }

    private fun isNonSongMarker(title: String): Boolean {
        val lower = title.lowercase().trim()
        return NON_SONG_MARKERS.any { marker ->
            lower == marker || lower.startsWith("$marker ") || lower.startsWith("$marker:")
        }
    }

    private fun parseTimestampMs(match: MatchResult): Long {
        val hasHours = match.groupValues[1].isNotBlank()
        val hours = if (hasHours) match.groupValues[1].toLongOrNull() ?: 0L else 0L
        val mins = match.groupValues[2].toLongOrNull() ?: 0L
        val secs = match.groupValues[3].toLongOrNull() ?: 0L
        return (hours * 3600L + mins * 60L + secs) * 1000L
    }
}
