package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.Uri
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import java.io.File

internal const val MIN_VALID_OFFLINE_BYTES = 16_384L

data class PlaybackUiState(
    val currentTrack: WorshipTrack? = null,
    val queue: List<WorshipTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val qualityLabel: String = "Wi-Fi • Hi-Res"
)

fun isLocalPlayableUri(rawUri: String): Boolean {
    val trimmed = rawUri.trim()
    return trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("/")
}

fun normalizePlayableUri(rawUri: String): Uri {
    val trimmed = rawUri.trim()
    return if (trimmed.startsWith("/")) {
        Uri.fromFile(File(trimmed))
    } else {
        Uri.parse(trimmed)
    }
}

internal fun isLocalUriReadable(context: Context, uri: Uri): Boolean = when (uri.scheme) {
    "file" -> {
        val path = uri.path ?: ""
        path.isNotBlank() && File(path).let { it.exists() && it.canRead() && it.length() > MIN_VALID_OFFLINE_BYTES }
    }
    "content" -> runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
            val len = fd.length
            len < 0L || len > MIN_VALID_OFFLINE_BYTES
        } ?: false
    }.getOrDefault(false)
    else -> false
}

internal suspend fun validateOrClearOfflineUri(
    context: Context,
    trackId: String,
    uriString: String,
    savedTrackDao: SavedTrackDao
): String? {
    val uri = normalizePlayableUri(uriString)
    if (isLocalUriReadable(context, uri)) return uri.toString()
    if (uri.scheme == "file") {
        val path = uri.path?.takeIf { it.isNotBlank() }
        if (path != null) {
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
    }
    savedTrackDao.clearDownload(trackId)
    return null
}

internal suspend fun resolveAlternateStreamUrlsAction(
    track: WorshipTrack,
    streamDataSource: WorshipStreamDataSource
): List<String> {
    if (track.isLocal || track.isLiveRadio) return emptyList()
    val lowFallback = track.lowBitrateUrl.trim()
    if (lowFallback.isNotBlank() && lowFallback != track.streamUrl.trim() && !isLocalPlayableUri(lowFallback)) {
        val resolvedLow = if (WorshipStreamDataSource.isStreamPageUrl(lowFallback)) {
            streamDataSource.resolvePlayableAudioUrls(lowFallback)
        } else listOf(lowFallback)
        if (resolvedLow.isNotEmpty()) return resolvedLow
    }
    val cleanTitle = WorshipStreamDataSource.cleanWorshipTitle(track.title)
    if (cleanTitle.isBlank()) return emptyList()
    val queries = listOfNotNull(
        listOf(cleanTitle, track.artist).filter { it.isNotBlank() }.joinToString(" "),
        "$cleanTitle worship".takeIf { track.artist.isNotBlank() }
    ).distinct()
    for (query in queries) {
        val candidates = runCatching { streamDataSource.searchTracks(query) }.getOrDefault(emptyList())
        for (candidate in candidates.take(6)) {
            val url = candidate.streamUrl.trim()
            if (url.isBlank() || url == track.streamUrl.trim()) continue
            val resolved = if (WorshipStreamDataSource.isStreamPageUrl(url)) {
                streamDataSource.resolvePlayableAudioUrls(url)
            } else listOf(url)
            if (resolved.isNotEmpty() && !candidate.isLiveRadio) return resolved
        }
    }
    return emptyList()
}
