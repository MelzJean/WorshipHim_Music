package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class BackedUpRecentTrackDto(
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
    val isLocal: Boolean = false,
    val lastPlayedAt: Long = 0L
)

object RecentlyPlayedDeviceBackup {
    private const val BACKUP_FILE_NAME = "worshiphim_recently_played.json"
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun syncRecentlyPlayed(context: Context, savedTrackDao: SavedTrackDao, safTreeUri: String = ""): Boolean = withContext(Dispatchers.IO) {
        val recent = runCatching { savedTrackDao.getAllRecentlyPlayed() }.getOrDefault(emptyList())
        val payload = json.encodeToString(recent.map { e ->
            BackedUpRecentTrackDto(
                id = e.id, title = e.title, artist = e.artist, subtitle = e.subtitle,
                artworkUrl = e.artworkUrl, genreName = e.genreName, accentHue = e.accentHue,
                streamUrl = e.streamUrl, lowBitrateUrl = e.lowBitrateUrl, bitrateKbps = e.bitrateKbps,
                durationMs = e.durationMs, isLiveRadio = e.isLiveRadio, isLocal = e.isLocal,
                lastPlayedAt = e.lastPlayedAt
            )
        })
        DeviceJsonBackupStorage.writePayload(context, BACKUP_FILE_NAME, payload, safTreeUri)
    }

    suspend fun restoreIfEmpty(context: Context, savedTrackDao: SavedTrackDao, safTreeUri: String = ""): Int = withContext(Dispatchers.IO) {
        if (runCatching { savedTrackDao.getRecentlyPlayed(1) }.getOrDefault(emptyList()).isNotEmpty()) {
            return@withContext 0
        }
        val raw = DeviceJsonBackupStorage.readPayload(context, BACKUP_FILE_NAME, safTreeUri) ?: return@withContext 0
        restoreFromJson(raw, savedTrackDao)
    }

    suspend fun importFromUri(context: Context, uri: Uri, savedTrackDao: SavedTrackDao): Int = withContext(Dispatchers.IO) {
        val raw = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull() ?: return@withContext 0
        val count = restoreFromJson(raw, savedTrackDao)
        if (count > 0) syncRecentlyPlayed(context, savedTrackDao)
        count
    }

    private suspend fun restoreFromJson(raw: String, savedTrackDao: SavedTrackDao): Int {
        val list = runCatching { json.decodeFromString<List<BackedUpRecentTrackDto>>(raw) }.getOrNull() ?: return 0
        if (list.isEmpty()) return 0
        val entities = list.map { dto ->
            val existing = savedTrackDao.getById(dto.id)
            SavedTrackEntity(
                id = dto.id, title = dto.title, artist = dto.artist, subtitle = dto.subtitle,
                artworkUrl = dto.artworkUrl, genreName = dto.genreName, accentHue = dto.accentHue,
                streamUrl = dto.streamUrl, lowBitrateUrl = dto.lowBitrateUrl, bitrateKbps = dto.bitrateKbps,
                durationMs = dto.durationMs, isLiveRadio = dto.isLiveRadio, isLocal = dto.isLocal,
                isFavorite = existing?.isFavorite ?: false, localUri = existing?.localUri.orEmpty(),
                downloadedAt = existing?.downloadedAt ?: 0L, fileSizeBytes = existing?.fileSizeBytes ?: 0L,
                lastPlayedAt = maxOf(existing?.lastPlayedAt ?: 0L, dto.lastPlayedAt),
                lyricsLrc = existing?.lyricsLrc.orEmpty(), lyricsPlain = existing?.lyricsPlain.orEmpty()
            )
        }
        savedTrackDao.upsertAll(entities)
        return entities.size
    }
}
