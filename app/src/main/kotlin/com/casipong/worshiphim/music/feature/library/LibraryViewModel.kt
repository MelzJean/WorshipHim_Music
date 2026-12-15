package com.casipong.worshiphim.music.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.PlaylistDao
import com.casipong.worshiphim.music.core.data.local.PlaylistEntity
import com.casipong.worshiphim.music.core.data.local.PlaylistWithTracks
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val likedTracks: List<WorshipTrack> = emptyList(),
    val offlineDownloads: List<WorshipTrack> = emptyList(),
    val recentlyPlayed: List<WorshipTrack> = emptyList(),
    val customPlaylists: List<PlaylistWithTracks> = emptyList()
)

class LibraryViewModel(
    private val savedTrackDao: SavedTrackDao,
    private val playlistDao: PlaylistDao,
    private val downloadManager: WorshipDownloadManager,
    private val audioController: WorshipAudioController
) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        savedTrackDao.observeFavorites(),
        savedTrackDao.observeOfflineDownloads(),
        savedTrackDao.observeRecentlyPlayed(),
        playlistDao.observePlaylistsWithTracks()
    ) { liked, offline, recent, playlists ->
        LibraryUiState(
            likedTracks = liked.map { it.toDomain() },
            offlineDownloads = offline.map { it.toDomain() },
            recentlyPlayed = recent.map { it.toDomain() },
            customPlaylists = playlists
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState()
    )

    fun playTrack(track: WorshipTrack, queue: List<WorshipTrack>) {
        audioController.playTrack(track, queue.ifEmpty { listOf(track) })
    }

    fun deleteDownload(trackId: String) {
        viewModelScope.launch { downloadManager.deleteDownload(trackId) }
    }

    fun createPlaylist(name: String, description: String) {
        val clean = name.trim().ifBlank { return }
        viewModelScope.launch {
            playlistDao.upsertPlaylist(
                PlaylistEntity(
                    id = "pl-${System.currentTimeMillis()}",
                    name = clean,
                    description = description.trim()
                )
            )
        }
    }

    companion object {
        fun factory(
            savedTrackDao: SavedTrackDao,
            playlistDao: PlaylistDao,
            downloadManager: WorshipDownloadManager,
            audioController: WorshipAudioController
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LibraryViewModel(savedTrackDao, playlistDao, downloadManager, audioController) as T
        }
    }
}
