package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import com.casipong.worshiphim.music.feature.home.HomeCatalogData
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WorshipCatalogRepository(
    private val streamDataSource: WorshipStreamDataSource,
    private val localScanner: LocalAudioScanner,
    private val preferenceStore: WorshipPreferenceStore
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

    private var shelfCursor = 0

    suspend fun refreshCatalog(genre: HomeGenre = HomeGenre.FOR_YOU) {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        try {
            coroutineScope {
                launch {
                    val local = runCatching { localScanner.scanDeviceAudio() }.getOrDefault(emptyList())
                    if (local.isNotEmpty()) _localTracks.value = local
                }
                launch {
                    val customQueries = if (genre == HomeGenre.FOR_YOU) preferenceStore.personalizedQueries() else null
                    val tracks = runCatching {
                        streamDataSource.getFeaturedWorshipTracks(genre, customQueries)
                    }.getOrDefault(emptyList())
                    if (tracks.isNotEmpty()) _onlineTracks.value = tracks
                }
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    suspend fun loadMoreHomeShelves(batchSize: Int = 3) {
        if (_isLoadingMore.value) return
        _isLoadingMore.value = true
        try {
            val templates = WorshipShelfTemplates.all
            val startIndex = shelfCursor % templates.size
            val loopCount = shelfCursor / templates.size
            val isPaginating = loopCount > 0
            
            val batch = mutableListOf<WorshipShelfTemplate>()
            var currentIndex = startIndex
            repeat(batchSize) {
                batch.add(templates[currentIndex % templates.size])
                currentIndex++
            }
            shelfCursor += batchSize

            val existingIds = (_onlineTracks.value + _extraShelves.value.flatMap { it.tracks })
                .map { it.id }.toMutableSet()
            val newShelves = coroutineScope {
                batch.map { template ->
                    async {
                        val tracks = runCatching {
                            streamDataSource.searchWorshipTracks(
                                query = template.query, 
                                genre = template.genre, 
                                limit = 10,
                                loadMore = isPaginating
                            )
                        }.getOrDefault(emptyList())
                        template to tracks
                    }
                }.awaitAll()
            }.mapNotNull { (template, tracks) ->
                val unique = tracks.filter { existingIds.add(it.id) }
                if (unique.isEmpty()) null
                else WorshipShelf(
                    id = "shelf-${template.id}-${System.currentTimeMillis()}",
                    title = template.title,
                    genre = template.genre,
                    tracks = unique
                )
            }
            if (newShelves.isNotEmpty()) {
                _extraShelves.value = _extraShelves.value + newShelves
            }
        } finally {
            _isLoadingMore.value = false
        }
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
        val spotlight = (filteredOnline.firstOrNull() ?: filteredLocal.firstOrNull())
            ?.also { usedIds.add(it.id) } ?: HomeCatalogData.spotlightTrack

        val quickPicks = combined.filter { usedIds.add(it.id) }.take(4)
        val trending = filteredOnline.filter { usedIds.add(it.id) }.ifEmpty {
            combined.filter { usedIds.add(it.id) }
        }
        val devotional = playable(online + local)
            .filter { (it.genre == HomeGenre.HYMNS || it.genre == HomeGenre.ACOUSTIC) && usedIds.add(it.id) }
            .ifEmpty { filteredLocal.filter { usedIds.add(it.id) } }

        val shelves = _extraShelves.value.mapNotNull { shelf ->
            val uniqueTracks = shelf.tracks.filter { usedIds.add(it.id) }
            if (uniqueTracks.isEmpty()) null else shelf.copy(tracks = uniqueTracks)
        }

        return HomeFeedContent(
            spotlight = spotlight,
            quickPicks = quickPicks,
            trending = trending,
            devotionalHymns = devotional,
            extraShelves = shelves
        )
    }

    suspend fun searchTracks(query: String, genre: HomeGenre? = null): List<WorshipTrack> {
        val q = query.trim()
        val remoteResults = if (q.isNotBlank()) {
            streamDataSource.searchWorshipTracks(q, genre ?: HomeGenre.FOR_YOU)
        } else {
            if (_onlineTracks.value.isEmpty()) {
                refreshCatalog(genre ?: HomeGenre.FOR_YOU)
            }
            emptyList()
        }
        val cached = (_onlineTracks.value + _localTracks.value)
            .filter { it.streamUrl.isNotBlank() || it.isLocal }
        val pool = (remoteResults + cached).distinctBy { it.id }
        return pool.filter { track ->
            val matchesGenre = genre == null || genre == HomeGenre.FOR_YOU || track.genre == genre
            val matchesQuery = q.isBlank() ||
                track.title.contains(q, ignoreCase = true) ||
                track.artist.contains(q, ignoreCase = true) ||
                track.subtitle.contains(q, ignoreCase = true)
            matchesGenre && matchesQuery
        }
    }
}
