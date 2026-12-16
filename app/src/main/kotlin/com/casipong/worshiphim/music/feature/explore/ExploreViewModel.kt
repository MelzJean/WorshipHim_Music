package com.casipong.worshiphim.music.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.domain.model.ExploreCategory
import com.casipong.worshiphim.music.core.domain.model.ExplorePlaylistItem
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.ExploreRemoteDataSource
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val query: String = "",
    val searchResults: List<WorshipTrack> = emptyList(),
    val newReleases: List<WorshipTrack> = emptyList(),
    val trendingTop10: List<WorshipTrack> = emptyList(),
    val ministries: List<WorshipMinistry> = ExploreCatalogData.ministries,
    val curatedPlaylists: List<ExplorePlaylistItem> = emptyList(),
    val selectedMoodTitle: String? = null,
    val moodTracks: List<WorshipTrack> = emptyList(),
    val isMoodLoading: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class ExploreViewModel(
    private val catalogRepository: WorshipCatalogRepository,
    private val audioController: WorshipAudioController,
    private val streamDataSource: WorshipStreamDataSource,
    private val exploreRemoteDataSource: ExploreRemoteDataSource
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var moodJob: Job? = null

    init {
        refreshExploreFeed()
    }

    fun refreshExploreFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                coroutineScope {
                    val newReleasesDeferred = async {
                        val tagalog = streamDataSource.searchWorshipTracks("New Tagalog Christian worship 2025 2026", HomeGenre.CONTEMPORARY, limit = 8)
                        val global = streamDataSource.searchWorshipTracks("New worship songs 2026", HomeGenre.CONTEMPORARY, limit = 6)
                        (tagalog + global).distinctBy { it.id }.take(12)
                    }
                    val trendingDeferred = async {
                        val ph = streamDataSource.searchWorshipTracks("Top Christian worship songs Philippines", HomeGenre.ANTHEMS, limit = 8)
                        val global = streamDataSource.searchWorshipTracks("Trending worship songs", HomeGenre.ANTHEMS, limit = 6)
                        (ph + global).distinctBy { it.id }.take(10)
                    }
                    val playlistsDeferred = async {
                        exploreRemoteDataSource.searchWorshipPlaylists("Tagalog worship playlist", limit = 8)
                    }
                    val avatarsDeferred = async {
                        ExploreCatalogData.ministries.map { ministry ->
                            async {
                                val avatar = exploreRemoteDataSource.fetchMinistryAvatar(ministry.name)
                                    ?: streamDataSource.searchWorshipTracks("${ministry.name} worship", HomeGenre.CONTEMPORARY, limit = 1)
                                        .firstOrNull()?.artworkUrl.orEmpty()
                                if (avatar.isNotBlank()) ministry.copy(avatarUrl = avatar) else ministry
                            }
                        }.awaitAll()
                    }
                    val releases = newReleasesDeferred.await()
                    val trending = trendingDeferred.await()
                    val playlists = playlistsDeferred.await()
                    val ministries = avatarsDeferred.await()
                    _uiState.update {
                        it.copy(
                            newReleases = releases,
                            trendingTop10 = trending,
                            curatedPlaylists = playlists,
                            ministries = ministries,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Unable to load Explore feed"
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

    fun openMoodDrawer(category: ExploreCategory) {
        moodJob?.cancel()
        _uiState.update { it.copy(selectedMoodTitle = category.title, isMoodLoading = true, moodTracks = emptyList()) }
        moodJob = viewModelScope.launch {
            val tracks = runCatching {
                streamDataSource.searchWorshipTracks("${category.title} worship", category.targetGenre, limit = 10)
            }.getOrDefault(emptyList())
            _uiState.update { it.copy(moodTracks = tracks, isMoodLoading = false) }
        }
    }

    fun closeMoodDrawer() {
        moodJob?.cancel()
        _uiState.update { it.copy(selectedMoodTitle = null, moodTracks = emptyList(), isMoodLoading = false) }
    }

    fun playPlaylist(playlist: ExplorePlaylistItem) {
        viewModelScope.launch {
            val tracks = exploreRemoteDataSource.fetchPlaylistTracks(playlist.playlistUrl, limit = 15)
                .ifEmpty { streamDataSource.searchWorshipTracks(playlist.title, HomeGenre.FOR_YOU, limit = 12) }
            tracks.firstOrNull()?.let { first -> audioController.playTrack(first, tracks) }
        }
    }

    fun playTrack(track: WorshipTrack, queue: List<WorshipTrack> = emptyList()) {
        val cleanQueue = queue.ifEmpty { _uiState.value.searchResults }.distinctBy { it.id }
        audioController.playTrack(track, cleanQueue.ifEmpty { listOf(track) })
    }

    companion object {
        fun factory(
            catalogRepository: WorshipCatalogRepository,
            audioController: WorshipAudioController,
            streamDataSource: WorshipStreamDataSource = WorshipStreamDataSource(),
            exploreRemoteDataSource: ExploreRemoteDataSource = ExploreRemoteDataSource()
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ExploreViewModel(catalogRepository, audioController, streamDataSource, exploreRemoteDataSource) as T
        }
    }
}
