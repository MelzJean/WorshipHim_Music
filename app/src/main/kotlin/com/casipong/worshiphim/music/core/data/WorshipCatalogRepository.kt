package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.database.HomeFeedCacheCodec
import com.casipong.worshiphim.music.core.database.HomeFeedCacheDao
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.TagalogWorshipClassifier
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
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
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()
    private val _hasCompletedInitialLoad = MutableStateFlow(false)
    val hasCompletedInitialLoad: StateFlow<Boolean> = _hasCompletedInitialLoad.asStateFlow()
    private val _sessionSeed = MutableStateFlow(System.currentTimeMillis())
    val sessionSeed: StateFlow<Long> = _sessionSeed.asStateFlow()

    private var shelfCursor = 0
    private var rerollCount = 0L
    private var lastSpotlightId: String? = null
    private var lastLoadedGenre: HomeGenre = HomeGenre.FOR_YOU
    @Volatile private var activeTracksGenre: HomeGenre = HomeGenre.FOR_YOU
    private val forYouEngine = ForYouRecommendationEngine(streamDataSource, savedTrackDao, playbackHistoryDao, preferenceStore)
    @Volatile private var shelfTemplates: List<WorshipShelfTemplate> = WorshipShelfTemplates.tagalogForDay(dailySeed())

    fun hasLiveTracksFor(genre: HomeGenre): Boolean = activeTracksGenre == genre && _onlineTracks.value.isNotEmpty()

    private fun dailySeed(): Long {
        val cal = java.util.Calendar.getInstance()
        return (cal.get(java.util.Calendar.YEAR) * 1000L) + cal.get(java.util.Calendar.DAY_OF_YEAR)
    }

    fun reshuffleSession() {
        _sessionSeed.value = System.currentTimeMillis()
        rerollCount++
        shelfCursor = 0
        shelfTemplates = WorshipShelfTemplates.tagalogForDay(dailySeed() + rerollCount)
        _extraShelves.value = emptyList()
    }

    suspend fun refreshCatalog(genre: HomeGenre = HomeGenre.FOR_YOU, force: Boolean = false) {
        loadInitialHomeFeed(genre, force)
    }

    suspend fun loadCachedFeed(genre: HomeGenre): HomeFeedContent? = withContext(Dispatchers.IO) {
        _cachedFeeds.value[genre]?.let { return@withContext it }
        val entity = runCatching { homeFeedCacheDao.getFeed(HomeFeedCacheCodec.categoryKey(genre)) }.getOrNull()
        val decoded = entity?.let { HomeFeedCacheCodec.fromEntity(it) } ?: return@withContext null
        _cachedFeeds.value = _cachedFeeds.value + (genre to decoded)
        decoded
    }

    suspend fun loadInitialHomeFeed(genre: HomeGenre = HomeGenre.FOR_YOU, force: Boolean = false) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        if (genre != lastLoadedGenre) {
            shelfCursor = 0
            _extraShelves.value = emptyList()
            lastLoadedGenre = genre
        }
        shelfTemplates = if (genre == HomeGenre.FOR_YOU && shelfCursor == 0 && _extraShelves.value.isEmpty()) {
            WorshipShelfTemplates.tagalogForDay(dailySeed() + rerollCount)
        } else if (genre != HomeGenre.FOR_YOU) {
            WorshipShelfTemplates.shuffled(dailySeed() + genre.ordinal)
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
                            forYouEngine.buildTier1Queries(forYouEngine.buildUserProfile(), dailySeed() + rerollCount)
                        } else null
                        val tracks = runCatching { streamDataSource.getFeaturedWorshipTracks(genre, customQueries) }.getOrDefault(emptyList())
                        if (tracks.isNotEmpty()) {
                            activeTracksGenre = genre
                            val seed = dailySeed() + rerollCount + genre.ordinal + if (force) 1L else 0L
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
                    _cachedFeeds.value = _cachedFeeds.value + (genre to snapshot)
                    runCatching { homeFeedCacheDao.upsertFeed(HomeFeedCacheCodec.toEntity(genre, snapshot)) }
                }
            }
        } finally {
            _isRefreshing.value = false
            _hasCompletedInitialLoad.value = true
        }
    }

    private suspend fun loadInitialShelves(forYou: Boolean = true) {
        val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks }).map { it.id }.toMutableSet()
        if (forYou) {
            forYouEngine.fetchProgressiveShelves(
                startShelfIndex = _extraShelves.value.size,
                count = 6,
                existingIds = existingIds,
                sessionSeed = dailySeed() + rerollCount,
                loadMore = false
            ) { shelf ->
                _extraShelves.value = (_extraShelves.value + shelf).distinctBy { it.title }
            }
            return
        }
        val seeds = WorshipShelfLoader.buildPersonalizedSeeds(savedTrackDao, playbackHistoryDao, tagalogOnly = false)
        val templates = shelfTemplates.ifEmpty { WorshipShelfTemplates.shuffled(dailySeed()) }
        shelfCursor = WorshipShelfLoader.loadMinimumShelves(
            streamDataSource = streamDataSource,
            personalizedSeeds = seeds,
            templates = templates,
            initialCursor = shelfCursor,
            existingIds = existingIds,
            sessionSeed = dailySeed() + rerollCount,
            minShelves = 6
        ) { batch ->
            _extraShelves.value = (_extraShelves.value + batch).distinctBy { it.title }
        }
    }

    suspend fun loadMoreHomeShelves(batchSize: Int = 3, genre: HomeGenre = lastLoadedGenre) {
        if (_isLoadingMore.value) return
        _isLoadingMore.value = true
        try {
            val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks }).map { it.id }.toMutableSet()
            if (genre == HomeGenre.FOR_YOU) {
                val shelves = forYouEngine.fetchProgressiveShelves(_extraShelves.value.size, batchSize, existingIds, _sessionSeed.value, loadMore = true)
                if (shelves.isNotEmpty()) _extraShelves.value = (_extraShelves.value + shelves).distinctBy { it.title }
                return
            }
            val templates = shelfTemplates.ifEmpty { WorshipShelfTemplates.shuffled(_sessionSeed.value) }
            val (shelves, nextCursor) = WorshipShelfLoader.fetchTemplateBatch(streamDataSource, templates, shelfCursor, batchSize, existingIds, _sessionSeed.value)
            shelfCursor = nextCursor
            if (shelves.isNotEmpty()) _extraShelves.value = (_extraShelves.value + shelves).distinctBy { it.title }
        } finally { _isLoadingMore.value = false }
    }

    fun prefetchFeaturedTracks(feed: HomeFeedContent) =
        streamDataSource.prefetchTracks(listOfNotNull(feed.spotlight) + feed.quickPicks)

    fun getHomeFeed(selectedGenre: HomeGenre): HomeFeedContent {
        val fallback = _cachedFeeds.value[selectedGenre] ?: BundledWorshipSeed.feedForGenre(selectedGenre, _sessionSeed.value)
        val online = if (activeTracksGenre == selectedGenre) _onlineTracks.value else emptyList()
        val local = _localTracks.value
        val genreShelves = if (lastLoadedGenre == selectedGenre) _extraShelves.value else emptyList()
        if (online.isEmpty() && local.isEmpty() && genreShelves.isEmpty()) return fallback
        fun playable(list: List<WorshipTrack>) = list.filter { it.streamUrl.isNotBlank() || it.isLocal }
        fun filterGenre(list: List<WorshipTrack>): List<WorshipTrack> =
            if (selectedGenre == HomeGenre.FOR_YOU) {
                list.filter { TagalogWorshipClassifier.isModernStrictTagalog(it, 2024) }
                    .sortedByDescending { preferenceStore.scoreTrack(it) }
            } else {
                list.filter { it.genre == selectedGenre }.ifEmpty { list }
            }

        val filteredOnline = playable(filterGenre(online))
        val filteredLocal = playable(local).let {
            if (selectedGenre == HomeGenre.FOR_YOU) it.filter { t -> TagalogWorshipClassifier.isModernStrictTagalog(t, 2024) } else it
        }
        val combined = (filteredOnline + filteredLocal).distinctBy { it.id }
        val usedIds = mutableSetOf<String>()
        val rng = Random(_sessionSeed.value + rerollCount + selectedGenre.ordinal)
        val rankedPool = (filteredOnline.take(16) + filteredLocal.take(6)).distinctBy { it.id }
            .sortedByDescending { preferenceStore.scoreTrack(it) }
            .take(10)
        val spotlightPool = rankedPool.filter { it.id != lastSpotlightId }.ifEmpty { rankedPool }
        val spotlight = spotlightPool.shuffled(rng).firstOrNull()?.also { usedIds.add(it.id); lastSpotlightId = it.id }
        val quickPicks = combined.filter { it.id !in usedIds }.shuffled(rng)
            .filter { usedIds.add(it.id) }.take(4)
        val trending = filteredOnline.filter { usedIds.add(it.id) }
            .ifEmpty { combined.filter { usedIds.add(it.id) } }.take(12)
        val devotional = playable(online + local).filter {
            (it.genre == HomeGenre.HYMNS || it.genre == HomeGenre.ACOUSTIC) &&
                (selectedGenre != HomeGenre.FOR_YOU || TagalogWorshipClassifier.isModernStrictTagalog(it, 2024)) &&
                usedIds.add(it.id)
        }.ifEmpty { filteredLocal.filter { usedIds.add(it.id) } }.take(12)
        val shelves = genreShelves.mapNotNull { shelf ->
            val isForeign = shelf.id.startsWith(ForYouRecommendationEngine.FOREIGN_PREFIX)
            val uniqueTracks = shelf.tracks.filter { track ->
                val ok = selectedGenre != HomeGenre.FOR_YOU ||
                    if (isForeign) TagalogWorshipClassifier.isModernRelease(track, 2024)
                    else TagalogWorshipClassifier.isModernStrictTagalog(track, 2024)
                ok && usedIds.add(track.id)
            }.take(12)
            if (uniqueTracks.size < 3) null else shelf.copy(tracks = uniqueTracks)
        }
        return HomeFeedContent(
            spotlight = spotlight ?: fallback.spotlight,
            quickPicks = quickPicks.ifEmpty { fallback.quickPicks },
            trending = trending.ifEmpty { fallback.trending },
            devotionalHymns = devotional.ifEmpty { fallback.devotionalHymns },
            extraShelves = shelves.ifEmpty { fallback.extraShelves }
        )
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
