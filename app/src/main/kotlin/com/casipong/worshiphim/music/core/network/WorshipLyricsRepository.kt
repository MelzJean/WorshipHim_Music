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
    @Volatile
    private var purgedLegacyCache = false

    suspend fun fetchLyrics(track: WorshipTrack): WorshipLyricsResult = withContext(Dispatchers.IO) {
        if (!purgedLegacyCache) {
            purgedLegacyCache = true
            runCatching { cachedLyricsDao.purgeUnverifiedCache() }
        }

        val videoKey = videoIdKey(track)
        val spec = WorshipLyricsMatcher.buildQuerySpec(track)
        val verifiedKey = buildTrackKey(spec)

        // 1. User Custom Lyrics or Verified v2 Room Cache
        val customCached = cachedLyricsDao.getLyrics(videoKey)?.takeIf { it.sourceLabel == "Custom" }
        val verifiedCached = customCached ?: cachedLyricsDao.getLyrics(verifiedKey)
        if (verifiedCached != null && verifiedCached.rawLyrics.isNotBlank()) {
            val parsed = parseStoredLyrics(verifiedCached.rawLyrics, verifiedCached.isSynced, verifiedCached.sourceLabel)
            if (parsed.hasLyrics) return@withContext parsed
        }

        // 2. LRCLIB Exact Match (still verified for duration, artist & content)
        if (spec.primaryArtist.isNotBlank() && spec.primaryTitle.isNotBlank()) {
            lrcLibDataSource.fetchExact(spec.primaryArtist, spec.primaryTitle)?.let { exact ->
                WorshipLyricsMatcher.evaluateCandidate(exact, spec, track.durationMs)?.let { verified ->
                    return@withContext cacheAndReturn(track.id, verifiedKey, verified, "LRCLIB")
                }
            }
        }

        // 3. LRCLIB Verified Track + Artist Search (never guesses from title alone)
        if (spec.primaryTitle.isNotBlank() && spec.primaryArtist.isNotBlank()) {
            val structured = lrcLibDataSource.searchByTrackAndArtist(spec.primaryTitle, spec.primaryArtist)
            val candidates = structured.ifEmpty {
                lrcLibDataSource.searchCandidates("${spec.primaryTitle} ${spec.primaryArtist}")
            }
            WorshipLyricsMatcher.selectVerifiedMatch(candidates, spec, track.durationMs)?.let { verified ->
                return@withContext cacheAndReturn(track.id, verifiedKey, verified, "LRCLIB")
            }
        }

        // 4. YouTube Creator Closed Captions (verified non-auto EN/TL/FIL/CEB only)
        val ytLines = fetchYouTubeCreatorCaptions(track)
        if (ytLines.size >= 4) {
            val rawLrc = encodeAsLrc(ytLines)
            if (WorshipLyricsMatcher.isValidLyricBody(rawLrc)) {
                cachedLyricsDao.upsertLyrics(CachedLyricsEntity(verifiedKey, rawLrc, true, "YouTube Captions"))
                syncSavedTrackLyrics(track.id, rawLrc, "")
                return@withContext WorshipLyricsResult(
                    syncedLines = ytLines,
                    isSynced = true,
                    rawLyrics = rawLrc,
                    sourceLabel = "YouTube Captions"
                )
            }
        }

        // 5. Local file embedded/saved lyrics fallback (only for true local device audio)
        if (track.isLocal) {
            val saved = savedTrackDao?.getById(track.id)
            if (saved != null) {
                val offlineRaw = saved.lyricsLrc.ifBlank { saved.lyricsPlain }
                if (WorshipLyricsMatcher.isValidLyricBody(offlineRaw)) {
                    val parsed = parseStoredLyrics(offlineRaw, saved.lyricsLrc.isNotBlank(), "Offline")
                    if (parsed.hasLyrics) return@withContext parsed
                }
            }
        } else {
            // Clear any stale unverified lyrics saved prior to v2 verification
            syncSavedTrackLyrics(track.id, "", "")
        }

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
        cachedLyricsDao.upsertLyrics(CachedLyricsEntity(videoKey, trimmed, isSynced, "Custom"))
        syncSavedTrackLyrics(track.id, if (isSynced) trimmed else "", if (isSynced) "" else trimmed)
        parseStoredLyrics(trimmed, isSynced, "Custom")
    }

    private suspend fun cacheAndReturn(
        trackId: String,
        trackKey: String,
        verified: VerifiedLrcMatch,
        source: String
    ): WorshipLyricsResult {
        val dto = verified.dto
        val syncedRaw = dto.syncedLyrics?.takeIf { verified.allowSynced && it.isNotBlank() }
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
        streams.firstOrNull {
            it.languageTag.startsWith("tl", ignoreCase = true) ||
                it.languageTag.startsWith("fil", ignoreCase = true) ||
                it.languageTag.startsWith("ceb", ignoreCase = true)
        } ?: streams.firstOrNull { it.languageTag.startsWith("en", ignoreCase = true) }

    private fun videoIdKey(track: WorshipTrack): String =
        StreamUrlCache.extractVideoId(track.streamUrl) ?: track.id

    private fun buildTrackKey(spec: WorshipLyricsMatcher.QuerySpec): String =
        "v2|${WorshipLyricsMatcher.normalizeText(spec.primaryTitle)}|${WorshipLyricsMatcher.normalizeText(spec.primaryArtist)}"

    private fun encodeAsLrc(lines: List<LyricLine>): String =
        lines.joinToString("\n") { line ->
            val secTotal = line.timestampMs / 1000L
            String.format(Locale.US, "[%02d:%02d.%02d]%s", secTotal / 60L, secTotal % 60L, (line.timestampMs % 1000L) / 10L, line.text)
        }

    private companion object {
        const val CAPTION_TIMEOUT_MS = 4_000L
    }
}
