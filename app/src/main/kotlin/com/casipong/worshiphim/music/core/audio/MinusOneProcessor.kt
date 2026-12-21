package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.util.Log
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

sealed interface MinusOneJobState {
    data object Idle : MinusOneJobState
    data class Preparing(val trackId: String, val progress: Float) : MinusOneJobState
    data class Ready(val trackId: String, val stemFile: File) : MinusOneJobState
    data class Error(val trackId: String, val message: String) : MinusOneJobState
}

class MinusOneProcessor(
    private val context: Context,
    private val pcmDecoder: AudioPcmDecoder,
    private val separator: OnnxVocalSeparator,
    private val stemCache: AudioStemCache,
    private val savedTrackDao: SavedTrackDao,
    private val streamDataSource: WorshipStreamDataSource
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    private val _jobState = MutableStateFlow<MinusOneJobState>(MinusOneJobState.Idle)
    val jobState: StateFlow<MinusOneJobState> = _jobState.asStateFlow()

    fun prepareMinusOne(track: WorshipTrack) {
        if (track.isLiveRadio) {
            _jobState.value = MinusOneJobState.Error(track.id, "Minus-One is not available for live radio")
            return
        }
        val current = _jobState.value
        if (current is MinusOneJobState.Preparing && current.trackId == track.id && activeJob?.isActive == true) {
            return
        }
        if (stemCache.hasCachedStem(track.id)) {
            _jobState.value = MinusOneJobState.Ready(track.id, stemCache.getCachedStemFile(track.id))
            return
        }

        activeJob?.cancel()
        _jobState.value = MinusOneJobState.Preparing(track.id, 0f)
        activeJob = scope.launch {
            var writer: AudioStemCache.StemWavWriter? = null
            var tempDownloadedSrc: File? = null
            try {
                val sourceUri = resolveSourceUri(track)
                    ?: error("No playable source available for Minus-One")
                Log.i(TAG, "Preparing Minus-One for ${track.id}, source=${sourceUri.take(60)}")
                val localDecodeUri = if (sourceUri.startsWith("http", ignoreCase = true)) {
                    prefetchToTempFile(track.id, sourceUri).also { tempDownloadedSrc = it }.absolutePath
                } else {
                    sourceUri
                }
                val spec = separator.getSpec()
                Log.i(TAG, "Model spec loaded: nFft=${spec.nFft}, dimF=${spec.dimF}, dimT=${spec.dimT}")
                val stemWriter = stemCache.openStemWriter(track.id).also { writer = it }

                var chunkIdx = 0
                pcmDecoder.decodeChunks(localDecodeUri, spec.chunkFrames) { chunk, progress ->
                    val t0 = System.currentTimeMillis()
                    val instrumental = separator.separateChunk(chunk)
                    stemWriter.appendStereoFloatChunk(instrumental)
                    val dt = System.currentTimeMillis() - t0
                    chunkIdx++
                    if (chunkIdx <= 3 || chunkIdx % 5 == 0) {
                        Log.i(TAG, "Chunk #$chunkIdx separated in ${dt}ms (progress=${(progress * 100).toInt()}%)")
                    }
                    val scaled = 0.10f + progress.coerceIn(0f, 1f) * 0.89f
                    _jobState.value = MinusOneJobState.Preparing(track.id, scaled)
                }

                val finishedFile = stemWriter.finish()
                writer = null
                _jobState.value = MinusOneJobState.Ready(track.id, finishedFile)
            } catch (ce: CancellationException) {
                writer?.abort()
                _jobState.value = MinusOneJobState.Idle
                throw ce
            } catch (t: Throwable) {
                writer?.abort()
                _jobState.value = MinusOneJobState.Error(
                    track.id,
                    t.message ?: "Unable to prepare Minus-One instrumental"
                )
            } finally {
                runCatching { tempDownloadedSrc?.delete() }
            }
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
        _jobState.value = MinusOneJobState.Idle
    }

    private suspend fun resolveSourceUri(track: WorshipTrack): String? {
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

    private fun prefetchToTempFile(trackId: String, url: String): File {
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
                                _jobState.value = MinusOneJobState.Preparing(
                                    trackId,
                                    (offset.toFloat() / totalBytes).coerceIn(0f, 1f) * 0.10f
                                )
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

    companion object {
        private const val TAG = "MinusOne"
        private val downloadClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }
    }
}
