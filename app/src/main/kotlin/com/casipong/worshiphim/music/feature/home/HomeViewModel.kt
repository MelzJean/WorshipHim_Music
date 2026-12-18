package com.casipong.worshiphim.music.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val selectedGenre: HomeGenre = HomeGenre.FOR_YOU,
    val feed: HomeFeedContent = HomeFeedContent(null, emptyList(), emptyList(), emptyList(), emptyList()),
    val isInitialLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val isBackgroundRefreshing: Boolean = false,
    val isManualRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

private fun HomeFeedContent.hasAnyContent(): Boolean =
    spotlight != null ||
        quickPicks.isNotEmpty() ||
        trending.isNotEmpty() ||
        devotionalHymns.isNotEmpty() ||
        extraShelves.isNotEmpty()

class HomeViewModel(
    private val catalogRepository: WorshipCatalogRepository,
    private val audioController: WorshipAudioController
) : ViewModel() {

    private val initialFeed = catalogRepository.getHomeFeed(HomeGenre.FOR_YOU)
    private val _uiState = MutableStateFlow(
        HomeUiState(
            feed = initialFeed,
            isInitialLoaded = initialFeed.hasAnyContent(),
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
                ?.takeIf { it.spotlight != null && it.hasAnyContent() }
            if (cached != null && _uiState.value.selectedGenre == HomeGenre.FOR_YOU &&
                !catalogRepository.hasLiveTracksFor(HomeGenre.FOR_YOU)
            ) {
                catalogRepository.prefetchFeaturedTracks(cached)
                _uiState.update { it.copy(feed = cached, isInitialLoaded = true, isLoading = false) }
            }
            when {
                cached != null && catalogRepository.hasFreshCache(HomeGenre.FOR_YOU) -> Unit
                cached != null && cached.quickPicks.size >= 6 ->
                    catalogRepository.refreshCacheSilently(HomeGenre.FOR_YOU)
                !catalogRepository.isRefreshing.value ->
                    refresh(force = false, manual = false)
            }
        }

        viewModelScope.launch {
            combine(dataFlow, statusFlow) { _, status -> status }
                .collect { (refreshing, loadingMore) ->
                    val genre = _uiState.value.selectedGenre
                    val feed = withContext(Dispatchers.Default) {
                        catalogRepository.getHomeFeed(genre).also {
                            catalogRepository.prefetchFeaturedTracks(it)
                        }
                    }
                    _uiState.update {
                        it.copy(
                            feed = feed,
                            isInitialLoaded = it.isInitialLoaded || feed.hasAnyContent(),
                            isLoading = false,
                            isBackgroundRefreshing = refreshing && !it.isManualRefreshing,
                            isManualRefreshing = refreshing && it.isManualRefreshing,
                            isLoadingMore = loadingMore
                        )
                    }
                }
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
                    ?.takeIf { it.spotlight != null && it.hasAnyContent() }
                if (cached != null && _uiState.value.selectedGenre == genre &&
                    !catalogRepository.hasLiveTracksFor(genre)
                ) {
                    catalogRepository.prefetchFeaturedTracks(cached)
                    _uiState.update { it.copy(feed = cached, isInitialLoaded = true, isLoading = false) }
                }
                when {
                    cached != null && catalogRepository.hasFreshCache(genre) -> Unit
                    cached != null ->
                        catalogRepository.refreshCacheSilently(genre)
                    else ->
                        refresh(force = false, manual = false)
                }
            }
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
            val refreshedFeed = withContext(Dispatchers.Default) {
                catalogRepository.getHomeFeed(_uiState.value.selectedGenre)
            }
            _uiState.update {
                it.copy(
                    feed = refreshedFeed,
                    isInitialLoaded = true,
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
