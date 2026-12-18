package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.database.HomeFeedCacheCodec
import com.casipong.worshiphim.music.core.database.HomeFeedCacheDao
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class WorshipCatalogRepository(
    private val streamDataSource: WorshipStreamDataSource,
    private val localScanner: LocalAudioScanner,
    private val preferenceStore: WorshipPreferenceStore,
    private val savedTrackDao: SavedTrackDao,
    private val playbackHistoryDao: PlaybackHistoryDao,
    private val homeFeedCacheDao: HomeFeedCacheDao
) {
    private val _onlineTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val onlineTracks: StateFlow<List<WorshipTrack>> = _onlineTracks.asStateFlow()
    private val _localTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val localTracks: StateFlow<List<WorshipTrack>> = _localTracks.asStateFlow()
    private val _extraShelves = MutableStateFlow<List<WorshipShelf>>(emptyList())
    val extraShelves: StateFlow<List<WorshipShelf>> = _extraShelves.asStateFlow()
    private val _cachedFeeds = MutableStateFlow<Map<HomeGenre, HomeFeedContent>>(emptyMap())
    private val cachedFeedTimestamps = ConcurrentHashMap<HomeGenre, Long>()
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()
    private val _hasCompletedInitialLoad = MutableStateFlow(false)
    val hasCompletedInitialLoad: StateFlow<Boolean> = _hasCompletedInitialLoad.asStateFlow()
    private val _sessionSeed = MutableStateFlow(ANCHORED_HOME_SEED)
    val sessionSeed: StateFlow<Long> = _sessionSeed.asStateFlow()

    private var shelfCursor = 0
    private var forYouShelfCursor = 0
    private var rerollCount = 0L
    private var pinnedSpotlightId: String? = null
    private var avoidSpotlightId: String? = null
    private var lastLoadedGenre: HomeGenre = HomeGenre.FOR_YOU
    @Volatile private var activeTracksGenre: HomeGenre = HomeGenre.FOR_YOU
    private val forYouEngine = ForYouRecommendationEngine(streamDataSource, savedTrackDao, playbackHistoryDao, preferenceStore)
    @Volatile private var shelfTemplates: List<WorshipShelfTemplate> = WorshipShelfTemplates.tagalogForDay(ANCHORED_HOME_SEED)

    fun hasLiveTracksFor(genre: HomeGenre): Boolean = activeTracksGenre == genre && _onlineTracks.value.isNotEmpty()

    fun hasCachedFeed(genre: HomeGenre): Boolean = _cachedFeeds.value[genre] != null

    fun hasFreshCache(genre: HomeGenre, nowMs: Long = System.currentTimeMillis()): Boolean {
        val cached = _cachedFeeds.value[genre] ?: return false
        if (cached.quickPicks.size < 6) return false
        val updatedAt = cachedFeedTimestamps[genre] ?: return false
        return (nowMs - updatedAt) < CACHE_TTL_MS
    }

    private fun anchoredSeed(): Long = ANCHORED_HOME_SEED + rerollCount

    fun reshuffleSession() {
        rerollCount++
        _sessionSeed.value = anchoredSeed()
        avoidSpotlightId = pinnedSpotlightId
        pinnedSpotlightId = null
        shelfCursor = 0
        forYouShelfCursor = 0
        shelfTemplates = WorshipShelfTemplates.tagalogForDay(anchoredSeed())
        _extraShelves.value = emptyList()
    }

    suspend fun refreshCatalog(genre: HomeGenre = HomeGenre.FOR_YOU, force: Boolean = false) {
        loadInitialHomeFeed(genre, force)
    }

    suspend fun loadCachedFeed(genre: HomeGenre): HomeFeedContent? = withContext(Dispatchers.IO) {
        _cachedFeeds.value[genre]?.let { return@withContext it }
        val entity = runCatching { homeFeedCacheDao.getFeed(HomeFeedCacheCodec.categoryKey(genre)) }.getOrNull()
        val decoded = entity?.let { HomeFeedCacheCodec.fromEntity(it) } ?: return@withContext null
        cachedFeedTimestamps[genre] = entity.updatedAtMs
        _cachedFeeds.value = _cachedFeeds.value + (genre to decoded)
        decoded
    }

    private suspend fun cacheFeedSnapshot(genre: HomeGenre, snapshot: HomeFeedContent) {
        val now = System.currentTimeMillis()
        cachedFeedTimestamps[genre] = now
        _cachedFeeds.value = _cachedFeeds.value + (genre to snapshot)
        runCatching { homeFeedCacheDao.upsertFeed(HomeFeedCacheCodec.toEntity(genre, snapshot, now)) }
    }

    /** Refreshes the Room cache in the background without mutating visible UI state. */
    suspend fun refreshCacheSilently(genre: HomeGenre = HomeGenre.FOR_YOU) {
        if (_isRefreshing.value || hasFreshCache(genre)) return
        withContext(Dispatchers.IO) {
            val snapshot = HomeFeedComposer.fetchSilentSnapshot(
                genre, anchoredSeed(), _sessionSeed.value, rerollCount, avoidSpotlightId,
                _cachedFeeds.value[genre], streamDataSource, localScanner, forYouEngine,
                savedTrackDao, playbackHistoryDao, preferenceStore
            ) ?: return@withContext
            cacheFeedSnapshot(genre, snapshot)
        }
    }

    suspend fun loadInitialHomeFeed(genre: HomeGenre = HomeGenre.FOR_YOU, force: Boolean = false) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        if (genre != lastLoadedGenre) {
            shelfCursor = 0
            forYouShelfCursor = 0
            _extraShelves.value = emptyList()
            lastLoadedGenre = genre
        }
        shelfTemplates = if (genre == HomeGenre.FOR_YOU && shelfCursor == 0 && _extraShelves.value.isEmpty()) {
            WorshipShelfTemplates.tagalogForDay(anchoredSeed())
        } else if (genre != HomeGenre.FOR_YOU) {
            WorshipShelfTemplates.shuffled(anchoredSeed() + genre.ordinal)
        } else shelfTemplates
        try {
            withContext(Dispatchers.IO) {
                coroutineScope {
                    launch {
                        val local = runCatching { localScanner.scanDeviceAudio() }.getOrDefault(emptyList())
                        if (local.isNotEmpty()) _localTracks.value = local
                    }
                    launch {
                        val customQueries = if (genre == HomeGenre.FOR_YOU) {
                            forYouEngine.buildTier1Queries(forYouEngine.buildUserProfile(), anchoredSeed())
                        } else null
                        val tracks = runCatching { streamDataSource.getFeaturedWorshipTracks(genre, customQueries) }.getOrDefault(emptyList())
                        if (tracks.isNotEmpty()) {
                            activeTracksGenre = genre
                            val seed = anchoredSeed() + genre.ordinal + if (force) 1L else 0L
                            _onlineTracks.value = tracks.shuffled(Random(seed)).distinctBy { it.id }
                        }
                    }
                    if (genre == HomeGenre.FOR_YOU || _extraShelves.value.size < 6) {
                        launch { loadInitialShelves(forYou = genre == HomeGenre.FOR_YOU) }
                    }
                }
                if ((_onlineTracks.value.isNotEmpty() && activeTracksGenre == genre) || _extraShelves.value.isNotEmpty()) {
                    val snapshot = getHomeFeed(genre)
                    prefetchFeaturedTracks(snapshot)
                    cacheFeedSnapshot(genre, snapshot)
                }
            }
        } finally {
            _isRefreshing.value = false
            _hasCompletedInitialLoad.value = true
        }
    }

    private fun appendShelf(shelf: WorshipShelf) {
        _extraShelves.value = (_extraShelves.value + shelf).distinctBy { it.id }
    }

    private suspend fun loadInitialShelves(forYou: Boolean = true) {
        val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks }).map { it.id }.toMutableSet()
        if (forYou) {
            forYouEngine.fetchProgressiveShelves(forYouShelfCursor, 6, existingIds, anchoredSeed(), loadMore = false, ::appendShelf)
            forYouShelfCursor = maxOf(forYouShelfCursor, 6)
            return
        }
        val seeds = WorshipShelfLoader.buildPersonalizedSeeds(savedTrackDao, playbackHistoryDao, tagalogOnly = false)
        val templates = shelfTemplates.ifEmpty { WorshipShelfTemplates.shuffled(anchoredSeed()) }
        shelfCursor = WorshipShelfLoader.loadMinimumShelves(
            streamDataSource, seeds, templates, shelfCursor, existingIds, anchoredSeed(), 6
        ) { batch -> batch.forEach(::appendShelf) }
    }

    suspend fun loadMoreHomeShelves(batchSize: Int = 4, genre: HomeGenre = lastLoadedGenre) {
        if (_isLoadingMore.value) return
        _isLoadingMore.value = true
        try {
            val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks }).map { it.id }.toMutableSet()
            if (genre == HomeGenre.FOR_YOU) {
                val loaded = forYouEngine.fetchProgressiveShelves(forYouShelfCursor, batchSize, existingIds, _sessionSeed.value, loadMore = false, ::appendShelf)
                forYouShelfCursor += batchSize
                if (loaded.isNotEmpty()) return
            }
            val templates = shelfTemplates.ifEmpty { WorshipShelfTemplates.shuffled(_sessionSeed.value) }
            val (_, nextCursor) = WorshipShelfLoader.fetchTemplateBatch(
                streamDataSource, templates, shelfCursor, batchSize, existingIds, _sessionSeed.value, ::appendShelf
            )
            shelfCursor = nextCursor
        } finally { _isLoadingMore.value = false }
    }

    fun prefetchFeaturedTracks(feed: HomeFeedContent) =
        streamDataSource.prefetchTracks(
            (listOfNotNull(feed.spotlight) + feed.quickPicks + feed.trending.take(4) + feed.devotionalHymns.take(4))
                .distinctBy { it.id }
        )

    fun getHomeFeed(selectedGenre: HomeGenre): HomeFeedContent {
        val cached = _cachedFeeds.value[selectedGenre]
        val fallback = cached ?: BundledWorshipSeed.feedForGenre(selectedGenre, _sessionSeed.value)
        val online = if (activeTracksGenre == selectedGenre) _onlineTracks.value else emptyList()
        val genreShelves = if (lastLoadedGenre == selectedGenre) _extraShelves.value else emptyList()
        val (feed, nextSpotlightId) = HomeFeedComposer.compose(
            selectedGenre = selectedGenre,
            online = online,
            local = _localTracks.value,
            genreShelves = genreShelves,
            fallback = fallback,
            hasCachedFallback = cached != null,
            sessionSeed = _sessionSeed.value,
            rerollCount = rerollCount,
            pinnedSpotlightId = pinnedSpotlightId,
            avoidSpotlightId = avoidSpotlightId,
            preferenceStore = preferenceStore
        )
        pinnedSpotlightId = nextSpotlightId
        return feed
    }

    companion object {
        private const val ANCHORED_HOME_SEED = 202601L
        private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L
    }

    suspend fun searchTracks(query: String, genre: HomeGenre? = null): List<WorshipTrack> {
        val q = query.trim()
        if (q.isNotBlank()) preferenceStore.recordSearchQuery(q)
        val remoteResults = when {
            q.isBlank() -> { if (_onlineTracks.value.isEmpty()) refreshCatalog(genre ?: HomeGenre.FOR_YOU); emptyList() }
            genre == null -> streamDataSource.searchTracks(q)
            else -> streamDataSource.searchWorshipTracks(q, genre, limit = 30)
        }
        val cached = (_onlineTracks.value + _localTracks.value).filter { it.streamUrl.isNotBlank() || it.isLocal }
        return (remoteResults + cached).distinctBy { it.id }.filter { track ->
            (genre == null || genre == HomeGenre.FOR_YOU || track.genre == genre) &&
                (q.isBlank() || track.title.contains(q, true) || track.artist.contains(q, true) || track.subtitle.contains(q, true))
        }
    }
}
