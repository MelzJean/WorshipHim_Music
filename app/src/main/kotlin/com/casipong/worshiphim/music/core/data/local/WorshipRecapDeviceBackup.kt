package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class BackedUpRecapEntryDto(
    val trackId: String,
    val monthKey: String,
    val title: String,
    val artist: String,
    val artworkUrl: String = "",
    val playCount: Int = 0,
    val totalListenedMs: Long = 0L,
    val lastPlayedAt: Long = 0L
)

object WorshipRecapDeviceBackup {
    private const val BACKUP_FILE_NAME = "worshiphim_recap.json"
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun syncRecap(
        context: Context,
        playbackHistoryDao: PlaybackHistoryDao,
        safTreeUri: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        val all = runCatching { playbackHistoryDao.getAllHistory() }.getOrDefault(emptyList())
        val payload = json.encodeToString(all.map { e ->
            BackedUpRecapEntryDto(
                trackId = e.trackId,
                monthKey = e.monthKey,
                title = e.title,
                artist = e.artist,
                artworkUrl = e.artworkUrl,
                playCount = e.playCount,
                totalListenedMs = e.totalListenedMs,
                lastPlayedAt = e.lastPlayedAt
            )
        })
        DeviceJsonBackupStorage.writePayload(context, BACKUP_FILE_NAME, payload, safTreeUri)
    }

    suspend fun restoreIfEmpty(
        context: Context,
        playbackHistoryDao: PlaybackHistoryDao,
        safTreeUri: String = ""
    ): Int = withContext(Dispatchers.IO) {
        if (runCatching { playbackHistoryDao.getRecentHistory(1) }.getOrDefault(emptyList()).isNotEmpty()) {
            return@withContext 0
        }
        val raw = DeviceJsonBackupStorage.readPayload(context, BACKUP_FILE_NAME, safTreeUri) ?: return@withContext 0
        restoreFromJson(raw, playbackHistoryDao)
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        playbackHistoryDao: PlaybackHistoryDao
    ): Int = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@withContext 0
        val count = restoreFromJson(raw, playbackHistoryDao)
        if (count > 0) syncRecap(context, playbackHistoryDao)
        count
    }

    private suspend fun restoreFromJson(raw: String, playbackHistoryDao: PlaybackHistoryDao): Int {
        val list = runCatching { json.decodeFromString<List<BackedUpRecapEntryDto>>(raw) }.getOrNull() ?: return 0
        if (list.isEmpty()) return 0
        val entities = list.mapNotNull { dto ->
            if (dto.trackId.isBlank() || dto.monthKey.isBlank()) return@mapNotNull null
            val existing = playbackHistoryDao.get(dto.trackId, dto.monthKey)
            PlaybackHistoryEntity(
                trackId = dto.trackId,
                monthKey = dto.monthKey,
                title = dto.title.ifBlank { existing?.title.orEmpty() },
                artist = dto.artist.ifBlank { existing?.artist.orEmpty() },
                artworkUrl = dto.artworkUrl.ifBlank { existing?.artworkUrl.orEmpty() },
                playCount = maxOf(existing?.playCount ?: 0, dto.playCount),
                totalListenedMs = maxOf(existing?.totalListenedMs ?: 0L, dto.totalListenedMs),
                lastPlayedAt = maxOf(existing?.lastPlayedAt ?: 0L, dto.lastPlayedAt)
            )
        }
        if (entities.isEmpty()) return 0
        playbackHistoryDao.upsertAll(entities)
        return entities.size
    }

    suspend fun syncAllBackups(context: Context, db: WorshipDatabase, safTreeUri: String = ""): Boolean {
        val a = LikedSongsDeviceBackup.syncFavorites(context, db.savedTrackDao(), safTreeUri)
        val b = PlaylistsDeviceBackup.syncPlaylists(context, db.playlistDao(), safTreeUri)
        val c = RecentlyPlayedDeviceBackup.syncRecentlyPlayed(context, db.savedTrackDao(), safTreeUri)
        val d = syncRecap(context, db.playbackHistoryDao(), safTreeUri)
        val e = DailyPlaybackDeviceBackup.syncDaily(context, db.dailyPlaybackDao(), safTreeUri)
        return a || b || c || d || e
    }

    suspend fun importAllBackups(context: Context, uri: Uri, db: WorshipDatabase): Int {
        val fileName = resolveFileName(context, uri).lowercase()
        return when {
            "recently_played" in fileName ->
                RecentlyPlayedDeviceBackup.importFromUri(context, uri, db.savedTrackDao())
            "liked_songs" in fileName ->
                LikedSongsDeviceBackup.importFromUri(context, uri, db.savedTrackDao())
            "playlists" in fileName ->
                PlaylistsDeviceBackup.importFromUri(context, uri, db.playlistDao(), db.savedTrackDao())
            "daily_recap" in fileName ->
                DailyPlaybackDeviceBackup.importFromUri(context, uri, db.dailyPlaybackDao())
            "recap" in fileName ->
                importFromUri(context, uri, db.playbackHistoryDao())
            else ->
                PlaylistsDeviceBackup.importFromUri(context, uri, db.playlistDao(), db.savedTrackDao()) +
                    DailyPlaybackDeviceBackup.importFromUri(context, uri, db.dailyPlaybackDao()) +
                    importFromUri(context, uri, db.playbackHistoryDao()) +
                    RecentlyPlayedDeviceBackup.importFromUri(context, uri, db.savedTrackDao())
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment.orEmpty()
    }
}
