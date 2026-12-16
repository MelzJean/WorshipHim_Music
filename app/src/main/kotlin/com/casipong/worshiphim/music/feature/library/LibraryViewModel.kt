package com.casipong.worshiphim.music.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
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
import java.util.Calendar

data class LibraryUiState(
    val likedTracks: List<WorshipTrack> = emptyList(),
    val offlineDownloads: List<WorshipTrack> = emptyList(),
    val recentlyPlayed: List<WorshipTrack> = emptyList(),
    val customPlaylists: List<PlaylistWithTracks> = emptyList(),
    val totalDownloadedBytes: Long = 0L,
    val monthlyListenedMs: Long = 0L
)

class LibraryViewModel(
    private val savedTrackDao: SavedTrackDao,
    private val playlistDao: PlaylistDao,
    private val playbackHistoryDao: PlaybackHistoryDao,
    private val downloadManager: WorshipDownloadManager,
    private val audioController: WorshipAudioController,
    private val musicRepository: com.casipong.worshiphim.music.core.data.WorshipMusicRepository
) : ViewModel() {

    private val monthKey = currentMonthKey()

    val uiState: StateFlow<LibraryUiState> = combine(
        savedTrackDao.observeFavorites(),
        savedTrackDao.observeOfflineDownloads(),
        savedTrackDao.observeRecentlyPlayed(),
        playlistDao.observePlaylistsWithTracks(),
        savedTrackDao.observeTotalDownloadedBytes(),
        playbackHistoryDao.observeByMonth(monthKey)
    ) { values ->
        val liked = values[0] as List<com.casipong.worshiphim.music.core.data.local.SavedTrackEntity>
        val offline = values[1] as List<com.casipong.worshiphim.music.core.data.local.SavedTrackEntity>
        val recent = values[2] as List<com.casipong.worshiphim.music.core.data.local.SavedTrackEntity>
        val playlists = values[3] as List<PlaylistWithTracks>
        val bytes = values[4] as Long
        val month = values[5] as List<com.casipong.worshiphim.music.core.data.local.PlaybackHistoryEntity>
        LibraryUiState(
            likedTracks = liked.map { it.toDomain() },
            offlineDownloads = offline.map { it.toDomain() },
            recentlyPlayed = recent.map { it.toDomain() },
            customPlaylists = playlists,
            totalDownloadedBytes = bytes,
            monthlyListenedMs = month.sumOf { it.totalListenedMs }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), LibraryUiState())

    fun playTrack(track: WorshipTrack, queue: List<WorshipTrack>) { audioController.playTrack(track, queue.ifEmpty { listOf(track) }) }
    fun deleteDownload(trackId: String) { viewModelScope.launch { downloadManager.deleteDownload(trackId) } }
    fun toggleFavorite(track: WorshipTrack) { viewModelScope.launch { musicRepository.toggleFavorite(track) } }
    fun createPlaylist(name: String, description: String) {
        val clean = name.trim().ifBlank { return }
        viewModelScope.launch {
            playlistDao.upsertPlaylist(PlaylistEntity(id = "pl-${System.currentTimeMillis()}", name = clean, description = description.trim()))
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch { playlistDao.removeTrackFromPlaylist(playlistId, trackId) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { playlistDao.deletePlaylist(playlistId) }
    }

    companion object {
        fun factory(
            savedTrackDao: SavedTrackDao,
            playlistDao: PlaylistDao,
            playbackHistoryDao: PlaybackHistoryDao,
            downloadManager: WorshipDownloadManager,
            audioController: WorshipAudioController,
            musicRepository: com.casipong.worshiphim.music.core.data.WorshipMusicRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LibraryViewModel(savedTrackDao, playlistDao, playbackHistoryDao, downloadManager, audioController, musicRepository) as T
        }

        fun currentMonthKey(): String {
            val cal = Calendar.getInstance()
            return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }
    }
}
