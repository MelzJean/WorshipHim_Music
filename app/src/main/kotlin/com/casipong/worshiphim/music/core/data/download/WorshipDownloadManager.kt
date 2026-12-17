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
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

sealed interface DownloadStatus {
    data object Queued : DownloadStatus
    data class Downloading(val progress: Float) : DownloadStatus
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

    fun enqueueDownload(track: WorshipTrack) {
        if (track.isLiveRadio) {
            setStatus(track.id, DownloadStatus.Failed("Live radio cannot be downloaded"))
            return
        }
        setStatus(track.id, DownloadStatus.Queued)
        scope.launch { performDownload(track) }
    }

    private suspend fun performDownload(track: WorshipTrack) {
        val settings = settingsRepository.settingsFlow.first()
        if (settings.downloadWifiOnly && qualityResolver.networkType.value != ActiveNetworkType.WIFI) {
            setStatus(track.id, DownloadStatus.Failed("Wi-Fi required for downloads"))
            return
        }
        val rawUrl = track.streamUrl.trim()
        val url = if (com.casipong.worshiphim.music.core.network.WorshipStreamDataSource.isStreamPageUrl(rawUrl)) {
            streamDataSource.resolvePlayableAudioUrl(rawUrl).orEmpty()
        } else rawUrl
        if (url.isBlank()) {
            setStatus(track.id, DownloadStatus.Failed("No downloadable stream available"))
            return
        }
        val ext = if (settings.downloadQualityIndex == 0 && url.contains("flac", ignoreCase = true)) "flac" else "mp3"
        val safeName = track.title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(48).ifBlank { track.id }
        val fileName = "${safeName}_${track.id.takeLast(6)}.$ext"

        runCatching {
            val target = openTargetOutput(settings.downloadDirectoryUri, fileName, if (ext == "flac") "audio/flac" else "audio/mpeg")
                ?: error("Unable to create download file")

            var totalBytes = 0L
            httpClient.prepareGet(url).execute { response ->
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

            if (savedTrackDao.getById(track.id) == null) {
                savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
            }
            savedTrackDao.updateDownload(
                id = track.id,
                localUri = target.first,
                downloadedAt = System.currentTimeMillis(),
                fileSizeBytes = totalBytes
            )
            cacheLyricsIfNeeded(track, settings.autoDownloadLyrics)
            setStatus(track.id, DownloadStatus.Completed(target.first, totalBytes))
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
