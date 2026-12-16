package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.schabi.newpipe.extractor.stream.StreamInfo

internal data class LyricCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

internal data class TimeBoundary(
    val startMs: Long,
    val endMs: Long,
    val hintText: String = ""
)

internal object WorshipLyricBoundaryParser {

    private const val MIN_GAP_MS = 8_000L
    private const val MIN_SEGMENT_MS = 45_000L
    private const val SUBTITLE_FETCH_TIMEOUT_MS = 3_000L

    private val VTT_TIMESTAMP_REGEX = Regex(
        """(?:(\d{1,2}):)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(?:(\d{1,2}):)?(\d{2}):(\d{2})[.,](\d{3})"""
    )
    private val TTML_CUE_REGEX = Regex(
        """<p[^>]*begin="([^"]+)"[^>]*end="([^"]+)"[^>]*>(.*?)</p>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val NON_LYRIC_BRACKET_REGEX = Regex("""\[[^\]]*]""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    suspend fun segmentBySubtitles(
        info: StreamInfo,
        baseTrack: WorshipTrack,
        streamDataSource: WorshipStreamDataSource?
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val totalMs = resolveTotalDurationMs(info, baseTrack)
        if (totalMs <= 8L * 60_000L) return@withContext emptyList()
        val subtitleUrl = info.subtitles.firstOrNull()?.content?.trim().orEmpty()
        if (subtitleUrl.isBlank()) return@withContext emptyList()

        val rawBody = withTimeoutOrNull(SUBTITLE_FETCH_TIMEOUT_MS) {
            runCatching { WorshipHttpClient.instance.get(subtitleUrl).bodyAsText() }.getOrNull()
        } ?: return@withContext emptyList()

        val cues = parseCues(rawBody)
        if (cues.size < 4) return@withContext emptyList()

        val boundaries = detectBoundaries(cues, totalMs)
        if (boundaries.size < 2) return@withContext emptyList()

        boundaries.mapIndexed { index, boundary ->
            val resolvedTitle = resolveSegmentTitle(
                cues = cues,
                boundary = boundary,
                index = index,
                baseTrack = baseTrack,
                streamDataSource = streamDataSource
            )
            WorshipCompilationSplitter.buildClippedTrack(
                baseTrack = baseTrack,
                rawTitle = resolvedTitle,
                startMs = boundary.startMs,
                endMs = boundary.endMs
            )
        }
    }

    internal fun detectBoundaries(cues: List<LyricCue>, totalMs: Long): List<TimeBoundary> {
        if (cues.isEmpty() || totalMs <= MIN_SEGMENT_MS * 2) return emptyList()
        val splitPoints = mutableListOf(0L)
        for (i in 1 until cues.size) {
            val gap = cues[i].startMs - cues[i - 1].endMs
            if (gap >= MIN_GAP_MS && cues[i].startMs - splitPoints.last() >= MIN_SEGMENT_MS) {
                splitPoints += cues[i].startMs
            }
        }
        val validPoints = splitPoints.filter { totalMs - it >= MIN_SEGMENT_MS }
        if (validPoints.size < 2) return emptyList()
        return validPoints.mapIndexed { idx, start ->
            val end = validPoints.getOrNull(idx + 1) ?: totalMs
            TimeBoundary(startMs = start, endMs = end)
        }.filter { it.endMs - it.startMs >= MIN_SEGMENT_MS }
    }

