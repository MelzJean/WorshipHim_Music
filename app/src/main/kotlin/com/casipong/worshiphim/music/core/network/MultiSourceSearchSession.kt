package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchExtractor
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

data class PagedSearchResult(
    val tracks: List<WorshipTrack>,
    val hasMore: Boolean
)

class MultiSourceSearchSession {

    private data class SourceCursor(
        val extractor: SearchExtractor,
        val sourceBadge: String,
        @Volatile var nextPage: Page?
    )

    private data class SourceFetchResult(
        val tracks: List<WorshipTrack>,
        val cursor: SourceCursor?
    )

    private val sessions = ConcurrentHashMap<String, List<SourceCursor>>()

    suspend fun searchInitial(cleanQuery: String): PagedSearchResult = coroutineScope {
        runCatching { NewPipeDownloader.ensureInitialized() }
        val ytMusicDef = async { fetchInitialSource({ ServiceList.YouTube.getSearchExtractor(cleanQuery, listOf("music_songs"), "") }, "YouTube", cleanQuery, null) }
        val ytStdDef = async { fetchInitialSource({ ServiceList.YouTube.getSearchExtractor(cleanQuery) }, "YouTube", cleanQuery, null) }
        val scDef = async { fetchInitialSource({ ServiceList.SoundCloud.getSearchExtractor(cleanQuery) }, "SoundCloud", cleanQuery, MULTI_SOURCE_TIMEOUT_MS) }
        val bcDef = async { fetchInitialSource({ ServiceList.Bandcamp.getSearchExtractor(cleanQuery) }, "Bandcamp", cleanQuery, MULTI_SOURCE_TIMEOUT_MS) }

        val ytMusicRes = ytMusicDef.await()
        val ytStdRes = ytStdDef.await()
        val scRes = scDef.await()
        val bcRes = bcDef.await()

        var ytTracks = ytMusicRes.tracks + ytStdRes.tracks
        val scTracks = scRes.tracks
        val bcTracks = bcRes.tracks

        val initialCount = deduplicateUserSearch(ytTracks + scTracks + bcTracks).size
        if (initialCount < MIN_INITIAL_WAVE_TARGET) {
            val page2MusicDef = async { fetchNextPage(ytMusicRes.cursor, cleanQuery) }
            val page2StdDef = async { fetchNextPage(ytStdRes.cursor, cleanQuery) }
            ytTracks = ytTracks + page2MusicDef.await() + page2StdDef.await()
        }

        val cursors = listOfNotNull(ytMusicRes.cursor, ytStdRes.cursor, scRes.cursor, bcRes.cursor)
        sessions[cleanQuery] = cursors

        val merged = rankAndInterleave(cleanQuery, ytTracks, scTracks, bcTracks)
        PagedSearchResult(tracks = merged, hasMore = cursors.any { it.nextPage != null })
    }

    suspend fun loadMore(cleanQuery: String): PagedSearchResult = coroutineScope {
        val cursors = sessions[cleanQuery].orEmpty()
        if (cursors.isEmpty()) return@coroutineScope PagedSearchResult(emptyList(), hasMore = false)

        val fetchedBySource = cursors.map { cursor ->
            async { cursor.sourceBadge to fetchNextPage(cursor, cleanQuery) }
        }.awaitAll()

        val ytMore = fetchedBySource.filter { it.first == "YouTube" }.flatMap { it.second }
        val scMore = fetchedBySource.filter { it.first == "SoundCloud" }.flatMap { it.second }
        val bcMore = fetchedBySource.filter { it.first == "Bandcamp" }.flatMap { it.second }

        val merged = rankAndInterleave(cleanQuery, ytMore, scMore, bcMore)
        PagedSearchResult(tracks = merged, hasMore = cursors.any { it.nextPage != null })
    }

    private suspend fun fetchInitialSource(
        extractorProvider: () -> SearchExtractor,
        sourceBadge: String,
        cleanQuery: String,
        timeoutMs: Long?
    ): SourceFetchResult {
        val block: () -> SourceFetchResult = {
            runCatching {
                val extractor = extractorProvider()
                extractor.fetchPage()
                val page = extractor.initialPage
                val tracks = mapFilteredItems(page.items, sourceBadge, cleanQuery)
                val next = page.nextPage?.takeIf { page.hasNextPage() }
                SourceFetchResult(tracks, SourceCursor(extractor, sourceBadge, next))
            }.getOrElse { SourceFetchResult(emptyList(), null) }
        }
        return if (timeoutMs != null) {
            withTimeoutOrNull(timeoutMs) { runInterruptible(Dispatchers.IO) { block() } }
                ?: SourceFetchResult(emptyList(), null)
        } else {
            runInterruptible(Dispatchers.IO) { block() }
        }
    }

