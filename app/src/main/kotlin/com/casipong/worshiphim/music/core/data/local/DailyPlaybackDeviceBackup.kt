package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class BackedUpDailyEntryDto(
    val trackId: String,
    val dayKey: String,
    val title: String,
    val artist: String,
    val artworkUrl: String = "",
    val genreName: String = "FOR_YOU",
    val playCount: Int = 0,
    val totalListenedMs: Long = 0L,
    val lastPlayedAt: Long = 0L
)

object DailyPlaybackDeviceBackup {
    private const val BACKUP_FILE_NAME = "worshiphim_daily_recap.json"
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun syncDaily(
        context: Context,
        dailyDao: DailyPlaybackDao,
        safTreeUri: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        val all = runCatching { dailyDao.getAll() }.getOrDefault(emptyList())
        val payload = json.encodeToString(all.map { e ->
            BackedUpDailyEntryDto(
                trackId = e.trackId,
                dayKey = e.dayKey,
                title = e.title,
                artist = e.artist,
                artworkUrl = e.artworkUrl,
                genreName = e.genreName,
                playCount = e.playCount,
                totalListenedMs = e.totalListenedMs,
                lastPlayedAt = e.lastPlayedAt
            )
        })
        DeviceJsonBackupStorage.writePayload(context, BACKUP_FILE_NAME, payload, safTreeUri)
    }

    suspend fun restoreIfEmpty(
        context: Context,
        dailyDao: DailyPlaybackDao,
        safTreeUri: String = ""
    ): Int = withContext(Dispatchers.IO) {
        if (runCatching { dailyDao.getAll() }.getOrDefault(emptyList()).isNotEmpty()) {
            return@withContext 0
        }
        val raw = DeviceJsonBackupStorage.readPayload(context, BACKUP_FILE_NAME, safTreeUri) ?: return@withContext 0
        restoreFromJson(raw, dailyDao)
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        dailyDao: DailyPlaybackDao
    ): Int = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@withContext 0
        val count = restoreFromJson(raw, dailyDao)
        if (count > 0) syncDaily(context, dailyDao)
        count
    }

    private suspend fun restoreFromJson(raw: String, dailyDao: DailyPlaybackDao): Int {
        val list = runCatching { json.decodeFromString<List<BackedUpDailyEntryDto>>(raw) }.getOrNull() ?: return 0
        if (list.isEmpty()) return 0
        val entities = list.mapNotNull { dto ->
            if (dto.trackId.isBlank() || dto.dayKey.isBlank()) return@mapNotNull null
            val existing = dailyDao.get(dto.trackId, dto.dayKey)
            DailyPlaybackEntity(
                trackId = dto.trackId,
                dayKey = dto.dayKey,
                title = dto.title.ifBlank { existing?.title.orEmpty() },
                artist = dto.artist.ifBlank { existing?.artist.orEmpty() },
                artworkUrl = dto.artworkUrl.ifBlank { existing?.artworkUrl.orEmpty() },
                genreName = dto.genreName.ifBlank { existing?.genreName ?: "FOR_YOU" },
                playCount = maxOf(existing?.playCount ?: 0, dto.playCount),
                totalListenedMs = maxOf(existing?.totalListenedMs ?: 0L, dto.totalListenedMs),
                lastPlayedAt = maxOf(existing?.lastPlayedAt ?: 0L, dto.lastPlayedAt)
            )
        }
        if (entities.isEmpty()) return 0
        dailyDao.upsertAll(entities)
        return entities.size
    }
}
