package com.casipong.worshiphim.music.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.BundledWorshipSeed
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.domain.model.ExploreCategory
import com.casipong.worshiphim.music.core.domain.model.ExplorePlaylistItem
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.ExploreRemoteDataSource
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import com.casipong.worshiphim.music.feature.library.LibraryCatalogData
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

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
    private var refreshJob: Job? = null

    init {
        seedInstantExploreFeed()
        refreshExploreFeed(userInitiated = false)
    }

    private fun seedInstantExploreFeed() {
        val online = catalogRepository.onlineTracks.value
        val shelfTracks = catalogRepository.extraShelves.value.flatMap { it.tracks }
        val pool = (online + shelfTracks + BundledWorshipSeed.tracks).distinctBy { it.id }
        val seededReleases = pool.take(12)
        val seededTrending = (online.drop(12) + BundledWorshipSeed.tracks.reversed()).distinctBy { it.id }.take(10)
        val seededMinistries = ExploreCatalogData.ministries.map { m ->
            val art = pool.firstOrNull { it.artist.contains(m.name, ignoreCase = true) && it.artworkUrl.isNotBlank() }?.artworkUrl
            if (!art.isNullOrBlank()) m.copy(avatarUrl = art) else m
        }
        val seededPlaylists = LibraryCatalogData.savedPlaylists.map { item ->
            ExplorePlaylistItem(
                id = "seed-${item.id}",
                title = item.title,
                curator = item.subtitle.substringBefore("•").trim().ifBlank { "WorshipHim Music" },
                trackCount = 8L,
                artworkUrl = item.artworkUrl.ifBlank { pool.firstOrNull()?.artworkUrl.orEmpty() },
                playlistUrl = item.id
            )
        }
        _uiState.update {
            it.copy(
                newReleases = it.newReleases.ifEmpty { seededReleases },
                trendingTop10 = it.trendingTop10.ifEmpty { seededTrending },
                curatedPlaylists = it.curatedPlaylists.ifEmpty { seededPlaylists },
                ministries = seededMinistries,
                isLoading = false
            )
        }
    }

    fun refreshExploreFeed(userInitiated: Boolean = true) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (userInitiated) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                coroutineScope {
                    val releasesJob = launch {
                        val releases = withTimeoutOrNull(6_000L) {
                            val t = async { streamDataSource.searchWorshipTracks("New Tagalog Christian worship 2025 2026", HomeGenre.CONTEMPORARY, limit = 8) }
                            val g = async { streamDataSource.searchWorshipTracks("New worship songs 2026", HomeGenre.CONTEMPORARY, limit = 6) }
                            (t.await() + g.await()).distinctBy { it.id }.take(12)
                        }.orEmpty()
                        if (releases.isNotEmpty()) {
                            _uiState.update { it.copy(newReleases = releases) }
                            audioController.prefetchTracks(releases.take(4))
                        }
                    }
                    val trendingJob = launch {
                        val trending = withTimeoutOrNull(6_000L) {
                            val ph = async { streamDataSource.searchWorshipTracks("Top Christian worship songs Philippines", HomeGenre.ANTHEMS, limit = 8) }
                            val g = async { streamDataSource.searchWorshipTracks("Trending worship songs", HomeGenre.ANTHEMS, limit = 6) }
                            (ph.await() + g.await()).distinctBy { it.id }.take(10)
                        }.orEmpty()
                        if (trending.isNotEmpty()) {
                            _uiState.update { it.copy(trendingTop10 = trending) }
                            audioController.prefetchTracks(trending.take(4))
                        }
                    }
                    val playlistsJob = launch {
                        val playlists = withTimeoutOrNull(6_000L) {
                            exploreRemoteDataSource.searchWorshipPlaylists("Tagalog worship playlist", limit = 8)
                        }.orEmpty()
                        if (playlists.isNotEmpty()) _uiState.update { it.copy(curatedPlaylists = playlists) }
                    }
                    val avatarsJob = launch {
                        val sem = Semaphore(4)
                        val updated = ExploreCatalogData.ministries.map { ministry ->
                            async {
                                sem.withPermit {
                                    val avatar = withTimeoutOrNull(4_000L) {
                                        exploreRemoteDataSource.fetchMinistryAvatar(ministry.name)
                                    }.orEmpty()
                                    if (avatar.isNotBlank()) ministry.copy(avatarUrl = avatar) else ministry
                                }
                            }
                        }.awaitAll()
                        _uiState.update { current ->
                            val merged = current.ministries.mapIndexed { idx, old ->
                                val fresh = updated.getOrNull(idx)
                                if (fresh != null && fresh.avatarUrl.isNotBlank()) fresh else old
                            }
                            current.copy(ministries = merged)
                        }
                    }
                    releasesJob.join(); trendingJob.join(); playlistsJob.join()
                    if (userInitiated) _uiState.update { it.copy(isLoading = false, errorMessage = null) }
                    avatarsJob.join()
                }
            }.onFailure { err ->
                if (userInitiated) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Unable to load Explore feed") }
                }
            }
            _uiState.update { it.copy(isLoading = false) }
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
        val seedFeed = BundledWorshipSeed.feedForGenre(category.targetGenre)
        val localPool = (catalogRepository.onlineTracks.value.filter { it.genre == category.targetGenre } +
            seedFeed.quickPicks + seedFeed.trending).distinctBy { it.id }.take(10)
        _uiState.update { it.copy(selectedMoodTitle = category.title, isMoodLoading = true, moodTracks = localPool) }
        moodJob = viewModelScope.launch {
            val tracks = withTimeoutOrNull(5_000L) {
                runCatching { streamDataSource.searchWorshipTracks("${category.title} worship", category.targetGenre, limit = 10) }.getOrDefault(emptyList())
            }.orEmpty()
            _uiState.update { it.copy(moodTracks = tracks.ifEmpty { it.moodTracks }, isMoodLoading = false) }
        }
    }

    fun closeMoodDrawer() {
        moodJob?.cancel()
        _uiState.update { it.copy(selectedMoodTitle = null, moodTracks = emptyList(), isMoodLoading = false) }
    }

    fun openPlaylist(playlist: ExplorePlaylistItem, onReady: (PlaylistDetailData) -> Unit) {
        if (playlist.id.startsWith("seed-")) {
            val item = LibraryCatalogData.savedPlaylists.firstOrNull { it.id == playlist.playlistUrl }
            if (item != null) { onReady(PlaylistCatalogData.forPlaylist(item)); return }
        }
        viewModelScope.launch {
            val tracks = withTimeoutOrNull(6_000L) {
                exploreRemoteDataSource.fetchPlaylistTracks(playlist.playlistUrl, limit = 15)
                    .ifEmpty { streamDataSource.searchWorshipTracks(playlist.title, HomeGenre.FOR_YOU, limit = 12) }
            }.orEmpty().ifEmpty { BundledWorshipSeed.tracks.take(10) }
            onReady(PlaylistCatalogData.forShelf(playlist.title, tracks))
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
