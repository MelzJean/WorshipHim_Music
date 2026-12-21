package com.casipong.worshiphim.music.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.NetworkQualityResolver
import com.casipong.worshiphim.music.core.data.BundledWorshipSeed
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.SearchFilter
import com.casipong.worshiphim.music.core.domain.model.SearchSongMatch
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.MultiSourceSearchSession
import com.casipong.worshiphim.music.core.network.WorshipSearchFilter
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.TOP,
    val matchedSongs: List<SearchSongMatch> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMoreResults: Boolean = false
)

class SearchViewModel(
    private val streamDataSource: WorshipStreamDataSource,
    private val catalogRepository: WorshipCatalogRepository,
    private val preferenceStore: WorshipPreferenceStore,
    private val networkQualityResolver: NetworkQualityResolver? = null,
    private val savedTrackDao: SavedTrackDao? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    @Volatile private var offlineTracks: List<WorshipTrack> = emptyList()
    @Volatile private var offlineIds: Set<String> = emptySet()

    init {
        _uiState.update { it.copy(recentSearches = preferenceStore.recentSearchQueries()) }
        savedTrackDao?.let { dao ->
            viewModelScope.launch {
                dao.observeOfflineDownloads().collectLatest { list ->
                    offlineTracks = list.map { it.toDomain() }
                    offlineIds = list.map { it.id }.toSet()
                }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        searchJob?.cancel()
        loadMoreJob?.cancel()

        val q = newQuery.trim()
        if (q.isBlank()) {
            _uiState.update {
                it.copy(
                    matchedSongs = emptyList(),
                    isSearching = false,
                    isLoadingMore = false,
                    hasMoreResults = false
                )
            }
            return
        }

        val offline = networkQualityResolver?.isOffline() == true
        val instantMatches = findInstantSuggestions(q, offline)
        _uiState.update {
            it.copy(
                matchedSongs = instantMatches.map(::toSongMatch),
                isSearching = !offline,
                isLoadingMore = false,
                hasMoreResults = false
            )
        }
        if (offline) {
            preferenceStore.recordSearchQuery(q)
            _uiState.update { it.copy(recentSearches = preferenceStore.recentSearchQueries()) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            preferenceStore.recordSearchQuery(q)
            _uiState.update { it.copy(recentSearches = preferenceStore.recentSearchQueries()) }

            val paged = runCatching { streamDataSource.searchTracksPaged(q) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
            val combined = MultiSourceSearchSession.deduplicateUserSearch(paged?.tracks.orEmpty() + instantMatches)
                .filter { it.hasCoverPhoto }
            streamDataSource.prefetchTracks(combined.take(3))
            _uiState.update {
                it.copy(
                    matchedSongs = combined.map(::toSongMatch),
                    isSearching = false,
                    hasMoreResults = paged?.hasMore == true
                )
            }
        }
    }

    private fun findInstantSuggestions(query: String, offlineOnly: Boolean = false): List<WorshipTrack> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val pool = if (offlineOnly) {
            (offlineTracks + catalogRepository.localTracks.value).distinctBy { it.id }
        } else {
            (catalogRepository.onlineTracks.value +
                catalogRepository.extraShelves.value.flatMap { it.tracks } +
                catalogRepository.localTracks.value +
                offlineTracks +
                BundledWorshipSeed.tracks)
                .distinctBy { it.id }
        }
        return pool.filter { track ->
            if (!track.hasCoverPhoto) return@filter false
            if (offlineOnly && !track.isLocal && track.id !in offlineIds) return@filter false
            val hay = "${track.title} ${track.artist} ${track.subtitle}".lowercase()
            val matchesAll = tokens.all { hay.contains(it) }
            if (!matchesAll) return@filter false
            track.isLocal || WorshipSearchFilter.isAllowedInUserSearch(
                title = track.title,
                artist = track.artist,
                durationSeconds = (track.durationMs / 1000L).coerceAtLeast(60L),
                searchQuery = query
            )
        }.sortedByDescending { track ->
            val titleLower = track.title.lowercase()
            when {
                titleLower.startsWith(query.lowercase()) -> 3
                titleLower.contains(query.lowercase()) -> 2
                else -> 1
            }
        }.take(20)
    }

    fun onFilterSelected(filter: SearchFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun removeSearchHistory(query: String) {
        preferenceStore.removeSearchQuery(query)
        _uiState.update { it.copy(recentSearches = preferenceStore.recentSearchQueries()) }
    }

    fun clearSearchHistory() {
        preferenceStore.clearSearchHistory()
        _uiState.update { it.copy(recentSearches = emptyList()) }
    }

    fun loadMoreResults() {
        val state = _uiState.value
        val q = state.query.trim()
        if (q.isBlank() || state.isSearching || state.isLoadingMore || !state.hasMoreResults) return

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val nextPage = runCatching { streamDataSource.loadMoreSearchTracks(q) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
            _uiState.update { current ->
                if (current.query.trim() != q) return@update current
                if (nextPage == null) return@update current.copy(isLoadingMore = false, hasMoreResults = false)
                val existingTracks = current.matchedSongs.map { it.track }
                val merged = MultiSourceSearchSession.deduplicateUserSearch(existingTracks + nextPage.tracks)
                    .filter { it.hasCoverPhoto }
                current.copy(
                    matchedSongs = merged.map(::toSongMatch),
                    isLoadingMore = false,
                    hasMoreResults = nextPage.hasMore
                )
            }
        }
    }

    private fun toSongMatch(track: WorshipTrack): SearchSongMatch = SearchSongMatch(
        track = track,
        durationLabel = if (track.isLiveRadio) "LIVE" else formatDuration(track.durationMs)
    )

    private fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "--:--"
        val totalSec = ms / 1000L
        return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 180L

        fun factory(
            streamDataSource: WorshipStreamDataSource,
            catalogRepository: WorshipCatalogRepository,
            preferenceStore: WorshipPreferenceStore,
            networkQualityResolver: NetworkQualityResolver? = null,
            savedTrackDao: SavedTrackDao? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SearchViewModel(streamDataSource, catalogRepository, preferenceStore, networkQualityResolver, savedTrackDao) as T
        }
    }
}
