package com.casipong.worshiphim.music.core.network

import android.os.Process
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchExtractor
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

class WorshipStreamDataSource {

    private val searchExtractors = ConcurrentHashMap<String, SearchExtractor>()
    private val searchNextPages = ConcurrentHashMap<String, Page>()
    private val streamUrlCache = StreamUrlCache()
    private val inFlightResolves = ConcurrentHashMap<String, Deferred<CachedStreamEntry?>>()
    private val relatedTracksCache = ConcurrentHashMap<String, List<WorshipTrack>>()
    private val streamInfoCache = ConcurrentHashMap<String, StreamInfo>()
    private val resolveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefetchSemaphore = Semaphore(3)
    private val userSearchSession = MultiSourceSearchSession()

    suspend fun searchTracks(query: String): List<WorshipTrack> =
        searchTracksPaged(query).tracks

    suspend fun searchMinusOneTracks(title: String, artist: String): List<WorshipTrack> =
        MinusOneSearchHelper.search(title, artist)

    suspend fun searchTracksPaged(query: String): PagedSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = WorshipSearchFilter.normalizeQuery(query)
        if (cleanQuery.isBlank()) return@withContext PagedSearchResult(emptyList(), hasMore = false)
        userSearchSession.searchInitial(cleanQuery)
    }

    suspend fun loadMoreSearchTracks(query: String): PagedSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = WorshipSearchFilter.normalizeQuery(query)
        if (cleanQuery.isBlank()) return@withContext PagedSearchResult(emptyList(), hasMore = false)
        userSearchSession.loadMore(cleanQuery)
    }

    suspend fun searchWorshipTracks(
        query: String,
        genre: HomeGenre = HomeGenre.FOR_YOU,
        limit: Int = 30,
        loadMore: Boolean = false
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val base = WorshipSearchFilter.appendWorshipContext(query)
        if (base.isBlank()) return@withContext emptyList()
        runCatching {
            NewPipeDownloader.ensureInitialized()
            if (loadMore && searchNextPages.containsKey(base)) return@runCatching loadMoreTracks(base, genre, query, limit)

            val official = linkedMapOf<String, WorshipTrack>()
            collectPage(base, listOf("music_songs"), genre, query, official, fetchPage2 = false)

            val merged = linkedMapOf<String, WorshipTrack>()
            official.values.forEach { merged[it.id] = it }

            if (official.size < MIN_OFFICIAL_SUFFICIENT) {
                val standard = linkedMapOf<String, WorshipTrack>()
                collectPage(base, emptyList(), genre, query, standard, fetchPage2 = true, minTarget = MIN_MERGED_TARGET - official.size)
                standard.values.forEach { merged.putIfAbsent(it.id, it) }
            }

            deduplicateTracks(merged.values).take(limit)
        }.getOrDefault(emptyList())
    }

    private fun loadMoreTracks(base: String, genre: HomeGenre, query: String, limit: Int): List<WorshipTrack> {
        val extractor = searchExtractors[base] ?: return emptyList()
        val token = searchNextPages[base] ?: return emptyList()
        val page = extractor.getPage(token)
        val items = page.items.filterIsInstance<StreamInfoItem>()
        val next = page.nextPage?.takeIf { page.hasNextPage() }
        if (next != null) searchNextPages[base] = next else searchNextPages.remove(base)
        return deduplicateTracks(items.mapNotNull { it.toWorshipTrack(genre, query) }).take(limit)
    }

    private fun collectPage(
        searchQuery: String,
        contentFilters: List<String>,
        genre: HomeGenre,
        queryContext: String,
        out: LinkedHashMap<String, WorshipTrack>,
        fetchPage2: Boolean,
        minTarget: Int = MIN_MERGED_TARGET,
        isUserSearch: Boolean = false
    ) {
        val extractor = ServiceList.YouTube.getSearchExtractor(searchQuery, contentFilters, "")
        extractor.fetchPage()
        val initial = extractor.initialPage
        addItems(initial.items.filterIsInstance<StreamInfoItem>(), genre, queryContext, out, isUserSearch)
        var token: Page? = initial.nextPage?.takeIf { initial.hasNextPage() }
        if (fetchPage2 && token != null && out.size < minTarget) {
            val page2 = extractor.getPage(token)
            addItems(page2.items.filterIsInstance<StreamInfoItem>(), genre, queryContext, out, isUserSearch)
            token = page2.nextPage?.takeIf { page2.hasNextPage() }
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
        out: LinkedHashMap<String, WorshipTrack>,
        isUserSearch: Boolean = false
    ) {
        items.mapNotNull { it.toWorshipTrack(genre, queryContext, isUserSearch) }.forEach { out.putIfAbsent(it.id, it) }
    }

    suspend fun getFeaturedWorshipTracks(
        genre: HomeGenre = HomeGenre.FOR_YOU,
        customQueries: List<Pair<String, HomeGenre>>? = null
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val queries = if (genre == HomeGenre.FOR_YOU && !customQueries.isNullOrEmpty()) customQueries else queriesForGenre(genre)
        coroutineScope {
            queries.map { (q, itemGenre) ->
                async {
                    kotlinx.coroutines.withTimeoutOrNull(4_500L) { runCatching { searchWorshipTracks(q, itemGenre, 8) }.getOrDefault(emptyList()) }.orEmpty()
                }
            }.awaitAll().flatten().distinctBy { it.id }
        }
    }

    fun getCachedAudioUrls(pageUrl: String): List<String>? {
        val entry = streamUrlCache.get(pageUrl) ?: return null
        return (listOf(entry.streamUrl) + entry.fallbackUrls).distinct()
    }

    fun getCachedMimeType(pageUrl: String, streamUrl: String? = null): String? {
        val entry = streamUrlCache.get(pageUrl)
        return if (!streamUrl.isNullOrBlank()) entry?.urlMimeTypes?.get(streamUrl) ?: MultiSourceStreamExtractor.inferAudioMimeType(streamUrl)
        else entry?.mimeType
    }
    fun getCachedStreamInfo(videoIdOrUrl: String): StreamInfo? = StreamUrlCache.normalizeKey(videoIdOrUrl)?.let { streamInfoCache[it] }
    fun evictStreamCache(videoIdOrUrl: String) = streamUrlCache.evict(videoIdOrUrl)
    fun evictOnError(videoIdOrUrl: String, error: Throwable?) = streamUrlCache.evictIfForbidden(videoIdOrUrl, error)

    suspend fun resolveAudioStream(videoId: String, forceRefresh: Boolean = false): CachedStreamEntry? {
        val key = StreamUrlCache.normalizeKey(videoId) ?: return null
        if (isLocalUri(videoId)) return null
        if (forceRefresh) streamUrlCache.evict(key) else streamUrlCache.get(key)?.let { return it }
        val watchUrl = StreamUrlCache.toYouTubeWatchUrl(videoId)
        val deferred = inFlightResolves.computeIfAbsent(key) {
            resolveScope.async {
                try { fetchAndCacheStream(key, watchUrl) } finally { inFlightResolves.remove(key) }
            }
        }
        return deferred.await()
    }

    private fun fetchAndCacheStream(key: String, watchUrl: String): CachedStreamEntry? =
        MultiSourceStreamExtractor.resolveAndCache(key, watchUrl, streamUrlCache) { info ->
            streamInfoCache[key] = info
            if (isYouTubePageUrl(watchUrl)) {
                relatedTracksCache[key] = info.extractRelatedWorshipTracks()
            }
        }

    fun prefetchTracks(tracks: List<WorshipTrack>) {
        tracks.asSequence()
            .filter { !it.isLocal && !it.isLiveRadio && isStreamPageUrl(it.streamUrl) }
            .distinctBy { StreamUrlCache.normalizeKey(it.streamUrl) ?: it.id }
            .filter { t -> streamUrlCache.get(t.streamUrl) == null && StreamUrlCache.normalizeKey(t.streamUrl)?.let(inFlightResolves::containsKey) != true }
            .forEach { track ->
                resolveScope.launch {
                    prefetchSemaphore.withPermit {
                        val prevPriority = Process.getThreadPriority(Process.myTid())
                        runCatching {
                            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
                            resolveAudioStream(track.streamUrl)
                        }
                        runCatching { Process.setThreadPriority(prevPriority) }
                    }
                }
            }
    }

    suspend fun resolvePlayableAudioUrls(pageUrl: String, forceRefresh: Boolean = false): List<String> = withContext(Dispatchers.IO) {
        val cleanUrl = pageUrl.trim()
        if (cleanUrl.isBlank() || isLocalUri(cleanUrl)) return@withContext emptyList()
        val entry = resolveAudioStream(cleanUrl, forceRefresh = forceRefresh) ?: return@withContext emptyList()
        (listOf(entry.streamUrl) + entry.fallbackUrls).distinct()
    }

    fun getCachedRelatedTracks(pageUrl: String): List<WorshipTrack> =
        StreamUrlCache.normalizeKey(pageUrl)?.let { relatedTracksCache[it] }.orEmpty()

    suspend fun getRelatedWorshipTracks(
        pageUrl: String,
        defaultGenre: HomeGenre = HomeGenre.FOR_YOU
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val cleanUrl = pageUrl.trim()
        if (cleanUrl.isBlank() || isLocalUri(cleanUrl) || !isYouTubePageUrl(cleanUrl)) return@withContext emptyList()
        val key = StreamUrlCache.normalizeKey(cleanUrl) ?: return@withContext emptyList()
        relatedTracksCache[key]?.let { return@withContext it }
        runCatching {
            NewPipeDownloader.ensureInitialized()
            val canonicalUrl = StreamUrlCache.toYouTubeWatchUrl(cleanUrl)
            val info = streamInfoCache[key] ?: MultiSourceStreamExtractor.getStreamInfo(canonicalUrl).also { streamInfoCache[key] = it }
            val related = info.extractRelatedWorshipTracks(defaultGenre)
            relatedTracksCache[key] = related
            if (streamUrlCache.get(key) == null) {
                val (urls, mimeType) = info.extractPlayableAudioUrlsWithMime()
                urls.firstOrNull()?.let { primary -> streamUrlCache.put(key, primary, mimeType, urls.drop(1), info.extractAudioMimeMap()) }
            }
            related
        }.getOrDefault(emptyList())
    }

    suspend fun resolvePlayableAudioUrl(pageUrl: String): String? = resolvePlayableAudioUrls(pageUrl).firstOrNull()

    companion object {
        private const val MIN_OFFICIAL_SUFFICIENT = 20
        private const val MIN_MERGED_TARGET = 25

        fun cleanWorshipTitle(raw: String): String =
            com.casipong.worshiphim.music.core.network.cleanWorshipTitle(raw)

        fun isLocalUri(value: String): Boolean {
            val lower = value.trim().lowercase()
            return lower.startsWith("file:") || lower.startsWith("content:")
        }

        fun isYouTubePageUrl(value: String): Boolean =
            MultiSourceStreamExtractor.isYouTubeUrl(value)

        fun isStreamPageUrl(value: String): Boolean =
            MultiSourceStreamExtractor.isSupportedStreamPageUrl(value)
    }
}
