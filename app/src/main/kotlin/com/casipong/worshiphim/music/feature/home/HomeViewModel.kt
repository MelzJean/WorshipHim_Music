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
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val catalogRepository: WorshipCatalogRepository,
    private val audioController: WorshipAudioController
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        run {
            val feed = catalogRepository.getHomeFeed(HomeGenre.FOR_YOU)
            val hasData = feed.quickPicks.isNotEmpty() || feed.trending.isNotEmpty() || feed.devotionalHymns.isNotEmpty()
            HomeUiState(
                feed = feed,
                isLoading = !hasData && catalogRepository.isRefreshing.value,
                isLoadingMore = catalogRepository.isLoadingMore.value
            )
        }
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
            combine(dataFlow, statusFlow) { _, status -> status }
                .collect { (refreshing, loadingMore) ->
                    val genre = _uiState.value.selectedGenre
                    val feed = catalogRepository.getHomeFeed(genre)
                    val hasData = feed.quickPicks.isNotEmpty() || feed.trending.isNotEmpty() ||
                        feed.devotionalHymns.isNotEmpty() || feed.extraShelves.isNotEmpty()
                    _uiState.update {
                        it.copy(
                            feed = feed,
                            isLoading = refreshing && !hasData,
                            isLoadingMore = loadingMore
                        )
                    }
                }
        }
        val current = catalogRepository.getHomeFeed(HomeGenre.FOR_YOU)
        val hasAnyData = current.quickPicks.isNotEmpty() || current.trending.isNotEmpty() || current.devotionalHymns.isNotEmpty()
        if ((!hasAnyData || current.extraShelves.size < 6) && !catalogRepository.isRefreshing.value) {
            refresh(force = !hasAnyData)
        }
    }

    fun selectGenre(genre: HomeGenre) {
        val current = _uiState.value.selectedGenre
        if (genre == current && genre == HomeGenre.FOR_YOU) {
            rerollForYou()
            return
        }
        _uiState.update { it.copy(selectedGenre = genre, feed = catalogRepository.getHomeFeed(genre)) }
        if (genre != current) refresh()
    }

    fun rerollForYou() { refresh(force = true) }

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            if (force && _uiState.value.selectedGenre == HomeGenre.FOR_YOU) {
                catalogRepository.reshuffleSession()
                _uiState.update { it.copy(feed = catalogRepository.getHomeFeed(HomeGenre.FOR_YOU)) }
            }
            runCatching { catalogRepository.loadInitialHomeFeed(_uiState.value.selectedGenre, force) }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Unable to load online worship streams") }
                }
            _uiState.update { it.copy(feed = catalogRepository.getHomeFeed(it.selectedGenre)) }
        }
    }

    fun loadMoreShelves() {
        viewModelScope.launch {
            runCatching { catalogRepository.loadMoreHomeShelves(batchSize = 3) }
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
