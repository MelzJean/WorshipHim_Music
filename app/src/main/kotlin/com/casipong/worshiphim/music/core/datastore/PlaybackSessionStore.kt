package com.casipong.worshiphim.music.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.playbackSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "worshiphim_playback_session"
)

data class PlaybackSessionSnapshot(
    val lastTrack: WorshipTrack?,
    val lastQueue: List<WorshipTrack>,
    val lastPositionMs: Long,
    val wasCleanExit: Boolean,
    val sessionTimestampMs: Long
)

@Serializable
private data class SessionTrackDto(
    val id: String,
    val title: String,
    val artist: String,
    val subtitle: String,
    val artworkUrl: String,
    val genre: String,
    val accentHue: Long = 0xFF7C5CFF,
    val streamUrl: String = "",
    val lowBitrateUrl: String = "",
    val bitrateKbps: Int = 320,
    val durationMs: Long = 0L,
    val isLiveRadio: Boolean = false,
    val isLocal: Boolean = false,
    val releaseYear: Int? = null,
    val clipStartMs: Long? = null,
    val clipEndMs: Long? = null,
    val renditionTag: String? = null
)

class PlaybackSessionStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val LAST_TRACK_JSON = stringPreferencesKey("last_track_json")
        val LAST_QUEUE_JSON = stringPreferencesKey("last_queue_json")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val WAS_CLEAN_EXIT = booleanPreferencesKey("was_clean_exit")
        val SESSION_TIMESTAMP_MS = longPreferencesKey("session_timestamp_ms")
    }

    suspend fun readSession(): PlaybackSessionSnapshot? {
        val prefs = context.playbackSessionDataStore.data
            .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
            .firstOrNull() ?: return null
        val track = prefs[Keys.LAST_TRACK_JSON]
            ?.takeIf { it.isNotBlank() }
            ?.let { raw -> runCatching { json.decodeFromString<SessionTrackDto>(raw).toDomain() }.getOrNull() }
        val queue = prefs[Keys.LAST_QUEUE_JSON]
            ?.takeIf { it.isNotBlank() }
            ?.let { raw -> runCatching { json.decodeFromString<List<SessionTrackDto>>(raw).map { it.toDomain() } }.getOrNull() }
            .orEmpty()
        val hasAny = track != null || prefs.contains(Keys.WAS_CLEAN_EXIT)
        if (!hasAny) return null
        return PlaybackSessionSnapshot(
            lastTrack = track,
            lastQueue = queue,
            lastPositionMs = (prefs[Keys.LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L),
            wasCleanExit = prefs[Keys.WAS_CLEAN_EXIT] ?: false,
            sessionTimestampMs = prefs[Keys.SESSION_TIMESTAMP_MS] ?: 0L
        )
    }

    suspend fun saveSession(
        track: WorshipTrack,
        queue: List<WorshipTrack>,
        positionMs: Long,
        wasCleanExit: Boolean
    ) {
        val trackJson = json.encodeToString(track.toDto())
        val queueJson = json.encodeToString(queue.take(MAX_PERSISTED_QUEUE).map { it.toDto() })
        context.playbackSessionDataStore.edit { prefs ->
            prefs[Keys.LAST_TRACK_JSON] = trackJson
            prefs[Keys.LAST_QUEUE_JSON] = queueJson
            prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            prefs[Keys.WAS_CLEAN_EXIT] = wasCleanExit
            prefs[Keys.SESSION_TIMESTAMP_MS] = System.currentTimeMillis()
        }
    }

    suspend fun markActivePlayback() {
        context.playbackSessionDataStore.edit { prefs ->
            prefs[Keys.WAS_CLEAN_EXIT] = false
            prefs[Keys.SESSION_TIMESTAMP_MS] = System.currentTimeMillis()
        }
    }

    suspend fun clearSession() {
        context.playbackSessionDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_TRACK_JSON)
            prefs.remove(Keys.LAST_QUEUE_JSON)
            prefs.remove(Keys.LAST_POSITION_MS)
            prefs.remove(Keys.WAS_CLEAN_EXIT)
            prefs.remove(Keys.SESSION_TIMESTAMP_MS)
        }
    }

    private fun WorshipTrack.toDto() = SessionTrackDto(
        id = id,
        title = title,
        artist = artist,
        subtitle = subtitle,
        artworkUrl = artworkUrl,
        genre = genre.name,
        accentHue = accentHue,
        streamUrl = streamUrl,
        lowBitrateUrl = lowBitrateUrl,
        bitrateKbps = bitrateKbps,
        durationMs = durationMs,
        isLiveRadio = isLiveRadio,
        isLocal = isLocal,
        releaseYear = releaseYear,
        clipStartMs = clipStartMs,
        clipEndMs = clipEndMs,
        renditionTag = renditionTag
    )

    private fun SessionTrackDto.toDomain() = WorshipTrack(
        id = id,
        title = title,
        artist = artist,
        subtitle = subtitle,
        artworkUrl = artworkUrl,
        genre = runCatching { HomeGenre.valueOf(genre) }.getOrDefault(HomeGenre.FOR_YOU),
        accentHue = accentHue,
        streamUrl = streamUrl,
        lowBitrateUrl = lowBitrateUrl,
        bitrateKbps = bitrateKbps,
        durationMs = durationMs,
        isLiveRadio = isLiveRadio,
        isLocal = isLocal,
        releaseYear = releaseYear,
        clipStartMs = clipStartMs,
        clipEndMs = clipEndMs,
        renditionTag = renditionTag
    )

    private companion object {
        const val MAX_PERSISTED_QUEUE = 50
    }
}