    internal fun parseCues(raw: String): List<LyricCue> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()
        return if (trimmed.contains("<tt", ignoreCase = true) || trimmed.contains("<p ", ignoreCase = true)) {
            parseTtmlCues(trimmed)
        } else {
            parseVttCues(trimmed)
        }
    }

    private fun parseVttCues(raw: String): List<LyricCue> {
        val lines = raw.lines()
        val result = mutableListOf<LyricCue>()
        var i = 0
        while (i < lines.size) {
            val match = VTT_TIMESTAMP_REGEX.find(lines[i])
            if (match != null) {
                val startMs = parseHmsMs(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
                val endMs = parseHmsMs(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8])
                val textBuilder = StringBuilder()
                i++
                while (i < lines.size && lines[i].isNotBlank()) {
                    textBuilder.append(lines[i]).append(' ')
                    i++
                }
                val clean = cleanCueText(textBuilder.toString())
                if (clean.isNotBlank() && endMs > startMs) {
                    result += LyricCue(startMs, endMs, clean)
                }
            }
            i++
        }
        return result
    }

    private fun parseTtmlCues(raw: String): List<LyricCue> =
        TTML_CUE_REGEX.findAll(raw).mapNotNull { m ->
            val startMs = parseFlexibleTimeMs(m.groupValues[1]) ?: return@mapNotNull null
            val endMs = parseFlexibleTimeMs(m.groupValues[2]) ?: return@mapNotNull null
            val clean = cleanCueText(m.groupValues[3])
            if (clean.isBlank() || endMs <= startMs) null else LyricCue(startMs, endMs, clean)
        }.toList()

    private suspend fun resolveSegmentTitle(
        cues: List<LyricCue>,
        boundary: TimeBoundary,
        index: Int,
        baseTrack: WorshipTrack,
        streamDataSource: WorshipStreamDataSource?
    ): String {
        val fallback = "Part ${index + 1} • ${baseTrack.title}"
        if (streamDataSource == null) return fallback
        val phrase = extractChorusPhrase(cues, boundary.startMs, boundary.endMs) ?: return fallback
        val topMatch = runCatching {
            withTimeoutOrNull(2_500L) {
                streamDataSource.searchWorshipTracks(query = "$phrase worship", genre = baseTrack.genre, limit = 3)
                    .firstOrNull { !WorshipCompilationSplitter.isLikelyCompilationTitle(it.title) }
            }
        }.getOrNull()
        return topMatch?.title?.takeIf { it.isNotBlank() } ?: fallback
    }

    private fun extractChorusPhrase(cues: List<LyricCue>, startMs: Long, endMs: Long): String? {
        val segmentLines = cues.asSequence()
            .filter { it.startMs in startMs until endMs }
            .map { it.text.trim() }
            .filter { it.length in 10..64 }
            .toList()
        if (segmentLines.isEmpty()) return null
        val repeated = segmentLines.groupingBy { it.lowercase() }.eachCount()
            .maxByOrNull { it.value }
            ?.takeIf { it.value >= 2 }
            ?.key
        if (repeated != null) {
            return segmentLines.firstOrNull { it.equals(repeated, ignoreCase = true) }
        }
        val middle = segmentLines[segmentLines.size / 2]
        return middle.split(' ').take(6).joinToString(" ").takeIf { it.length >= 8 }
    }

    private fun cleanCueText(raw: String): String =
        HtmlEntityDecoder.decode(raw)
            .replace(HTML_TAG_REGEX, " ")
            .replace(NON_LYRIC_BRACKET_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    private fun parseHmsMs(h: String, m: String, s: String, ms: String): Long {
        val hours = h.toLongOrNull() ?: 0L
        val mins = m.toLongOrNull() ?: 0L
        val secs = s.toLongOrNull() ?: 0L
        val millis = ms.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return ((hours * 3600L + mins * 60L + secs) * 1000L) + millis
    }

    private fun parseFlexibleTimeMs(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.endsWith("s")) {
            return trimmed.dropLast(1).toDoubleOrNull()?.let { (it * 1000.0).toLong() }
        }
        val parts = trimmed.split(':')
        if (parts.size !in 2..3) return null
        val secParts = parts.last().split('.', ',')
        val secs = secParts[0].toLongOrNull() ?: return null
        val millis = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
        val mins = parts[parts.size - 2].toLongOrNull() ?: return null
        val hours = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
        return ((hours * 3600L + mins * 60L + secs) * 1000L) + millis
    }

    private fun resolveTotalDurationMs(info: StreamInfo, baseTrack: WorshipTrack): Long =
        (info.duration * 1000L).takeIf { it > 0L } ?: baseTrack.durationMs
}
