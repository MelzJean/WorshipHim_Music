package com.casipong.worshiphim.music.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val selectedGenre: HomeGenre = HomeGenre.FOR_YOU,
    val feed: HomeFeedContent = HomeFeedContent(null, emptyList(), emptyList(), emptyList(), emptyList()),
    val isLoading: Boolean = false,
    val isBackgroundRefreshing: Boolean = false,
    val isManualRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val catalogRepository: WorshipCatalogRepository,
    private val audioController: WorshipAudioController
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            feed = catalogRepository.getHomeFeed(HomeGenre.FOR_YOU),
            isLoading = false,
            isBackgroundRefreshing = catalogRepository.isRefreshing.value,
            isLoadingMore = catalogRepository.isLoadingMore.value
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        val dataFlow = combine(
            catalogRepository.onlineTracks,
            catalogRepository.localTracks,
            catalogRepository.extraShelves
        ) { _, _, _ -> Unit }

        val statusFlow = combine(
            catalogRepository.isRefreshing,
            catalogRepository.isLoadingMore
        ) { refreshing, loadingMore -> refreshing to loadingMore }

        viewModelScope.launch {
            val cached = catalogRepository.loadCachedFeed(HomeGenre.FOR_YOU)
            if (cached != null && _uiState.value.selectedGenre == HomeGenre.FOR_YOU &&
                catalogRepository.onlineTracks.value.isEmpty()
            ) {
                catalogRepository.prefetchFeaturedTracks(cached)
                _uiState.update { it.copy(feed = cached, isLoading = false) }
            }
        }

        viewModelScope.launch {
            combine(dataFlow, statusFlow) { _, status -> status }
                .collect { (refreshing, loadingMore) ->
                    val genre = _uiState.value.selectedGenre
                    val feed = catalogRepository.getHomeFeed(genre)
                    catalogRepository.prefetchFeaturedTracks(feed)
                    _uiState.update {
                        it.copy(
                            feed = feed,
                            isLoading = false,
                            isBackgroundRefreshing = refreshing && !it.isManualRefreshing,
                            isManualRefreshing = refreshing && it.isManualRefreshing,
                            isLoadingMore = loadingMore
                        )
                    }
                }
        }
        if (!catalogRepository.isRefreshing.value) {
            refresh(force = false, manual = false)
        }
    }

    fun selectGenre(genre: HomeGenre) {
        val current = _uiState.value.selectedGenre
        if (genre == current && genre == HomeGenre.FOR_YOU) {
            rerollForYou()
            return
        }
        _uiState.update {
            it.copy(
                selectedGenre = genre,
                feed = catalogRepository.getHomeFeed(genre),
                isLoading = false
            )
        }
        if (genre != current) {
            viewModelScope.launch {
                val cached = catalogRepository.loadCachedFeed(genre)
                if (cached != null && _uiState.value.selectedGenre == genre &&
                    catalogRepository.onlineTracks.value.isEmpty()
                ) {
                    catalogRepository.prefetchFeaturedTracks(cached)
                    _uiState.update { it.copy(feed = cached) }
                }
            }
            refresh(force = false, manual = false)
        }
    }

    fun rerollForYou() { refresh(force = true, manual = true) }

    fun refresh(force: Boolean = false, manual: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    isManualRefreshing = manual,
                    isBackgroundRefreshing = !manual
                )
            }
            if (force && _uiState.value.selectedGenre == HomeGenre.FOR_YOU) {
                catalogRepository.reshuffleSession()
                _uiState.update { it.copy(feed = catalogRepository.getHomeFeed(HomeGenre.FOR_YOU)) }
            }
            runCatching { catalogRepository.loadInitialHomeFeed(_uiState.value.selectedGenre, force) }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Unable to load online worship streams") }
                }
            _uiState.update {
                it.copy(
                    feed = catalogRepository.getHomeFeed(it.selectedGenre),
                    isManualRefreshing = false,
                    isBackgroundRefreshing = false
                )
            }
        }
    }

    fun loadMoreShelves() {
        viewModelScope.launch {
            runCatching {
                catalogRepository.loadMoreHomeShelves(
                    batchSize = 3,
                    genre = _uiState.value.selectedGenre
                )
            }
        }
    }

    fun playTrack(track: WorshipTrack) {
        val feed = _uiState.value.feed
        val spotlightList = feed.spotlight?.let { listOf(it) } ?: emptyList()
        val shelfTracks = feed.extraShelves.flatMap { it.tracks }
        val queue = (spotlightList + feed.quickPicks + feed.trending + feed.devotionalHymns + shelfTracks)
            .distinctBy { it.id }
        audioController.playTrack(track, queue)
    }

    companion object {
        fun factory(
            catalogRepository: WorshipCatalogRepository,
            audioController: WorshipAudioController
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(catalogRepository, audioController) as T
        }
    }
}
