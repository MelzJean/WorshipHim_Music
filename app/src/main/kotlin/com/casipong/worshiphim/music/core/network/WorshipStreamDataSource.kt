package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchExtractor
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

class WorshipStreamDataSource {

    private val searchExtractors = ConcurrentHashMap<String, SearchExtractor>()
    private val searchNextPages = ConcurrentHashMap<String, Page>()

    suspend fun searchWorshipTracks(
        query: String,
        genre: HomeGenre = HomeGenre.FOR_YOU,
        limit: Int = 20,
        loadMore: Boolean = false
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val base = WorshipSearchFilter.appendWorshipContext(query)
        if (base.isBlank()) return@withContext emptyList()
        runCatching {
            NewPipeDownloader.ensureInitialized()
            if (loadMore) return@runCatching loadMoreTracks(base, genre, query, limit)

            val collected = linkedMapOf<String, WorshipTrack>()
            collectFrom(base, listOf("music_songs"), "", genre, query, collected, limit)
            if (collected.size < MIN_RICH_RESULTS) {
                collectFrom(base, emptyList(), "", genre, query, collected, limit)
            }
            val secondary = secondaryQuery(query, base)
            if (collected.size < MIN_RICH_RESULTS && secondary != null) {
                collectFrom(secondary, listOf("music_songs"), "", genre, query, collected, limit)
                if (collected.size < MIN_RICH_RESULTS) {
                    collectFrom(secondary, emptyList(), "", genre, query, collected, limit)
                }
            }
            collected.values.take(limit).toList()
        }.getOrDefault(emptyList())
    }

    private fun secondaryQuery(original: String, base: String): String? {
        val normalized = WorshipSearchFilter.normalizeQuery(original)
        if (normalized.isBlank()) return null
        val candidate = WorshipSearchFilter.appendWorshipContext("$normalized worship")
        return candidate.takeIf { it.isNotBlank() && !it.equals(base, ignoreCase = true) }
    }

    private fun loadMoreTracks(base: String, genre: HomeGenre, query: String, limit: Int): List<WorshipTrack> {
        val extractor = searchExtractors[base] ?: return emptyList()
        val token = searchNextPages[base] ?: return emptyList()
        val page = extractor.getPage(token)
        val items = page.items.filterIsInstance<StreamInfoItem>()
        val next = page.nextPage?.takeIf { page.hasNextPage() }
        if (next != null) searchNextPages[base] = next else searchNextPages.remove(base)
        return items.mapNotNull { it.toWorshipTrack(genre, query) }.distinctBy { it.id }.take(limit)
    }

    private fun collectFrom(
        searchQuery: String,
        contentFilters: List<String>,
        sortFilter: String,
        genre: HomeGenre,
        queryContext: String,
        out: LinkedHashMap<String, WorshipTrack>,
        limit: Int
    ) {
        val extractor = ServiceList.YouTube.getSearchExtractor(searchQuery, contentFilters, sortFilter)
        extractor.fetchPage()
        val initial = extractor.initialPage
        addItems(initial.items.filterIsInstance<StreamInfoItem>(), genre, queryContext, out)
        var token: Page? = initial.nextPage?.takeIf { initial.hasNextPage() }
        var pages = 0
        while (token != null && pages < MAX_CONTINUATION_PAGES && out.size < limit) {
            val page = extractor.getPage(token)
            addItems(page.items.filterIsInstance<StreamInfoItem>(), genre, queryContext, out)
            token = page.nextPage?.takeIf { page.hasNextPage() }
            pages++
        }
        if (contentFilters.isEmpty()) {
            searchExtractors[searchQuery] = extractor
            if (token != null) searchNextPages[searchQuery] = token else searchNextPages.remove(searchQuery)
        }
    }

    private fun addItems(
        items: List<StreamInfoItem>,
        genre: HomeGenre,
        queryContext: String,
        out: LinkedHashMap<String, WorshipTrack>
    ) {
        items.mapNotNull { it.toWorshipTrack(genre, queryContext) }.forEach { out.putIfAbsent(it.id, it) }
    }

