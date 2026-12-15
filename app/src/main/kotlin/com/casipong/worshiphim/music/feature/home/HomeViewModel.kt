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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val selectedGenre: HomeGenre = HomeGenre.FOR_YOU,
    val feed: HomeFeedContent = HomeCatalogData.feedForGenre(HomeGenre.FOR_YOU),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val catalogRepository: WorshipCatalogRepository,
    private val audioController: WorshipAudioController
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun selectGenre(genre: HomeGenre) {
        _uiState.update {
            it.copy(selectedGenre = genre, feed = catalogRepository.getHomeFeed(genre))
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { catalogRepository.refreshCatalog() }
                .onSuccess {
                    val genre = _uiState.value.selectedGenre
                    _uiState.update {
                        it.copy(
                            feed = catalogRepository.getHomeFeed(genre),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to load online worship streams"
                        )
                    }
                }
        }
    }

    fun playTrack(track: WorshipTrack) {
        val feed = _uiState.value.feed
        val queue = (listOf(feed.spotlight) + feed.quickPicks + feed.trending + feed.liveRadio + feed.devotionalHymns)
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
