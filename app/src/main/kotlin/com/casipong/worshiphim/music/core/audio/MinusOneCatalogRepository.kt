package com.casipong.worshiphim.music.core.audio

import android.content.Context
import androidx.compose.runtime.Immutable
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.RemoteMinusOneClient
import com.casipong.worshiphim.music.core.network.StreamUrlCache
import com.casipong.worshiphim.music.core.network.cleanWorshipTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Immutable
data class MinusOneReadyEntry(
    val track: WorshipTrack,
    val isOnDevice: Boolean,
    val isSharedCloud: Boolean,
    val formatBadge: String
)

class MinusOneCatalogRepository(
    private val context: Context,
    private val stemCache: AudioStemCache,
    private val savedTrackDao: SavedTrackDao,
    private val datasetRepo: String = RemoteMinusOneClient.DEFAULT_DATASET_REPO
) {
    private val cacheMutex = Mutex()
    private val metaFile: File
        get() = File(context.filesDir, "minus_one_catalog.json")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun recordSeparatedTrack(track: WorshipTrack) = withContext(Dispatchers.IO) {
        cacheMutex.withLock {
            val map = readMetaMapLocked()
            val canonicalId = canonicalIdFor(track)
            map[track.id] = track
            map[canonicalId] = track.copy(id = canonicalId)
            writeMetaMapLocked(map)
        }
    }

    suspend fun loadReadyEntries(): List<MinusOneReadyEntry> = withContext(Dispatchers.IO) {
        val localStems = stemCache.listCachedStems()
        val cloudStems = fetchSharedDatasetStems()
        val allIds = linkedSetOf<String>().apply {
            addAll(localStems.keys)
            addAll(cloudStems.keys)
        }
        if (allIds.isEmpty()) return@withContext emptyList()

        val cachedMeta = cacheMutex.withLock { readMetaMapLocked() }
        val newlyResolved = linkedMapOf<String, WorshipTrack>()

        val entries = coroutineScope {
            allIds.map { stemId ->
                async {
                    val onDeviceFormat = localStems[stemId]
                    val cloudFormat = cloudStems[stemId]
                    val track = cachedMeta[stemId]
                        ?: savedTrackDao.getById(stemId)?.toDomain()
                        ?: resolveFromYouTubeOEmbed(stemId)?.also {
                            synchronized(newlyResolved) { newlyResolved[stemId] = it }
                        }
                        ?: fallbackTrackForId(stemId)
                    if (track == null) null
                    else MinusOneReadyEntry(
                        track = track,
                        isOnDevice = onDeviceFormat != null,
                        isSharedCloud = cloudFormat != null,
                        formatBadge = onDeviceFormat ?: cloudFormat ?: "FLAC"
                    )
                }
            }.awaitAll().filterNotNull()
        }

        if (newlyResolved.isNotEmpty()) {
            cacheMutex.withLock {
                val merged = readMetaMapLocked()
                merged.putAll(newlyResolved)
                writeMetaMapLocked(merged)
            }
        }
        entries
    }

    private fun fetchSharedDatasetStems(): Map<String, String> = runCatching {
        val url = "https://huggingface.co/api/datasets/$datasetRepo/tree/main/stems"
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyMap()
            val arr = JSONArray(resp.body?.string().orEmpty())
            val out = linkedMapOf<String, String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("type") != "file") continue
                val name = obj.optString("path").substringAfterLast('/')
                val ext = name.substringAfterLast('.', "").lowercase()
                val base = name.substringBeforeLast('.', "")
                if (base.startsWith("yt-") && (ext == "flac" || ext == "mp3" || ext == "m4a")) {
                    out[base] = ext.uppercase()
                }
            }
            out
        }
    }.getOrDefault(emptyMap())

    private fun resolveFromYouTubeOEmbed(stemId: String): WorshipTrack? = runCatching {
        if (!stemId.startsWith("yt-")) return null
        val videoId = stemId.removePrefix("yt-").trim()
        if (videoId.isBlank()) return null
        val watchUrl = "https://www.youtube.com/watch?v=$videoId"
        val encoded = URLEncoder.encode(watchUrl, "UTF-8")
        val req = Request.Builder()
            .url("https://www.youtube.com/oembed?url=$encoded&format=json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val json = JSONObject(resp.body?.string().orEmpty())
            val rawTitle = json.optString("title").trim()
            if (rawTitle.isBlank()) return null
            val artist = json.optString("author_name")
                .replace(" - Topic", "", ignoreCase = true)
                .trim()
                .ifBlank { "Worship Ministry" }
            WorshipTrack(
                id = stemId,
                title = cleanWorshipTitle(rawTitle).ifBlank { rawTitle },
                artist = artist,
                subtitle = "$artist • Minus-One Ready",
                artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                genre = HomeGenre.FOR_YOU,
                streamUrl = watchUrl
            )
        }
    }.getOrNull()

    private fun fallbackTrackForId(stemId: String): WorshipTrack? {
        if (!stemId.startsWith("yt-")) return null
        val videoId = stemId.removePrefix("yt-")
        return WorshipTrack(
            id = stemId,
            title = "Worship Instrumental ($videoId)",
            artist = "Minus-One Ready",
            subtitle = "Instant Separated Stem",
            artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            genre = HomeGenre.FOR_YOU,
            streamUrl = "https://www.youtube.com/watch?v=$videoId"
        )
    }

    private fun canonicalIdFor(track: WorshipTrack): String =
        StreamUrlCache.extractVideoId(track.streamUrl)?.let { "yt-$it" } ?: track.id

    private fun readMetaMapLocked(): MutableMap<String, WorshipTrack> = runCatching {
        if (!metaFile.isFile) return mutableMapOf()
        val arr = JSONArray(metaFile.readText())
        val map = linkedMapOf<String, WorshipTrack>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            map[id] = WorshipTrack(
                id = id,
                title = o.optString("title"),
                artist = o.optString("artist"),
                subtitle = o.optString("subtitle"),
                artworkUrl = o.optString("artworkUrl"),
                genre = HomeGenre.FOR_YOU,
                streamUrl = o.optString("streamUrl"),
                durationMs = o.optLong("durationMs", 0L),
                isLocal = o.optBoolean("isLocal", false)
            )
        }
        map
    }.getOrDefault(mutableMapOf())

    private fun writeMetaMapLocked(map: Map<String, WorshipTrack>) {
        runCatching {
            val arr = JSONArray()
            for ((_, t) in map) {
                arr.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("title", t.title)
                        .put("artist", t.artist)
                        .put("subtitle", t.subtitle)
                        .put("artworkUrl", t.artworkUrl)
                        .put("streamUrl", t.streamUrl)
                        .put("durationMs", t.durationMs)
                        .put("isLocal", t.isLocal)
                )
            }
            metaFile.writeText(arr.toString())
        }
    }
}
