package com.casipong.worshiphim.music.core.data.download

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import com.casipong.worshiphim.music.core.audio.ActiveNetworkType
import com.casipong.worshiphim.music.core.audio.NetworkQualityResolver
import com.casipong.worshiphim.music.core.audio.isLocalPlayableUri
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.StreamUrlCache
import com.casipong.worshiphim.music.core.network.WorshipLyricsRepository
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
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
    @Suppress("UNUSED_PARAMETER") httpClient: HttpClient,
    private val savedTrackDao: SavedTrackDao,
    private val settingsRepository: SettingsRepository,
    private val qualityResolver: NetworkQualityResolver,
    private val lyricsRepository: WorshipLyricsRepository,
    private val streamDataSource: WorshipStreamDataSource
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trackConcurrency = Semaphore(3)
    private val _downloadStates = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadStatus>> = _downloadStates.asStateFlow()
    private val _queuedTracks = MutableStateFlow<Map<String, WorshipTrack>>(emptyMap())
    val queuedTracks: StateFlow<Map<String, WorshipTrack>> = _queuedTracks.asStateFlow()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    init {
        scope.launch { runCatching { resolveAppDownloadDir().listFiles()?.forEach { f -> if (f.isFile && f.name.startsWith(".part_") && f.name.endsWith(".tmp")) f.delete() } } }
    }

    fun enqueueDownload(track: WorshipTrack) {
        _queuedTracks.update { it + (track.id to track) }
        if (track.isLiveRadio) { setStatus(track.id, DownloadStatus.Failed("Live radio cannot be downloaded")); return }
        if (track.isLocal && isLocalPlayableUri(track.streamUrl)) { setStatus(track.id, DownloadStatus.Completed(track.streamUrl, 0L)); return }
        activeJobs.remove(track.id)?.cancel()
        setStatus(track.id, DownloadStatus.Queued)
        val job = scope.launch { trackConcurrency.withPermit { performDownload(track) } }
        activeJobs[track.id] = job
        job.invokeOnCompletion { activeJobs.remove(track.id, job) }
    }

    fun pauseDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        val prev = (_downloadStates.value[trackId] as? DownloadStatus.Downloading)?.progress ?: 0f
        setStatus(trackId, DownloadStatus.Paused(prev))
    }

    fun resumeDownload(trackId: String) { _queuedTracks.value[trackId]?.let(::enqueueDownload) }

    fun cancelDownload(trackId: String) { activeJobs.remove(trackId)?.cancel(); _downloadStates.update { it - trackId }; _queuedTracks.update { it - trackId } }

    fun pauseAll() = _downloadStates.value.forEach { (id, st) -> if (st is DownloadStatus.Queued || st is DownloadStatus.Downloading) pauseDownload(id) }

    fun resumeAll() = _downloadStates.value.forEach { (id, st) -> if (st is DownloadStatus.Paused || st is DownloadStatus.Failed) resumeDownload(id) }

    fun clearCompletedStates() {
        val doneIds = _downloadStates.value.filterValues { it is DownloadStatus.Completed }.keys
        if (doneIds.isNotEmpty()) { _downloadStates.update { it - doneIds }; _queuedTracks.update { it - doneIds } }
    }

    private suspend fun performDownload(track: WorshipTrack) {
        try {
            val settings = settingsRepository.settingsFlow.first()
            val net = qualityResolver.networkType.value
            if (net == ActiveNetworkType.OFFLINE) { setStatus(track.id, DownloadStatus.Failed("No internet connection")); return }
            if (settings.downloadWifiOnly && net != ActiveNetworkType.WIFI) {
                setStatus(track.id, DownloadStatus.Failed("Wi-Fi required (Settings → Downloads)")); return
            }
            setStatus(track.id, DownloadStatus.Downloading(0.01f))
            val rawUrl = resolveSourcePageOrDirectUrl(track)
            val isPageUrl = WorshipStreamDataSource.isStreamPageUrl(rawUrl)
            val hadCached = isPageUrl && streamDataSource.getCachedAudioUrls(rawUrl) != null
            val initialUrls = resolveCandidateUrls(rawUrl, isPageUrl, forceRefresh = false)
            if (initialUrls.isEmpty()) { setStatus(track.id, DownloadStatus.Failed("No downloadable stream available")); return }

            val firstAttempt = tryDownloadFromCandidates(track, rawUrl, initialUrls, settings)
            val result = if (firstAttempt.isSuccess || !isPageUrl || !hadCached) {
                firstAttempt
            } else {
                streamDataSource.evictStreamCache(rawUrl)
                val freshUrls = resolveCandidateUrls(rawUrl, isPageUrl = true, forceRefresh = true)
                if (freshUrls.isEmpty()) firstAttempt else tryDownloadFromCandidates(track, rawUrl, freshUrls, settings)
            }
            val (savedUri, totalBytes) = result.getOrThrow()

            if (savedTrackDao.getById(track.id) == null) savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
            savedTrackDao.updateDownload(track.id, savedUri, System.currentTimeMillis(), totalBytes)
            setStatus(track.id, DownloadStatus.Completed(savedUri, totalBytes))
            if (settings.autoDownloadLyrics) {
                scope.launch { runCatching { cacheLyricsIfNeeded(track) } }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            setStatus(track.id, DownloadStatus.Failed(err.message ?: "Download failed"))
        }
    }

    private suspend fun resolveSourcePageOrDirectUrl(track: WorshipTrack): String {
        val direct = track.streamUrl.trim().takeIf { it.isNotBlank() && !isLocalPlayableUri(it) }
        if (direct != null) return direct
        val saved = savedTrackDao.getById(track.id)?.streamUrl?.trim()?.takeIf { it.isNotBlank() && !isLocalPlayableUri(it) }
        return saved ?: StreamUrlCache.watchUrlFromTrackId(track.id)
    }

    private suspend fun resolveCandidateUrls(rawUrl: String, isPageUrl: Boolean, forceRefresh: Boolean): List<String> {
        if (rawUrl.isBlank()) return emptyList()
        return if (isPageUrl) {
            streamDataSource.resolvePlayableAudioUrls(rawUrl, forceRefresh = forceRefresh).ifEmpty {
                if (!forceRefresh) streamDataSource.resolvePlayableAudioUrls(rawUrl, forceRefresh = true) else emptyList()
            }
        } else listOf(rawUrl)
    }

    private suspend fun tryDownloadFromCandidates(
        track: WorshipTrack,
        rawUrl: String,
        candidates: List<String>,
        settings: UserSettings
    ): Result<Pair<String, Long>> {
        val storageDir = resolveAppDownloadDir()
        var lastError: Throwable? = null
        for (candidateUrl in candidates.take(4)) {
            val tempFile = File(storageDir, ".part_${track.id.hashCode()}_${System.nanoTime()}.tmp")
            val attempt = runCatching {
                val cachedMime = streamDataSource.getCachedMimeType(rawUrl, candidateUrl)
                val spec = FastStreamDownloader.resolveContainerSpec(candidateUrl, cachedMime, settings.downloadQualityIndex == 0)
                val safeName = track.title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(48).ifBlank { track.id }
                val fileName = "${safeName}_${track.id.takeLast(6)}.${spec.extension}"
                val bytes = FastStreamDownloader.downloadToTempFile(candidateUrl, tempFile) { p ->
                    setStatus(track.id, DownloadStatus.Downloading(p))
                }
                val finalUri = commitTempFile(tempFile, settings.downloadDirectoryUri, storageDir, fileName, spec.mimeType)
                finalUri to bytes
            }.onFailure { err ->
                tempFile.delete()
                if (err is CancellationException) throw err
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("Download failed"))
    }

    private fun resolveAppDownloadDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(context.filesDir, "Music")
        return File(base, "WorshipHim").apply { mkdirs() }
    }

    private fun commitTempFile(tempFile: File, treeUriString: String, storageDir: File, fileName: String, mimeType: String): String {
        if (treeUriString.isNotBlank()) {
            val safUri = runCatching {
                val dir = DocumentFile.fromTreeUri(context, Uri.parse(treeUriString))?.takeIf { it.canWrite() } ?: return@runCatching null
                dir.findFile(fileName)?.delete()
                val doc = dir.createFile(mimeType, fileName) ?: return@runCatching null
                context.contentResolver.openOutputStream(doc.uri)?.use { out ->
                    tempFile.inputStream().use { ins -> ins.copyTo(out, bufferSize = 128 * 1024) }
                    out.flush()
                } ?: return@runCatching null
                tempFile.delete()
                doc.uri.toString()
            }.getOrNull()
            if (safUri != null) return safUri
        }
        val dest = File(storageDir, fileName)
        if (dest.exists()) dest.delete()
        if (!tempFile.renameTo(dest)) {
            tempFile.copyTo(dest, overwrite = true)
            tempFile.delete()
        }
        return Uri.fromFile(dest).toString()
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        val existing = savedTrackDao.getById(trackId)
        if (existing != null && !existing.isLocal) deleteLocalUri(existing.localUri)
        savedTrackDao.clearDownload(trackId)
        _downloadStates.update { it - trackId }
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) { savedTrackDao.getAllDownloaded().forEach { deleteLocalUri(it.localUri) }; savedTrackDao.clearAllDownloads(); _downloadStates.value = emptyMap() }

    suspend fun getTotalDownloadedBytes(): Long = withContext(Dispatchers.IO) { savedTrackDao.getAllDownloaded().sumOf { it.fileSizeBytes } }

    private fun deleteLocalUri(uriString: String) {
        if (uriString.isBlank()) return
        val uri = Uri.parse(uriString)
        runCatching { if (uri.scheme == "file") uri.path?.let { File(it).delete() } else DocumentFile.fromSingleUri(context, uri)?.delete() }
    }

    private suspend fun cacheLyricsIfNeeded(track: WorshipTrack) {
        val existing = savedTrackDao.getById(track.id)
        if (!existing?.lyricsLrc.isNullOrBlank() || !existing?.lyricsPlain.isNullOrBlank()) return
        val result = lyricsRepository.fetchLyrics(track)
        if (!result.hasLyrics) return
        if (savedTrackDao.getById(track.id) == null) savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
        savedTrackDao.updateLyrics(track.id, if (result.isSynced) result.rawLyrics else "", if (result.isSynced) "" else result.rawLyrics)
    }

    fun enqueueMissingFavorites() {
        scope.launch { savedTrackDao.getAllFavorites().filter { !it.isLocal && !it.isLiveRadio && it.localUri.isBlank() }.forEach { enqueueDownload(it.toDomain()) } }
    }

    private fun setStatus(trackId: String, status: DownloadStatus) = _downloadStates.update { it + (trackId to status) }
}