    suspend fun getFeaturedWorshipTracks(
        genre: HomeGenre = HomeGenre.FOR_YOU,
        customQueries: List<Pair<String, HomeGenre>>? = null
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val queries = if (genre == HomeGenre.FOR_YOU && !customQueries.isNullOrEmpty()) customQueries else queriesForGenre(genre)
        coroutineScope {
            queries.map { (q, itemGenre) -> async { searchWorshipTracks(query = q, genre = itemGenre, limit = 8) } }
                .awaitAll().flatten().distinctBy { it.id }
        }
    }

    suspend fun resolvePlayableAudioUrls(pageUrl: String): List<String> = withContext(Dispatchers.IO) {
        val cleanUrl = pageUrl.trim()
        if (cleanUrl.isBlank() || isLocalUri(cleanUrl)) return@withContext emptyList()
        runCatching {
            NewPipeDownloader.ensureInitialized()
            val info = StreamInfo.getInfo(ServiceList.YouTube, cleanUrl)
            val valid = info.audioStreams.filter { it.content.isNotBlank() }
            val m4a = valid.filter { it.isM4a() }.sortedByBitrateDesc()
            val opus = valid.filter { !it.isM4a() && it.isOpus() }.sortedByBitrateDesc()
            val others = valid.filter { !it.isM4a() && !it.isOpus() }.sortedByBitrateDesc()
            val highM4a = m4a.filter { it.effectiveBitrate() >= MIN_PREFERRED_BITRATE_KBPS }
            val highOpus = opus.filter { it.effectiveBitrate() >= MIN_PREFERRED_BITRATE_KBPS }
            (highM4a + highOpus + m4a + opus + others).map { it.content.trim() }.distinct()
        }.getOrDefault(emptyList())
    }

    suspend fun resolvePlayableAudioUrl(pageUrl: String): String? = resolvePlayableAudioUrls(pageUrl).firstOrNull()

    private fun List<AudioStream>.sortedByBitrateDesc(): List<AudioStream> = sortedByDescending { it.effectiveBitrate() }
    private fun AudioStream.effectiveBitrate(): Int = averageBitrate.takeIf { it > 0 } ?: bitrate
    private fun AudioStream.isM4a(): Boolean = format == MediaFormat.M4A || codec?.contains("mp4a", ignoreCase = true) == true
    private fun AudioStream.isOpus(): Boolean = format == MediaFormat.WEBMA_OPUS || format == MediaFormat.WEBMA || codec?.contains("opus", ignoreCase = true) == true

    private fun queriesForGenre(genre: HomeGenre): List<Pair<String, HomeGenre>> = when (genre) {
        HomeGenre.FOR_YOU -> WorshipPreferenceStore.TAGALOG_DEFAULT_QUERIES
        HomeGenre.CONTEMPORARY -> listOf("Victory Worship Tagalog official audio" to HomeGenre.CONTEMPORARY, "Tagalog Christian worship songs" to HomeGenre.CONTEMPORARY)
        HomeGenre.ANTHEMS -> listOf("OPM Christian praise and worship" to HomeGenre.ANTHEMS)
        HomeGenre.ACOUSTIC -> listOf("Tagalog hymns acoustic worship" to HomeGenre.ACOUSTIC)
        HomeGenre.HYMNS -> listOf("Tagalog hymns acoustic worship" to HomeGenre.HYMNS)
        HomeGenre.GOSPEL_CHOIR -> listOf("Tagalog Gospel songs papuri" to HomeGenre.GOSPEL_CHOIR)
        HomeGenre.SOAKING -> listOf("Soaking worship instrumental" to HomeGenre.SOAKING)
    }

