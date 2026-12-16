package com.casipong.worshiphim.music.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.domain.model.SearchFilter
import com.casipong.worshiphim.music.core.domain.model.SearchSongMatch
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.MultiSourceSearchSession
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.TOP,
    val matchedSongs: List<SearchSongMatch> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMoreResults: Boolean = false
)

class SearchViewModel(
    private val streamDataSource: WorshipStreamDataSource,
    private val catalogRepository: WorshipCatalogRepository,
    private val preferenceStore: WorshipPreferenceStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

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

        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, isLoadingMore = false) }
            delay(SEARCH_DEBOUNCE_MS)
            preferenceStore.recordSearchQuery(q)

            val paged = streamDataSource.searchTracksPaged(q)
            val localMatches = catalogRepository.localTracks.value.filter { track ->
                track.title.contains(q, ignoreCase = true) ||
                    track.artist.contains(q, ignoreCase = true)
            }
            val combined = MultiSourceSearchSession.deduplicateUserSearch(paged.tracks + localMatches)
            _uiState.update {
                it.copy(
                    matchedSongs = combined.map(::toSongMatch),
                    isSearching = false,
                    hasMoreResults = paged.hasMore
                )
            }
        }
    }

    fun onFilterSelected(filter: SearchFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun loadMoreResults() {
        val state = _uiState.value
        val q = state.query.trim()
        if (q.isBlank() || state.isSearching || state.isLoadingMore || !state.hasMoreResults) return

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val nextPage = streamDataSource.loadMoreSearchTracks(q)
            _uiState.update { current ->
                if (current.query.trim() != q) return@update current
                val existingTracks = current.matchedSongs.map { it.track }
                val merged = MultiSourceSearchSession.deduplicateUserSearch(existingTracks + nextPage.tracks)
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
        private const val SEARCH_DEBOUNCE_MS = 350L

        fun factory(
            streamDataSource: WorshipStreamDataSource,
            catalogRepository: WorshipCatalogRepository,
            preferenceStore: WorshipPreferenceStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SearchViewModel(streamDataSource, catalogRepository, preferenceStore) as T
        }
    }
}