    private suspend fun fetchNextPage(cursor: SourceCursor?, cleanQuery: String): List<WorshipTrack> {
        val token = cursor?.nextPage ?: return emptyList()
        return withTimeoutOrNull(MULTI_SOURCE_TIMEOUT_MS) {
            runInterruptible(Dispatchers.IO) {
                runCatching {
                    val page = cursor.extractor.getPage(token)
                    cursor.nextPage = page.nextPage?.takeIf { page.hasNextPage() }
                    mapFilteredItems(page.items, cursor.sourceBadge, cleanQuery)
                }.getOrDefault(emptyList())
            }
        }.orEmpty()
    }

    private fun mapFilteredItems(
        items: List<*>,
        sourceBadge: String,
        cleanQuery: String
    ): List<WorshipTrack> = items
        .filterIsInstance<StreamInfoItem>()
        .mapNotNull { item ->
            item.toWorshipTrack(
                defaultGenre = HomeGenre.FOR_YOU,
                queryContext = cleanQuery,
                isUserSearch = true,
                sourceBadge = sourceBadge
            )
        }

    private fun rankAndInterleave(
        query: String,
        youtube: List<WorshipTrack>,
        soundCloud: List<WorshipTrack>,
        bandcamp: List<WorshipTrack>
    ): List<WorshipTrack> {
        val rankedYt = youtube.sortedByDescending { scoreTrackMatch(query, it) }
        val rankedSc = soundCloud.sortedByDescending { scoreTrackMatch(query, it) }
        val rankedBc = bandcamp.sortedByDescending { scoreTrackMatch(query, it) }

        val interleaved = interleaveSources(rankedYt, rankedSc, rankedBc)
        val (exactMatches, others) = interleaved.partition {
            scoreTrackMatch(query, it) >= EXACT_MATCH_SCORE_THRESHOLD
        }
        val ordered = exactMatches.sortedByDescending { scoreTrackMatch(query, it) } + others
        return deduplicateUserSearch(ordered)
    }

    private fun interleaveSources(
        first: List<WorshipTrack>,
        second: List<WorshipTrack>,
        third: List<WorshipTrack>
    ): List<WorshipTrack> {
        val maxLen = maxOf(first.size, second.size, third.size)
        val out = ArrayList<WorshipTrack>(first.size + second.size + third.size)
        for (i in 0 until maxLen) {
            if (i < first.size) out += first[i]
            if (i < second.size) out += second[i]
            if (i < third.size) out += third[i]
        }
        return out
    }

    companion object {
        private const val MIN_INITIAL_WAVE_TARGET = 25
        private const val EXACT_MATCH_SCORE_THRESHOLD = 100
        private const val MULTI_SOURCE_TIMEOUT_MS = 6_000L
        private val FEATURED_ARTIST_REGEX = Regex("""(?i)\b(?:feat\.?|ft\.?|featuring)\s+([^)\]]+)""")

        fun deduplicateUserSearch(tracks: List<WorshipTrack>): List<WorshipTrack> {
            val seenIds = HashSet<String>()
            val seenCrossSourceKeys = HashSet<String>()
            val result = ArrayList<WorshipTrack>(tracks.size)
            for (track in tracks) {
                if (!seenIds.add(track.id)) continue
                val titleWithDistinctions = listOfNotNull(
                    track.title.trim(),
                    track.renditionTag?.trim()?.takeIf { it.isNotBlank() }
                ).joinToString(" ")
                val normTitle = normalizeDedupeKey(titleWithDistinctions)
                val normArtist = normalizeDedupeKey(track.artist)
                val featured = FEATURED_ARTIST_REGEX.find(track.title)
                    ?.groupValues?.getOrNull(1)
                    ?.let(::normalizeDedupeKey)
                    .orEmpty()
                val crossSourceKey = "$normTitle|$normArtist|$featured"
                if (seenCrossSourceKeys.add(crossSourceKey)) {
                    result += track
                }
            }
            return result
        }

        private fun scoreTrackMatch(query: String, track: WorshipTrack): Int {
            val normQuery = normalizeDedupeKey(query)
            if (normQuery.isBlank()) return 0
            val normTitle = normalizeDedupeKey(track.title)
            val normArtist = normalizeDedupeKey(track.artist)
            var score = 0
            if (normTitle == normQuery) score += 120
            if (normArtist == normQuery) score += 100
            if ("$normTitle $normArtist" == normQuery || "$normArtist $normTitle" == normQuery) score += 130
            if (normQuery in normTitle) score += 60
            if (normQuery in normArtist) score += 45
            val tokens = normQuery.split(' ').filter { it.isNotBlank() }
            if (tokens.isNotEmpty()) {
                val combined = "$normTitle $normArtist"
                if (tokens.all { it in combined }) score += 30
                tokens.forEach { token ->
                    if (token in normTitle) score += 10
                    if (token in normArtist) score += 6
                }
            }
            return score
        }
    }
}
