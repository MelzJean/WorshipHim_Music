package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class WorshipCatalogRepository(
    private val streamDataSource: WorshipStreamDataSource,
    private val localScanner: LocalAudioScanner,
    private val preferenceStore: WorshipPreferenceStore,
    private val savedTrackDao: SavedTrackDao,
    private val playbackHistoryDao: PlaybackHistoryDao
) {
    private val _onlineTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val onlineTracks: StateFlow<List<WorshipTrack>> = _onlineTracks.asStateFlow()
    private val _localTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val localTracks: StateFlow<List<WorshipTrack>> = _localTracks.asStateFlow()
    private val _extraShelves = MutableStateFlow<List<WorshipShelf>>(emptyList())
    val extraShelves: StateFlow<List<WorshipShelf>> = _extraShelves.asStateFlow()
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()
    private val _hasCompletedInitialLoad = MutableStateFlow(false)
    val hasCompletedInitialLoad: StateFlow<Boolean> = _hasCompletedInitialLoad.asStateFlow()
    private val _sessionSeed = MutableStateFlow(System.currentTimeMillis())
    val sessionSeed: StateFlow<Long> = _sessionSeed.asStateFlow()

    private var shelfCursor = 0
    @Volatile private var shelfTemplates: List<WorshipShelfTemplate> = WorshipShelfTemplates.shuffled(_sessionSeed.value)

    fun reshuffleSession() {
        _sessionSeed.value = System.currentTimeMillis()
        shelfCursor = 0
        shelfTemplates = WorshipShelfTemplates.shuffled(_sessionSeed.value)
        _extraShelves.value = emptyList()
    }

    suspend fun refreshCatalog(genre: HomeGenre = HomeGenre.FOR_YOU, force: Boolean = false) {
        loadInitialHomeFeed(genre, force)
    }

    suspend fun loadInitialHomeFeed(genre: HomeGenre = HomeGenre.FOR_YOU, force: Boolean = false) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        if (genre == HomeGenre.FOR_YOU && shelfCursor == 0 && _extraShelves.value.isEmpty()) {
            shelfTemplates = WorshipShelfTemplates.shuffled(_sessionSeed.value)
        }
        try {
            coroutineScope {
                launch {
                    val local = runCatching { localScanner.scanDeviceAudio() }.getOrDefault(emptyList())
                    if (local.isNotEmpty()) _localTracks.value = local
                }
                launch {
                    val customQueries = if (genre == HomeGenre.FOR_YOU) personalizedQueries() else null
                    val tracks = runCatching { streamDataSource.getFeaturedWorshipTracks(genre, customQueries) }.getOrDefault(emptyList())
                    if (tracks.isNotEmpty()) {
                        val seed = _sessionSeed.value + genre.ordinal + if (force) 1L else 0L
                        _onlineTracks.value = tracks.shuffled(Random(seed)).distinctBy { it.id }
                    }
                }
                if (genre == HomeGenre.FOR_YOU || _extraShelves.value.size < 6) {
                    launch { loadInitialShelves() }
                }
            }
        } finally {
            _isRefreshing.value = false
            _hasCompletedInitialLoad.value = true
        }
    }

    private suspend fun personalizedQueries(): List<Pair<String, HomeGenre>> {
        val base = preferenceStore.personalizedQueries().toMutableList()
        val recent = runCatching { savedTrackDao.getRecentlyPlayed(6) }.getOrDefault(emptyList())
        val history = runCatching { playbackHistoryDao.getRecentHistory(6) }.getOrDefault(emptyList())
        recent.firstOrNull()?.let { t ->
            val artist = t.artist.trim()
            if (artist.isNotBlank() && !artist.equals("Worship Artist", ignoreCase = true)) {
                val g = runCatching { HomeGenre.valueOf(t.genreName) }.getOrDefault(HomeGenre.FOR_YOU)
                base.add(0, "$artist worship" to g)
            }
        }
        history.firstOrNull()?.let { h ->
            val artist = h.artist.trim()
            if (artist.isNotBlank() && !artist.equals("Worship Artist", ignoreCase = true) &&
                recent.none { it.artist.equals(artist, ignoreCase = true) }
            ) {
                base.add(0, "$artist worship" to HomeGenre.FOR_YOU)
            }
        }
        runCatching { savedTrackDao.getFavoriteTracks(3) }.getOrDefault(emptyList()).firstOrNull()?.let { fav ->
            val artist = fav.artist.trim()
            if (artist.isNotBlank() && !artist.equals("Worship Artist", ignoreCase = true)) {
                base.add("$artist worship" to HomeGenre.FOR_YOU)
            }
        }
        return base.distinctBy { it.first.lowercase() }.take(10)
    }

    private suspend fun loadInitialShelves() {
        val seeds = WorshipShelfLoader.buildPersonalizedSeeds(savedTrackDao, playbackHistoryDao)
        val templates = shelfTemplates.ifEmpty { WorshipShelfTemplates.shuffled(_sessionSeed.value) }
        val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks }).map { it.id }.toMutableSet()
        shelfCursor = WorshipShelfLoader.loadMinimumShelves(
            streamDataSource = streamDataSource,
            personalizedSeeds = seeds,
            templates = templates,
            initialCursor = shelfCursor,
            existingIds = existingIds,
            sessionSeed = _sessionSeed.value,
            minShelves = 6
        ) { batch ->
            _extraShelves.value = (_extraShelves.value + batch).distinctBy { it.title }
        }
    }

    suspend fun loadMoreHomeShelves(batchSize: Int = 3) {
        if (_isLoadingMore.value) return
        _isLoadingMore.value = true
        try {
            val templates = shelfTemplates.ifEmpty { WorshipShelfTemplates.shuffled(_sessionSeed.value) }
            val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks }).map { it.id }.toMutableSet()
            val (shelves, nextCursor) = WorshipShelfLoader.fetchTemplateBatch(
                streamDataSource = streamDataSource,
                templates = templates,
                startCursor = shelfCursor,
                batchSize = batchSize,
                existingIds = existingIds,
                sessionSeed = _sessionSeed.value
            )
            shelfCursor = nextCursor
            if (shelves.isNotEmpty()) {
                _extraShelves.value = (_extraShelves.value + shelves).distinctBy { it.title }
            }
        } finally { _isLoadingMore.value = false }
    }

    fun getHomeFeed(selectedGenre: HomeGenre): HomeFeedContent {
        val online = _onlineTracks.value
        val local = _localTracks.value
        fun playable(list: List<WorshipTrack>) = list.filter { it.streamUrl.isNotBlank() || it.isLocal }
        fun filterGenre(list: List<WorshipTrack>): List<WorshipTrack> =
            if (selectedGenre == HomeGenre.FOR_YOU) list.sortedByDescending { preferenceStore.scoreTrack(it) }
            else list.filter { it.genre == selectedGenre }.ifEmpty { list }

        val filteredOnline = playable(filterGenre(online))
        val filteredLocal = playable(local)
        val combined = (filteredOnline + filteredLocal).distinctBy { it.id }
        val usedIds = mutableSetOf<String>()
        val spotlightPool = (filteredOnline.take(12) + filteredLocal.take(4)).distinctBy { it.id }
            .filter { it.id !in usedIds }
        val shuffledPool = spotlightPool.shuffled(Random(_sessionSeed.value + selectedGenre.ordinal))
        val spotlight = shuffledPool.firstOrNull()?.also { usedIds.add(it.id) }
        val quickPicks = (shuffledPool.drop(1) + combined.filter { it.id !in usedIds })
            .distinctBy { it.id }.filter { usedIds.add(it.id) }.take(4)
        val trending = filteredOnline.filter { usedIds.add(it.id) }
            .ifEmpty { combined.filter { usedIds.add(it.id) } }
            .take(12)
        val devotional = playable(online + local)
            .filter { (it.genre == HomeGenre.HYMNS || it.genre == HomeGenre.ACOUSTIC) && usedIds.add(it.id) }
            .ifEmpty { filteredLocal.filter { usedIds.add(it.id) } }
            .take(12)
        val shelves = _extraShelves.value.mapNotNull { shelf ->
            val uniqueTracks = shelf.tracks.filter { usedIds.add(it.id) }.take(12)
            if (uniqueTracks.size < 3) null else shelf.copy(tracks = uniqueTracks)
        }
        return HomeFeedContent(spotlight, quickPicks, trending, devotional, shelves)
    }

    suspend fun searchTracks(query: String, genre: HomeGenre? = null): List<WorshipTrack> {
        val q = query.trim()
        val remoteResults = if (q.isNotBlank()) streamDataSource.searchWorshipTracks(q, genre ?: HomeGenre.FOR_YOU)
        else { if (_onlineTracks.value.isEmpty()) refreshCatalog(genre ?: HomeGenre.FOR_YOU); emptyList() }
        val cached = (_onlineTracks.value + _localTracks.value).filter { it.streamUrl.isNotBlank() || it.isLocal }
        return (remoteResults + cached).distinctBy { it.id }.filter { track ->
            val matchesGenre = genre == null || genre == HomeGenre.FOR_YOU || track.genre == genre
            val matchesQuery = q.isBlank() || track.title.contains(q, true) || track.artist.contains(q, true) || track.subtitle.contains(q, true)
            matchesGenre && matchesQuery
        }
    }
}
