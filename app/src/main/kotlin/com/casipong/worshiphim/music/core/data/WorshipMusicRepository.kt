package com.casipong.worshiphim.music.core.data

import android.content.Context
import com.casipong.worshiphim.music.core.data.local.LikedSongsDeviceBackup
import com.casipong.worshiphim.music.core.data.local.PlaylistEntity
import com.casipong.worshiphim.music.core.data.local.PlaylistTrackCrossRef
import com.casipong.worshiphim.music.core.data.local.PlaylistWithTracks
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.data.local.WorshipDatabase
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.JamendoDataSource
import com.casipong.worshiphim.music.core.network.RadioBrowserDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class WorshipMusicRepository(
    private val context: Context,
    private val database: WorshipDatabase,
    private val radioBrowser: RadioBrowserDataSource,
    private val jamendo: JamendoDataSource,
    private val localScanner: LocalAudioScanner
) {
    private val savedTrackDao = database.savedTrackDao()
    private val playlistDao = database.playlistDao()

    private val _liveRadioStations = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val liveRadioStations: StateFlow<List<WorshipTrack>> = _liveRadioStations.asStateFlow()

    private val _jamendoTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val jamendoTracks: StateFlow<List<WorshipTrack>> = _jamendoTracks.asStateFlow()

    private val _localTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val localTracks: StateFlow<List<WorshipTrack>> = _localTracks.asStateFlow()
    @Volatile private var lastScannedSignature: String? = null

    val totalDownloadedBytes: Flow<Long> = savedTrackDao.observeTotalDownloadedBytes()

    val favoriteTracks: Flow<List<WorshipTrack>> = savedTrackDao.observeFavorites()
        .map { list -> list.map { it.toDomain() } }

    val offlineTracks: Flow<List<WorshipTrack>> = savedTrackDao.observeOfflineDownloads()
        .map { list -> list.map { it.toDomain() } }

    val recentlyPlayedTracks: Flow<List<WorshipTrack>> = savedTrackDao.observeRecentlyPlayed()
        .map { list -> list.map { it.toDomain() } }

    val playlistsWithTracks: Flow<List<PlaylistWithTracks>> = playlistDao.observePlaylistsWithTracks()

    suspend fun refreshOnlineCatalog() {
        val radio = radioBrowser.fetchLiveStations()
        if (radio.isNotEmpty()) _liveRadioStations.value = radio
        val jamendoList = jamendo.fetchChristianTracks()
        if (jamendoList.isNotEmpty()) _jamendoTracks.value = jamendoList
    }

    fun hasScannedConfig(folderPath: String, folderUri: String?, hideShortUnder60s: Boolean): Boolean =
        lastScannedSignature == "${folderPath.trim()}|${folderUri.orEmpty()}|$hideShortUnder60s"

    suspend fun scanLocalAudio(
        folderPath: String = LocalAudioScanner.DEFAULT_FOLDER_PATH,
        hideShortUnder60s: Boolean = true,
        folderUri: String? = null
    ): List<WorshipTrack> {
        val scanned = localScanner.scanDeviceAudio(folderPath, hideShortUnder60s, folderUri)
        _localTracks.value = scanned
        lastScannedSignature = "${folderPath.trim()}|${folderUri.orEmpty()}|$hideShortUnder60s"
        if (scanned.isNotEmpty()) {
            val entities = scanned.map { track ->
                val prev = savedTrackDao.getById(track.id)
                SavedTrackEntity.fromDomain(
                    track = track,
                    isFavorite = prev?.isFavorite ?: false,
                    localUri = track.streamUrl,
                    downloadedAt = prev?.downloadedAt ?: 0L,
                    fileSizeBytes = prev?.fileSizeBytes ?: 0L,
                    lastPlayedAt = prev?.lastPlayedAt ?: 0L,
                    lyricsLrc = prev?.lyricsLrc.orEmpty(),
                    lyricsPlain = prev?.lyricsPlain.orEmpty()
                )
            }
            savedTrackDao.upsertAll(entities)
        }
        return scanned
    }

    suspend fun toggleFavorite(track: WorshipTrack): Boolean {
        val existing = savedTrackDao.getById(track.id)
        val nextFavorite = !(existing?.isFavorite ?: false)
        if (existing == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track, isFavorite = nextFavorite))
        } else {
            savedTrackDao.setFavorite(track.id, nextFavorite)
        }
        LikedSongsDeviceBackup.syncFavorites(context, savedTrackDao)
        return nextFavorite
    }

    suspend fun createPlaylist(name: String, description: String, tracks: List<WorshipTrack>) {
        val cleanName = name.trim().ifBlank { return }
        val playlistId = "pl-${System.currentTimeMillis()}"
        playlistDao.upsertPlaylist(
            PlaylistEntity(id = playlistId, name = cleanName, description = description.trim())
        )
        tracks.forEach { track ->
            if (savedTrackDao.getById(track.id) == null) {
                savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
            }
            playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = track.id))
        }
    }

    suspend fun calculateCacheBytes(): Long = withContext(Dispatchers.IO) {
        directorySize(context.cacheDir)
    }

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        directorySize(context.cacheDir)
    }

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }
}
