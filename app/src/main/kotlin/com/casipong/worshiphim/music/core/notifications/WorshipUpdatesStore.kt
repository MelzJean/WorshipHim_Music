package com.casipong.worshiphim.music.core.notifications

import android.content.Context
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DiscoveredReleaseEntry(
    val track: WorshipTrack,
    val discoveredAtMs: Long
)

/**
 * Persists discovered worship releases, read/unread notification IDs,
 * and the latest GitHub app update check result.
 */
class WorshipUpdatesStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _discoveredReleases = MutableStateFlow(loadReleases())
    val discoveredReleases: StateFlow<List<DiscoveredReleaseEntry>> = _discoveredReleases.asStateFlow()

    private val _readIds = MutableStateFlow(loadReadIds())
    val readIds: StateFlow<Set<String>> = _readIds.asStateFlow()

    private val _appUpdateResult = MutableStateFlow<AppUpdateCheckResult?>(null)
    val appUpdateResult: StateFlow<AppUpdateCheckResult?> = _appUpdateResult.asStateFlow()

    val hasUnreadUpdates: Flow<Boolean> = combine(
        _discoveredReleases,
        _appUpdateResult,
        _readIds
    ) { releases, appUpdate, readIds ->
        val releaseUnread = releases.take(6).any { "release-${it.track.id}" !in readIds }
        val available = appUpdate as? AppUpdateCheckResult.UpdateAvailable
        val appUnread = available != null && "app-update-${available.latestVersion}" !in readIds
        releaseUnread || appUnread
    }

    @Volatile
    private var lastUpdateCheckMs: Long = 0L

    @Synchronized
    fun recordDiscoveredReleases(tracks: List<WorshipTrack>, discoveredAtMs: Long = System.currentTimeMillis()) {
        if (tracks.isEmpty()) return
        val existing = _discoveredReleases.value.associateBy { it.track.id }.toMutableMap()
        tracks.forEach { track ->
            if (track.id.isNotBlank() && !existing.containsKey(track.id)) {
                existing[track.id] = DiscoveredReleaseEntry(track = track, discoveredAtMs = discoveredAtMs)
            }
        }
        val sorted = existing.values
            .sortedByDescending { it.discoveredAtMs }
            .take(MAX_STORED_RELEASES)
        saveReleases(sorted)
        _discoveredReleases.value = sorted
    }

    @Synchronized
    fun markRead(id: String) {
        if (id.isBlank() || id in _readIds.value) return
        val updated = (_readIds.value + id).toList().takeLast(MAX_READ_IDS).toSet()
        prefs.edit().putStringSet(KEY_READ_IDS, updated).apply()
        _readIds.value = updated
    }

    @Synchronized
    fun markAllRead(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val updated = (_readIds.value + ids).toList().takeLast(MAX_READ_IDS).toSet()
        prefs.edit().putStringSet(KEY_READ_IDS, updated).apply()
        _readIds.value = updated
    }

    suspend fun refreshAppUpdate(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && _appUpdateResult.value != null && (now - lastUpdateCheckMs) < UPDATE_CHECK_TTL_MS) {
            return
        }
        val result = withContext(Dispatchers.IO) {
            GitHubUpdateChecker.checkLatestRelease()
        }
        lastUpdateCheckMs = System.currentTimeMillis()
        _appUpdateResult.value = result
    }

    fun setAppUpdateResult(result: AppUpdateCheckResult) {
        lastUpdateCheckMs = System.currentTimeMillis()
        _appUpdateResult.value = result
    }

    private fun loadReadIds(): Set<String> =
        prefs.getStringSet(KEY_READ_IDS, emptySet())?.toSet().orEmpty()

    private fun loadReleases(): List<DiscoveredReleaseEntry> {
        val raw = prefs.getString(KEY_RELEASES_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    val genreName = obj.optString("genre", HomeGenre.FOR_YOU.name)
                    val genre = runCatching { HomeGenre.valueOf(genreName) }.getOrDefault(HomeGenre.FOR_YOU)
                    val track = WorshipTrack(
                        id = id,
                        title = title,
                        artist = obj.optString("artist").ifBlank { "Worship Artist" },
                        subtitle = obj.optString("subtitle"),
                        artworkUrl = obj.optString("artworkUrl"),
                        genre = genre,
                        streamUrl = obj.optString("streamUrl"),
                        durationMs = obj.optLong("durationMs", 0L),
                        sourceBadge = obj.optString("sourceBadge").ifBlank { "YouTube" }
                    )
                    add(
                        DiscoveredReleaseEntry(
                            track = track,
                            discoveredAtMs = obj.optLong("discoveredAtMs", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.discoveredAtMs }
        }.getOrDefault(emptyList())
    }

    private fun saveReleases(entries: List<DiscoveredReleaseEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            val t = entry.track
            val obj = JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("artist", t.artist)
                put("subtitle", t.subtitle)
                put("artworkUrl", t.artworkUrl)
                put("genre", t.genre.name)
                put("streamUrl", t.streamUrl)
                put("durationMs", t.durationMs)
                put("sourceBadge", t.sourceBadge)
                put("discoveredAtMs", entry.discoveredAtMs)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_RELEASES_JSON, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "worship_updates_store"
        private const val KEY_RELEASES_JSON = "discovered_releases_json"
        private const val KEY_READ_IDS = "read_update_ids"
        private const val MAX_STORED_RELEASES = 20
        private const val MAX_READ_IDS = 120
        private const val UPDATE_CHECK_TTL_MS = 30 * 60 * 1000L
    }
}
