package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class BackedUpPlaylistTrackDto(
    val id: String,
    val title: String,
    val artist: String,
    val subtitle: String = "",
    val artworkUrl: String = "",
    val genreName: String = "FOR_YOU",
    val accentHue: Long = 0xFF7C5CFF,
    val streamUrl: String = "",
    val lowBitrateUrl: String = "",
    val bitrateKbps: Int = 320,
    val durationMs: Long = 0L,
    val isLiveRadio: Boolean = false,
    val isLocal: Boolean = false
)

@Serializable
private data class BackedUpPlaylistDto(
    val id: String,
    val name: String,
    val description: String = "",
    val createdAtMs: Long = 0L,
    val tracks: List<BackedUpPlaylistTrackDto> = emptyList()
)

object PlaylistsDeviceBackup {
    private const val BACKUP_FILE_NAME = "worshiphim_playlists.json"
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun syncPlaylists(context: Context, playlistDao: PlaylistDao, safTreeUri: String = ""): Boolean = withContext(Dispatchers.IO) {
        val playlists = runCatching { playlistDao.getAllPlaylistsWithTracks() }.getOrDefault(emptyList())
        val payload = json.encodeToString(playlists.map { item ->
            BackedUpPlaylistDto(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                createdAtMs = item.playlist.createdAtMs,
                tracks = item.tracks.map { e ->
                    BackedUpPlaylistTrackDto(
                        id = e.id, title = e.title, artist = e.artist, subtitle = e.subtitle,
                        artworkUrl = e.artworkUrl, genreName = e.genreName, accentHue = e.accentHue,
                        streamUrl = e.streamUrl, lowBitrateUrl = e.lowBitrateUrl, bitrateKbps = e.bitrateKbps,
                        durationMs = e.durationMs, isLiveRadio = e.isLiveRadio, isLocal = e.isLocal
                    )
                }
            )
        })
        DeviceJsonBackupStorage.writePayload(context, BACKUP_FILE_NAME, payload, safTreeUri)
    }

    suspend fun restoreIfEmpty(context: Context, playlistDao: PlaylistDao, savedTrackDao: SavedTrackDao, safTreeUri: String = ""): Int = withContext(Dispatchers.IO) {
        if (runCatching { playlistDao.getAllPlaylistsWithTracks() }.getOrDefault(emptyList()).isNotEmpty()) {
            return@withContext 0
        }
        val raw = DeviceJsonBackupStorage.readPayload(context, BACKUP_FILE_NAME, safTreeUri) ?: return@withContext 0
        restoreFromJson(raw, playlistDao, savedTrackDao)
    }

    suspend fun importFromUri(context: Context, uri: Uri, playlistDao: PlaylistDao, savedTrackDao: SavedTrackDao): Int = withContext(Dispatchers.IO) {
        val raw = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull() ?: return@withContext 0
        val count = restoreFromJson(raw, playlistDao, savedTrackDao)
        if (count > 0) syncPlaylists(context, playlistDao)
        count
    }

    private suspend fun restoreFromJson(raw: String, playlistDao: PlaylistDao, savedTrackDao: SavedTrackDao): Int {
        val list = runCatching { json.decodeFromString<List<BackedUpPlaylistDto>>(raw) }.getOrNull() ?: return 0
        if (list.isEmpty()) return 0
        for (pl in list) {
            playlistDao.upsertPlaylist(PlaylistEntity(id = pl.id, name = pl.name, description = pl.description, createdAtMs = pl.createdAtMs))
            if (pl.tracks.isNotEmpty()) {
                val entities = pl.tracks.map { dto ->
                    val existing = savedTrackDao.getById(dto.id)
                    SavedTrackEntity(
                        id = dto.id, title = dto.title, artist = dto.artist, subtitle = dto.subtitle,
                        artworkUrl = dto.artworkUrl, genreName = dto.genreName, accentHue = dto.accentHue,
                        streamUrl = dto.streamUrl, lowBitrateUrl = dto.lowBitrateUrl, bitrateKbps = dto.bitrateKbps,
                        durationMs = dto.durationMs, isLiveRadio = dto.isLiveRadio, isLocal = dto.isLocal,
                        isFavorite = existing?.isFavorite ?: false, localUri = existing?.localUri.orEmpty(),
                        downloadedAt = existing?.downloadedAt ?: 0L, fileSizeBytes = existing?.fileSizeBytes ?: 0L,
                        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                        lyricsLrc = existing?.lyricsLrc.orEmpty(), lyricsPlain = existing?.lyricsPlain.orEmpty()
                    )
                }
                savedTrackDao.upsertAll(entities)
                pl.tracks.forEach { dto -> playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(pl.id, dto.id)) }
            }
        }
        return list.size
    }
}
