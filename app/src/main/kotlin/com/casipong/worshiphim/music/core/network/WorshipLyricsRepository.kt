package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.database.CachedLyricsDao
import com.casipong.worshiphim.music.core.database.CachedLyricsEntity
import com.casipong.worshiphim.music.core.domain.LrcParser
import com.casipong.worshiphim.music.core.domain.LyricLine
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.SubtitlesStream
import java.util.Locale

data class WorshipLyricsResult(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLines: List<String> = emptyList(),
    val isSynced: Boolean = false,
    val rawLyrics: String = "",
    val sourceLabel: String = ""
) {
    val hasLyrics: Boolean get() = syncedLines.isNotEmpty() || plainLines.isNotEmpty()

    companion object {
        val Empty = WorshipLyricsResult()
    }
}

class WorshipLyricsRepository(
    private val lrcLibDataSource: LrcLibDataSource,
    private val streamDataSource: WorshipStreamDataSource,
    private val cachedLyricsDao: CachedLyricsDao,
    private val httpClient: HttpClient,
    private val savedTrackDao: SavedTrackDao? = null
) {
    suspend fun fetchLyrics(track: WorshipTrack): WorshipLyricsResult = withContext(Dispatchers.IO) {
        val videoKey = videoIdKey(track)
        val normalizedKey = buildTrackKey(track)

        // 1. Local Room Cache (cached_lyrics + offline saved_tracks)
        val cached = cachedLyricsDao.getLyrics(videoKey) ?: cachedLyricsDao.getLyrics(normalizedKey)
        if (cached != null && cached.rawLyrics.isNotBlank()) {
            val parsed = parseStoredLyrics(cached.rawLyrics, cached.isSynced, cached.sourceLabel)
            if (parsed.hasLyrics) return@withContext parsed
        }
        val saved = savedTrackDao?.getById(track.id)
        if (saved != null) {
            val offlineRaw = saved.lyricsLrc.ifBlank { saved.lyricsPlain }
            if (offlineRaw.isNotBlank()) {
                val parsed = parseStoredLyrics(offlineRaw, saved.lyricsLrc.isNotBlank(), "Offline")
                if (parsed.hasLyrics) return@withContext parsed
            }
        }

        val cleanTitle = cleanTitleForLyrics(track.title)
        val cleanArtist = cleanArtistForLyrics(track.artist)

        // 2. LRCLIB Exact Match
        lrcLibDataSource.fetchExact(cleanArtist, cleanTitle)?.let { exact ->
            return@withContext cacheAndReturn(track.id, normalizedKey, exact, "LRCLIB")
        }

        // 3. LRCLIB Multi-Query Search (title + artist, then title alone)
        val combinedCandidates = if (cleanArtist.isNotBlank()) {
            lrcLibDataSource.searchCandidates("$cleanTitle $cleanArtist")
        } else emptyList()
        pickBestCandidate(combinedCandidates, cleanTitle)?.let { match ->
            return@withContext cacheAndReturn(track.id, normalizedKey, match, "LRCLIB")
        }
        val titleOnlyCandidates = lrcLibDataSource.searchCandidates(cleanTitle)
        pickBestCandidate(titleOnlyCandidates, cleanTitle)?.let { match ->
            return@withContext cacheAndReturn(track.id, normalizedKey, match, "LRCLIB")
        }

        // 4. YouTube Creator Closed Captions (non-auto-generated .vtt / .ttml)
        val ytLines = fetchYouTubeCreatorCaptions(track)
        if (ytLines.isNotEmpty()) {
            val rawLrc = encodeAsLrc(ytLines)
            cachedLyricsDao.upsertLyrics(CachedLyricsEntity(normalizedKey, rawLrc, true, "YouTube Captions"))
            syncSavedTrackLyrics(track.id, rawLrc, "")
            return@withContext WorshipLyricsResult(syncedLines = ytLines, isSynced = true, rawLyrics = rawLrc, sourceLabel = "YouTube Captions")
        }

        // 5. Empty Result
        WorshipLyricsResult.Empty
    }

    suspend fun saveManualLyrics(track: WorshipTrack, rawText: String): WorshipLyricsResult = withContext(Dispatchers.IO) {
        val trimmed = rawText.trim()
        val videoKey = videoIdKey(track)
        if (trimmed.isBlank()) {
            cachedLyricsDao.deleteLyrics(videoKey)
            return@withContext WorshipLyricsResult.Empty
        }
        val synced = LrcParser.parse(trimmed)
        val isSynced = synced.isNotEmpty()
        val entity = CachedLyricsEntity(videoKey, trimmed, isSynced, "Custom")
        cachedLyricsDao.upsertLyrics(entity)
        syncSavedTrackLyrics(track.id, if (isSynced) trimmed else "", if (isSynced) "" else trimmed)
        parseStoredLyrics(trimmed, isSynced, "Custom")
    }

    private suspend fun cacheAndReturn(trackId: String, trackKey: String, dto: LrcLibTrackDto, source: String): WorshipLyricsResult {
        val syncedRaw = dto.syncedLyrics?.takeIf { it.isNotBlank() }
        val plainRaw = dto.plainLyrics?.takeIf { it.isNotBlank() }
        val isSynced = syncedRaw != null && LrcParser.parse(syncedRaw).isNotEmpty()
        val raw = syncedRaw?.takeIf { isSynced } ?: plainRaw.orEmpty()
        val result = parseStoredLyrics(raw, isSynced, source)
        if (result.hasLyrics) {
            cachedLyricsDao.upsertLyrics(CachedLyricsEntity(trackKey, raw, isSynced, source))
            syncSavedTrackLyrics(trackId, if (isSynced) raw else "", plainRaw.orEmpty())
        }
        return result
    }

    private suspend fun syncSavedTrackLyrics(trackId: String, lrc: String, plain: String) {
        val dao = savedTrackDao ?: return
        if (dao.getById(trackId) != null) dao.updateLyrics(trackId, lrc, plain)
    }

    private fun parseStoredLyrics(raw: String, isSynced: Boolean, source: String): WorshipLyricsResult {
        val synced = if (isSynced) LrcParser.parse(raw) else emptyList()
        if (synced.isNotEmpty()) {
            return WorshipLyricsResult(syncedLines = synced, isSynced = true, rawLyrics = raw, sourceLabel = source)
        }
        val plain = LrcParser.plainLines(raw)
        return if (plain.isNotEmpty()) {
            WorshipLyricsResult(plainLines = plain, isSynced = false, rawLyrics = raw, sourceLabel = source)
        } else WorshipLyricsResult.Empty
    }

    private fun pickBestCandidate(candidates: List<LrcLibTrackDto>, targetTitle: String): LrcLibTrackDto? {
        val normTarget = normalizeText(targetTitle)
        if (normTarget.isBlank()) return null
        val scored = candidates.mapNotNull { dto ->
            val normCandidate = normalizeText(cleanTitleForLyrics(dto.trackName.orEmpty()))
            val sim = titleSimilarity(normTarget, normCandidate)
            if (sim >= MIN_TITLE_SIMILARITY) Triple(dto, !dto.syncedLyrics.isNullOrBlank(), sim) else null
        }
        return scored.sortedWith(
            compareByDescending<Triple<LrcLibTrackDto, Boolean, Double>> { it.second }
                .thenByDescending { it.third }
        ).firstOrNull()?.first
    }

    private suspend fun fetchYouTubeCreatorCaptions(track: WorshipTrack): List<LyricLine> {
        val pageUrl = track.streamUrl.trim()
        if (track.isLocal || track.isLiveRadio || !WorshipStreamDataSource.isYouTubePageUrl(pageUrl)) return emptyList()
        val info = streamDataSource.getCachedStreamInfo(pageUrl) ?: runCatching {
            NewPipeDownloader.ensureInitialized()
            StreamInfo.getInfo(ServiceList.YouTube, pageUrl)
        }.getOrNull() ?: return emptyList()

        val manualSubtitles = info.subtitles.orEmpty().filter { !it.isAutoGenerated }
        val subtitle = selectPreferredSubtitle(manualSubtitles) ?: return emptyList()
        val subtitleUrl = subtitle.content.trim().takeIf { it.isNotBlank() } ?: return emptyList()
        val rawBody = withTimeoutOrNull(CAPTION_TIMEOUT_MS) {
            runCatching { httpClient.get(subtitleUrl).bodyAsText() }.getOrNull()
        } ?: return emptyList()

        val cues = WorshipLyricBoundaryParser.parseCues(rawBody)
        val clipStart = track.clipStartMs ?: 0L
        val clipEnd = track.clipEndMs ?: Long.MAX_VALUE
        return cues.asSequence()
            .filter { it.startMs in clipStart..clipEnd }
            .map { LyricLine((it.startMs - clipStart).coerceAtLeast(0L), it.text) }
            .distinctBy { "${it.timestampMs}|${it.text}" }
            .toList()
    }

    private fun selectPreferredSubtitle(streams: List<SubtitlesStream>): SubtitlesStream? =
        streams.firstOrNull { it.languageTag.startsWith("tl", ignoreCase = true) || it.languageTag.startsWith("fil", ignoreCase = true) }
            ?: streams.firstOrNull { it.languageTag.startsWith("en", ignoreCase = true) }
            ?: streams.firstOrNull()

    private fun videoIdKey(track: WorshipTrack): String =
        StreamUrlCache.extractVideoId(track.streamUrl) ?: track.id

    private fun buildTrackKey(track: WorshipTrack): String =
        "${normalizeText(cleanTitleForLyrics(track.title))}|${normalizeText(cleanArtistForLyrics(track.artist))}"

    private fun cleanTitleForLyrics(raw: String): String =
        cleanWorshipTitle(raw)
            .substringBefore("|")
            .replace(FEAT_REGEX, "")
            .trim()
            .ifBlank { raw.trim() }

    private fun cleanArtistForLyrics(raw: String): String =
        raw.replace(" - Topic", "", ignoreCase = true)
            .replace(FEAT_REGEX, "")
            .substringBefore("|")
            .trim()

    private fun normalizeText(value: String): String =
        value.lowercase().replace(NON_ALNUM_REGEX, " ").replace(MULTI_SPACE_REGEX, " ").trim()

    private fun titleSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val dist = levenshteinDistance(a, b)
        return 1.0 - dist.toDouble() / maxOf(a.length, b.length)
    }

    private fun levenshteinDistance(a: String, b: String): Int {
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
        return prev[b.length]
    }

    private fun encodeAsLrc(lines: List<LyricLine>): String =
        lines.joinToString("\n") { line ->
            val secTotal = line.timestampMs / 1000L
            String.format(Locale.US, "[%02d:%02d.%02d]%s", secTotal / 60L, secTotal % 60L, (line.timestampMs % 1000L) / 10L, line.text)
        }

    private companion object {
        const val CAPTION_TIMEOUT_MS = 4_000L
        const val MIN_TITLE_SIMILARITY = 0.85
        val FEAT_REGEX = Regex("""\s*[\(\[]?\b(feat\.?|ft\.?|featuring)\b[^\)\]]*[\)\]]?""", RegexOption.IGNORE_CASE)
        val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
        val MULTI_SPACE_REGEX = Regex("\\s+")
    }
}
