package com.casipong.worshiphim.music.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val query: String = "",
    val searchResults: List<WorshipTrack> = emptyList(),
    val liveStations: List<WorshipTrack> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class ExploreViewModel(
    private val catalogRepository: WorshipCatalogRepository,
    private val audioController: WorshipAudioController
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        refreshStations()
    }

    fun refreshStations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { catalogRepository.refreshCatalog() }
                .onSuccess {
                    val stations = catalogRepository.liveRadio.value
                    _uiState.update {
                        it.copy(
                            liveStations = stations,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to reach radio directory"
                        )
                    }
                }
        }
    }

    fun onQueryChange(query: String, genre: HomeGenre? = null) {
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(250L)
            val results = catalogRepository.searchTracks(query, genre)
            _uiState.update { it.copy(searchResults = results) }
        }
    }

    fun playTrack(track: WorshipTrack) {
        val queue = (_uiState.value.searchResults + _uiState.value.liveStations).distinctBy { it.id }
        audioController.playTrack(track, queue.ifEmpty { listOf(track) })
    }

    companion object {
        fun factory(
            catalogRepository: WorshipCatalogRepository,
            audioController: WorshipAudioController
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ExploreViewModel(catalogRepository, audioController) as T
        }
    }
}
