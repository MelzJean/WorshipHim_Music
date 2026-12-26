package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.util.Log
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.RemoteMinusOneClient
import com.casipong.worshiphim.music.core.network.StreamUrlCache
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
import java.io.File

sealed interface MinusOneJobState {
    data object Idle : MinusOneJobState
    data class Preparing(val trackId: String, val progress: Float) : MinusOneJobState
    data class Ready(val trackId: String, val stemFile: File) : MinusOneJobState
    data class Error(
        val trackId: String,
        val message: String,
        val isQuotaExceeded: Boolean = false
    ) : MinusOneJobState
}

class MinusOneProcessor(
    private val context: Context,
    private val stemCache: AudioStemCache,
    private val savedTrackDao: SavedTrackDao,
    private val streamDataSource: WorshipStreamDataSource,
    private val remoteClient: RemoteMinusOneClient,
    private val catalogRepository: MinusOneCatalogRepository? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private var prefetchJob: Job? = null
    private var prefetchTrackId: String? = null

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
            scope.launch { catalogRepository?.recordSeparatedTrack(track) }
            _jobState.value = MinusOneJobState.Ready(track.id, stemCache.getCachedStemFile(track.id))
            return
        }

        prefetchJob?.cancel()
        activeJob?.cancel()
        _jobState.value = MinusOneJobState.Preparing(track.id, 0f)
        activeJob = scope.launch {
            var tempDownloadedSrc: File? = null
            var tempStem: File? = null
            try {
                val sharedKey = resolveSharedKey(track)
                if (sharedKey != null) {
                    val sharedHit = remoteClient.tryDownloadSharedStem(
                        sharedTrackKey = sharedKey,
                        tempFileForExt = { e -> stemCache.createTempStemFile(track.id, e).also { tempStem = it } },
                        onProgress = { p -> _jobState.value = MinusOneJobState.Preparing(track.id, p) }
                    )
                    if (sharedHit != null) {
                        val finished = stemCache.commitTempStem(track.id, sharedHit.first, sharedHit.second)
                            .also { tempStem = null }
                        catalogRepository?.recordSeparatedTrack(track)
                        _jobState.value = MinusOneJobState.Ready(track.id, finished)
                        return@launch
                    }
                }

                val sourceUri = MinusOneSourceFetcher.resolveSourceUri(
                    context, track, savedTrackDao, streamDataSource
                ) ?: error("No playable source available for Minus-One")
                Log.i(TAG, "Preparing Minus-One for ${track.id}, source=${sourceUri.take(60)}")
                val uploadId = sharedKey ?: track.id
                val localFile = MinusOneSourceFetcher.resolveLocalUploadFile(
                    context = context,
                    trackId = uploadId,
                    sourceUri = sourceUri,
                    onProgress = { p -> _jobState.value = MinusOneJobState.Preparing(track.id, p) },
                    onTempCreated = { tempDownloadedSrc = it }
                )
                val (dst, ext) = remoteClient.separateToStem(
                    sourceFile = localFile,
                    tempFileForExt = { e -> stemCache.createTempStemFile(track.id, e).also { tempStem = it } },
                    onProgress = { p -> _jobState.value = MinusOneJobState.Preparing(track.id, p) }
                )
                val finishedFile = stemCache.commitTempStem(track.id, dst, ext).also { tempStem = null }
                catalogRepository?.recordSeparatedTrack(track)
                _jobState.value = MinusOneJobState.Ready(track.id, finishedFile)
            } catch (ce: CancellationException) {
                _jobState.value = MinusOneJobState.Idle
                throw ce
            } catch (t: Throwable) {
                val msg = t.message ?: "Unable to prepare Minus-One instrumental"
                val quotaHit = isQuotaLimitMessage(msg)
                Log.e(TAG, "Minus-One failed for ${track.id} (quota=$quotaHit): $msg", t)
                _jobState.value = MinusOneJobState.Error(
                    trackId = track.id,
                    message = msg,
                    isQuotaExceeded = quotaHit
                )
            } finally {
                runCatching { tempDownloadedSrc?.delete() }
                runCatching { tempStem?.delete() }
            }
        }
    }

    fun preSeparateInBackground(track: WorshipTrack) {
        if (track.isLiveRadio || stemCache.hasCachedStem(track.id) || activeJob?.isActive == true) return
        if (prefetchTrackId == track.id && prefetchJob?.isActive == true) return
        prefetchJob?.cancel()
        prefetchTrackId = track.id
        prefetchJob = scope.launch {
            var srcTmp: File? = null
            var stemTmp: File? = null
            try {
                val uri = MinusOneSourceFetcher.resolveSourceUri(
                    context, track, savedTrackDao, streamDataSource
                ) ?: return@launch
                val localFile = MinusOneSourceFetcher.resolveLocalUploadFile(
                    context = context,
                    trackId = track.id,
                    sourceUri = uri,
                    onProgress = {},
                    onTempCreated = { srcTmp = it }
                )
                val (dst, ext) = remoteClient.separateToStem(
                    sourceFile = localFile,
                    tempFileForExt = { e -> stemCache.createTempStemFile(track.id, e).also { stemTmp = it } },
                    onProgress = {}
                )
                stemCache.commitTempStem(track.id, dst, ext).also { stemTmp = null }
                Log.i(TAG, "Pre-separated next track: ${track.id}")
            } catch (_: Throwable) {
            } finally {
                runCatching { srcTmp?.delete() }
                runCatching { stemTmp?.delete() }
            }
        }
    }

    fun cancel() {
        activeJob?.cancel()
        prefetchJob?.cancel()
        activeJob = null
        prefetchJob = null
        _jobState.value = MinusOneJobState.Idle
    }

    private fun resolveSharedKey(track: WorshipTrack): String? {
        if (track.isLocal || track.isLiveRadio) return null
        val vid = StreamUrlCache.extractVideoId(track.streamUrl)
        if (!vid.isNullOrBlank()) return "yt-$vid"
        return track.id.takeIf { it.startsWith("yt-") }
    }

    private fun isQuotaLimitMessage(msg: String): Boolean =
        msg.contains("ZeroGPU quota", ignoreCase = true) ||
            msg.contains("exceeded your", ignoreCase = true) ||
            msg.contains("free ZeroGPU", ignoreCase = true) ||
            msg.contains("HTTP 429", ignoreCase = true) ||
            msg.contains("Try again in", ignoreCase = true)

    companion object {
        private const val TAG = "MinusOne"
    }
}
