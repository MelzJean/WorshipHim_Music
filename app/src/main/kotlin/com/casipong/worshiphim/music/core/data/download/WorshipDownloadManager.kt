package com.casipong.worshiphim.music.core.data.download

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import com.casipong.worshiphim.music.core.audio.ActiveNetworkType
import com.casipong.worshiphim.music.core.audio.NetworkQualityResolver
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.LrcLibDataSource
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

sealed interface DownloadStatus {
    data object Queued : DownloadStatus
    data class Downloading(val progress: Float) : DownloadStatus
    data class Paused(val progress: Float) : DownloadStatus
    data class Completed(val localUri: String, val fileSizeBytes: Long) : DownloadStatus
    data class Failed(val reason: String) : DownloadStatus
}

class WorshipDownloadManager(
    private val context: Context,
    private val httpClient: HttpClient,
    private val savedTrackDao: SavedTrackDao,
    private val settingsRepository: SettingsRepository,
    private val qualityResolver: NetworkQualityResolver,
    private val lyricsDataSource: LrcLibDataSource,
    private val streamDataSource: com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _downloadStates = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadStatus>> = _downloadStates.asStateFlow()
    private val _queuedTracks = MutableStateFlow<Map<String, WorshipTrack>>(emptyMap())
    val queuedTracks: StateFlow<Map<String, WorshipTrack>> = _queuedTracks.asStateFlow()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    fun enqueueDownload(track: WorshipTrack) {
        _queuedTracks.update { it + (track.id to track) }
        if (track.isLiveRadio) { setStatus(track.id, DownloadStatus.Failed("Live radio cannot be downloaded")); return }
        activeJobs.remove(track.id)?.cancel()
        setStatus(track.id, DownloadStatus.Queued)
        val job = scope.launch { performDownload(track) }
        activeJobs[track.id] = job
        job.invokeOnCompletion { activeJobs.remove(track.id, job) }
    }

    fun pauseDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        val prev = (_downloadStates.value[trackId] as? DownloadStatus.Downloading)?.progress ?: 0f
        setStatus(trackId, DownloadStatus.Paused(prev))
    }

    fun resumeDownload(trackId: String) { _queuedTracks.value[trackId]?.let(::enqueueDownload) }

    fun cancelDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        _downloadStates.update { it - trackId }
        _queuedTracks.update { it - trackId }
    }

    fun pauseAll() {
        _downloadStates.value.forEach { (id, st) ->
            if (st is DownloadStatus.Queued || st is DownloadStatus.Downloading) pauseDownload(id)
        }
    }

    fun resumeAll() {
        _downloadStates.value.forEach { (id, st) ->
            if (st is DownloadStatus.Paused || st is DownloadStatus.Failed) resumeDownload(id)
        }
    }

    fun clearCompletedStates() {
        val doneIds = _downloadStates.value.filterValues { it is DownloadStatus.Completed }.keys
        if (doneIds.isNotEmpty()) {
            _downloadStates.update { it - doneIds }
            _queuedTracks.update { it - doneIds }
        }
    }

    private suspend fun performDownload(track: WorshipTrack) {
        val settings = settingsRepository.settingsFlow.first()
        if (settings.downloadWifiOnly && qualityResolver.networkType.value != ActiveNetworkType.WIFI) {
            setStatus(track.id, DownloadStatus.Failed("Wi-Fi required for downloads"))
            return
        }
        val rawUrl = track.streamUrl.trim()
        val isPageUrl = WorshipStreamDataSource.isStreamPageUrl(rawUrl)
        val candidates = if (isPageUrl) {
            streamDataSource.resolvePlayableAudioUrls(rawUrl).ifEmpty {
                streamDataSource.resolvePlayableAudioUrls(rawUrl, forceRefresh = true)
            }
        } else {
            listOfNotNull(rawUrl.takeIf { it.isNotBlank() })
        }
        if (candidates.isEmpty()) {
            setStatus(track.id, DownloadStatus.Failed("No downloadable stream available"))
            return
        }
        val firstUrl = candidates.first()
        val ext = if (settings.downloadQualityIndex == 0 && firstUrl.contains("flac", ignoreCase = true)) "flac" else "mp3"
        val safeName = track.title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(48).ifBlank { track.id }
        val fileName = "${safeName}_${track.id.takeLast(6)}.$ext"

        runCatching {
            var totalBytes = 0L
            var savedUri = ""
            var lastError: Throwable? = null
            for (candidateUrl in candidates.take(4)) {
                totalBytes = 0L
                val attempt = runCatching {
                    httpClient.prepareGet(candidateUrl) {
                        header("User-Agent", NewPipeDownloader.BROWSER_USER_AGENT)
                    }.execute { response ->
                        if (!response.status.isSuccess()) error("HTTP ${response.status.value}")
                        val target = openTargetOutput(settings.downloadDirectoryUri, fileName, if (ext == "flac") "audio/flac" else "audio/mpeg")
                            ?: error("Unable to create download file")
                        savedUri = target.first
                        val contentLength = response.contentLength() ?: 0L
                        val channel = response.bodyAsChannel()
                        val buffer = ByteArray(16 * 1024)
                        target.second.use { out ->
                            while (!channel.isClosedForRead) {
                                val read = channel.readAvailable(buffer, 0, buffer.size)
                                if (read <= 0) break
                                out.write(buffer, 0, read)
                                totalBytes += read
                                val progress = if (contentLength > 0L) (totalBytes.toFloat() / contentLength).coerceIn(0f, 1f) else 0.5f
                                setStatus(track.id, DownloadStatus.Downloading(progress))
                            }
                            out.flush()
                        }
                    }
                    if (totalBytes <= 0L) error("Empty audio stream")
                }
                if (attempt.isSuccess) {
                    lastError = null
                    break
                } else {
                    lastError = attempt.exceptionOrNull()
                }
            }
            if (lastError != null) throw lastError

            if (savedTrackDao.getById(track.id) == null) {
                savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
            }
            savedTrackDao.updateDownload(
                id = track.id,
                localUri = savedUri,
                downloadedAt = System.currentTimeMillis(),
                fileSizeBytes = totalBytes
            )
            cacheLyricsIfNeeded(track, settings.autoDownloadLyrics)
            setStatus(track.id, DownloadStatus.Completed(savedUri, totalBytes))
        }.onFailure { err ->
            setStatus(track.id, DownloadStatus.Failed(err.message ?: "Download failed"))
        }
    }

    private fun openTargetOutput(treeUriString: String, fileName: String, mimeType: String): Pair<String, OutputStream>? {
        if (treeUriString.isNotBlank()) {
            val treeUri = Uri.parse(treeUriString)
            val dir = DocumentFile.fromTreeUri(context, treeUri)
            if (dir != null && dir.canWrite()) {
                dir.findFile(fileName)?.delete()
                val doc = dir.createFile(mimeType, fileName)
                if (doc != null) {
                    val stream = context.contentResolver.openOutputStream(doc.uri)
                    if (stream != null) return doc.uri.toString() to stream
                }
            }
        }
        val fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "WorshipHim").apply { mkdirs() }
        val file = File(fallbackDir, fileName)
        return Uri.fromFile(file).toString() to file.outputStream()
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        val existing = savedTrackDao.getById(trackId)
        if (existing != null && !existing.isLocal) {
            deleteLocalUri(existing.localUri)
        }
        savedTrackDao.clearDownload(trackId)
        _downloadStates.update { it - trackId }
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        savedTrackDao.getAllDownloaded().forEach { deleteLocalUri(it.localUri) }
        savedTrackDao.clearAllDownloads()
        _downloadStates.value = emptyMap()
    }

    suspend fun getTotalDownloadedBytes(): Long = withContext(Dispatchers.IO) {
        savedTrackDao.getAllDownloaded().sumOf { it.fileSizeBytes }
    }

    private fun deleteLocalUri(uriString: String) {
        if (uriString.isBlank()) return
        val uri = Uri.parse(uriString)
        runCatching {
            if (uri.scheme == "file") {
                uri.path?.let { File(it).delete() }
            } else {
                DocumentFile.fromSingleUri(context, uri)?.delete()
            }
        }
    }

    private suspend fun cacheLyricsIfNeeded(track: WorshipTrack, autoDownloadLyrics: Boolean) {
        if (!autoDownloadLyrics) return
        val existing = savedTrackDao.getById(track.id)
        if (!existing?.lyricsLrc.isNullOrBlank()) return
        val result = lyricsDataSource.fetchLyrics(track.artist, track.title) ?: return
        if (savedTrackDao.getById(track.id) == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
        }
        savedTrackDao.updateLyrics(track.id, result.syncedLyrics.orEmpty(), result.plainLyrics.orEmpty())
    }

    private fun setStatus(trackId: String, status: DownloadStatus) {
        _downloadStates.update { it + (trackId to status) }
    }
}
