package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.PlaybackException
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

internal fun CoroutineScope.toggleLikeAction(
    track: WorshipTrack,
    savedTrackDao: SavedTrackDao,
    downloadManager: WorshipDownloadManager,
    settings: UserSettings
) {
    launch(Dispatchers.IO) {
        val existing = savedTrackDao.getById(track.id)
        val nextFavorite = !(existing?.isFavorite ?: false)
        if (existing == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track, isFavorite = nextFavorite))
        } else {
            savedTrackDao.setFavorite(track.id, nextFavorite)
        }
        if (nextFavorite && settings.autoDownloadLiked && existing?.localUri.isNullOrBlank()) {
            downloadManager.enqueueDownload(track)
        }
    }
}

internal fun CoroutineScope.recordPlayHistoryAction(
    track: WorshipTrack,
    savedTrackDao: SavedTrackDao
) {
    launch(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = savedTrackDao.getById(track.id)
        if (existing == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track, lastPlayedAt = now))
        } else {
            savedTrackDao.updateLastPlayed(track.id, now)
        }
    }
}

internal suspend fun resolveReadableOfflineUriAction(
    context: Context,
    trackId: String,
    savedTrackDao: SavedTrackDao
): String? {
    val uriString = savedTrackDao.getById(trackId)?.localUri?.takeIf { it.isNotBlank() } ?: return null
    val uri = Uri.parse(uriString)
    val readable = when (uri.scheme) {
        "file" -> uri.path?.let { File(it).canRead() } == true
        else -> runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }
    return if (readable) uriString else null
}

internal fun friendlyPlaybackError(error: PlaybackException): String {
    val detail = error.cause?.message?.takeIf { it.isNotBlank() }
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Network issue while loading this track. Please try again."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "This stream is unavailable right now. Please try another track."
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED -> "This audio format couldn't be played on this device."
        else -> detail ?: "Playback failed. Please try again."
    }
}
