package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

internal object MinusOneSourceFetcher {
    private const val TAG = "MinusOne"

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun resolveSourceUri(
        context: Context,
        track: WorshipTrack,
        savedTrackDao: SavedTrackDao,
        streamDataSource: WorshipStreamDataSource
    ): String? {
        val offlineUri = resolveReadableOfflineUriAction(context, track.id, savedTrackDao)
        if (!offlineUri.isNullOrBlank()) return offlineUri

        val raw = track.streamUrl.trim()
        if (raw.isBlank()) return null
        return if (WorshipStreamDataSource.isStreamPageUrl(raw)) {
            streamDataSource.getCachedAudioUrls(raw)?.firstOrNull()
                ?: streamDataSource.resolvePlayableAudioUrls(raw).firstOrNull()
        } else {
            raw
        }
    }

    fun resolveLocalUploadFile(
        context: Context,
        trackId: String,
        sourceUri: String,
        onProgress: (Float) -> Unit,
        onTempCreated: (File) -> Unit
    ): File {
        if (sourceUri.startsWith("http", ignoreCase = true)) {
            return prefetchToTempFile(context, trackId, sourceUri, onProgress).also(onTempCreated)
        }
        val parsed = Uri.parse(sourceUri)
        if (parsed.scheme == null || parsed.scheme == "file") {
            val pathFile = File(parsed.path ?: sourceUri)
            if (pathFile.isFile) return pathFile
        }
        val safeId = trackId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outDir = File(context.cacheDir, "stems").apply { mkdirs() }
        val tmp = File(outDir, "$safeId.src.tmp").also(onTempCreated)
        context.contentResolver.openInputStream(parsed)?.use { input ->
            tmp.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot read local audio for Minus-One")
        return tmp
    }

    private fun prefetchToTempFile(
        context: Context,
        trackId: String,
        url: String,
        onProgress: (Float) -> Unit
    ): File {
        val t0 = System.currentTimeMillis()
        val safeId = trackId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outDir = File(context.cacheDir, "stems").apply { mkdirs() }
        val tmp = File(outDir, "$safeId.src.tmp")
        if (tmp.exists()) tmp.delete()

        val rangeSize = 512L * 1024L
        var offset = 0L
        var totalBytes = -1L
        val buf = ByteArray(32 * 1024)

        tmp.outputStream().use { output ->
            while (totalBytes < 0L || offset < totalBytes) {
                val end = if (totalBytes > 0L) minOf(offset + rangeSize - 1L, totalBytes - 1L) else offset + rangeSize - 1L
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", NewPipeDownloader.BROWSER_USER_AGENT)
                    .header("Range", "bytes=$offset-$end")
                    .build()
                downloadClient.newCall(req).execute().use { resp ->
                    if (resp.code == 416) {
                        totalBytes = offset
                        return@use
                    }
                    if (!resp.isSuccessful && resp.code != 206) {
                        error("Stream fetch failed (HTTP ${resp.code})")
                    }
                    if (totalBytes < 0L) {
                        val contentRange = resp.header("Content-Range")
                        totalBytes = contentRange?.substringAfterLast('/')?.toLongOrNull()
                            ?: resp.body?.contentLength()?.takeIf { it > 0L } ?: -1L
                    }
                    val body = resp.body ?: error("Empty stream body")
                    var chunkRead = 0L
                    body.byteStream().use { input ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            offset += n
                            chunkRead += n
                            if (totalBytes > 0L) {
                                onProgress((offset.toFloat() / totalBytes).coerceIn(0f, 1f) * 0.10f)
                            }
                        }
                    }
                    if (resp.code == 200 || chunkRead == 0L) {
                        totalBytes = offset
                    }
                }
            }
        }
        Log.i(TAG, "Prefetched ${tmp.length()} bytes in ${System.currentTimeMillis() - t0}ms")
        return tmp
    }
}