    private fun StreamInfoItem.toWorshipTrack(defaultGenre: HomeGenre, queryContext: String): WorshipTrack? {
        val pageUrl = url?.trim().orEmpty()
        val rawTitle = name?.trim().orEmpty()
        if (pageUrl.isBlank() || rawTitle.isBlank()) return null
        val artist = uploaderName?.trim().orEmpty().ifBlank { "Worship Artist" }
        if (!WorshipSearchFilter.isChristianWorshipTrack(rawTitle, artist, duration, queryContext)) return null
        val cleanTitle = cleanWorshipTitle(rawTitle)
        val thumb = thumbnails.maxByOrNull { it.width }?.url?.trim().orEmpty()
        val idSuffix = pageUrl.substringAfter("v=").substringBefore("&").ifBlank { pageUrl.hashCode().toString() }
        val detectedGenre = if (defaultGenre == HomeGenre.FOR_YOU) inferGenre(cleanTitle) else defaultGenre
        return WorshipTrack(
            id = "yt-$idSuffix", title = cleanTitle, artist = artist, subtitle = "$artist • Worship",
            artworkUrl = thumb, genre = detectedGenre, accentHue = accentForGenre(detectedGenre),
            streamUrl = pageUrl, lowBitrateUrl = pageUrl, bitrateKbps = 192, durationMs = duration * 1_000L,
            isLiveRadio = false, isLocal = false
        )
    }

    private fun inferGenre(title: String): HomeGenre {
        val lower = title.lowercase()
        return when {
            "hymn" in lower -> HomeGenre.HYMNS
            "acoustic" in lower -> HomeGenre.ACOUSTIC
            "soaking" in lower || "instrumental" in lower -> HomeGenre.SOAKING
            "gospel" in lower || "choir" in lower -> HomeGenre.GOSPEL_CHOIR
            "elevation" in lower -> HomeGenre.ANTHEMS
            else -> HomeGenre.CONTEMPORARY
        }
    }

    private fun accentForGenre(genre: HomeGenre): Long = when (genre) {
        HomeGenre.HYMNS -> 0xFFB45309
        HomeGenre.ACOUSTIC -> 0xFF7C3AED
        HomeGenre.GOSPEL_CHOIR -> 0xFFFABC45
        HomeGenre.SOAKING -> 0xFF4F46E5
        else -> 0xFF7C5CFF
    }

    companion object {
        private const val MIN_PREFERRED_BITRATE_KBPS = 128
        private const val MAX_CONTINUATION_PAGES = 3
        private const val MIN_RICH_RESULTS = 18
        private val TRAILING_TAG_REGEX = Regex(
            pattern = """(\s*[-|•]\s*|\s+)(official\s+(lyric|music|audio|live|worship)?\s*video|official\s+audio|lyric\s+video|music\s+video|lyrics?|live\s+performance|audio\s+only|hd|4k)$""",
            option = RegexOption.IGNORE_CASE
        )
        private val BRACKET_TAG_REGEX = Regex(
            pattern = """\s*[\(\[]\s*(official\s*(lyric|music|audio|live|worship)?\s*video|official\s+audio|lyric\s+video|music\s+video|lyrics?|live(\s+at\s+[^\)\]]*)?|hd|4k|audio)\s*[\)\]]\s*$""",
            option = RegexOption.IGNORE_CASE
        )

        fun cleanWorshipTitle(raw: String): String {
            var cleaned = raw.trim()
            repeat(3) {
                val next = cleaned.replace(BRACKET_TAG_REGEX, "").replace(TRAILING_TAG_REGEX, "")
                    .trim().trimEnd('-', '|', '•').trim()
                if (next == cleaned || next.isBlank()) return@repeat
                cleaned = next
            }
            return cleaned.ifBlank { raw.trim() }
        }

        fun isLocalUri(value: String): Boolean {
            val lower = value.trim().lowercase()
            return lower.startsWith("file:") || lower.startsWith("content:")
        }

        fun isYouTubePageUrl(value: String): Boolean {
            val lower = value.trim().lowercase()
            return (lower.startsWith("https://") || lower.startsWith("http://")) &&
                (lower.contains("youtube.com/watch") || lower.contains("youtu.be/") || lower.contains("youtube.com/shorts/"))
        }
    }
}
