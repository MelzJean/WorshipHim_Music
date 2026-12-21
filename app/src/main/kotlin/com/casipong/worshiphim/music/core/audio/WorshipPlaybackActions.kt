package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.LikedSongsDeviceBackup
import com.casipong.worshiphim.music.core.data.local.RecentlyPlayedDeviceBackup
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.MultiSourceStreamExtractor
import com.casipong.worshiphim.music.core.network.StreamUrlCache
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun CoroutineScope.toggleLikeAction(
    track: WorshipTrack,
    savedTrackDao: SavedTrackDao,
    downloadManager: WorshipDownloadManager,
    settings: UserSettings,
    preferenceStore: WorshipPreferenceStore? = null,
    context: Context? = null
) {
    launch(Dispatchers.IO) {
        val existing = savedTrackDao.getById(track.id)
        val nextFavorite = !(existing?.isFavorite ?: false)
        if (existing == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track, isFavorite = nextFavorite))
        } else {
            savedTrackDao.setFavorite(track.id, nextFavorite)
        }
        if (context != null) {
            LikedSongsDeviceBackup.syncFavorites(context, savedTrackDao)
        }
        if (nextFavorite) {
            preferenceStore?.recordInteraction(track, weight = 2)
            if (settings.autoDownloadLiked && !track.isLocal && !track.isLiveRadio && existing?.localUri.isNullOrBlank()) {
                downloadManager.enqueueDownload(track)
            }
        }
    }
}

internal fun CoroutineScope.recordPlayHistoryAction(
    track: WorshipTrack,
    savedTrackDao: SavedTrackDao,
    preferenceStore: WorshipPreferenceStore? = null,
    context: Context? = null
) {
    preferenceStore?.recordInteraction(track, weight = 1)
    launch(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = savedTrackDao.getById(track.id)
        if (existing == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track, lastPlayedAt = now))
        } else {
            savedTrackDao.updateLastPlayed(track.id, now)
        }
        if (context != null) {
            RecentlyPlayedDeviceBackup.syncRecentlyPlayed(context, savedTrackDao)
        }
    }
}

internal suspend fun resolveReadableOfflineUriAction(
    context: Context,
    trackId: String,
    savedTrackDao: SavedTrackDao
): String? {
    val uriString = savedTrackDao.getById(trackId)?.localUri?.takeIf { it.isNotBlank() } ?: return null
    return validateOrClearOfflineUri(context, trackId, uriString, savedTrackDao)
}

internal suspend fun resolvePlayableUrisAction(
    context: Context,
    track: WorshipTrack,
    rawStreamUrl: String,
    savedTrackDao: SavedTrackDao,
    streamDataSource: WorshipStreamDataSource,
    forceRefresh: Boolean = false,
    isOffline: Boolean = false
): List<String> {
    val readableOffline = resolveReadableOfflineUriAction(context, track.id, savedTrackDao)
    if (readableOffline != null) return listOf(readableOffline)

    val rawCandidate = rawStreamUrl.trim()
    if (rawCandidate.isNotBlank() && isLocalPlayableUri(rawCandidate)) {
        validateOrClearOfflineUri(context, track.id, rawCandidate, savedTrackDao)?.let { return listOf(it) }
    }
    if (isOffline) return emptyList()

    val fallbackCandidate = when {
        rawCandidate.isNotBlank() && !isLocalPlayableUri(rawCandidate) -> rawCandidate
        else -> savedTrackDao.getById(track.id)?.streamUrl
            ?.trim()
            .orEmpty()
            .takeIf { it.isNotBlank() && !isLocalPlayableUri(it) }
            ?: StreamUrlCache.extractVideoId(track.id)
                ?.takeIf { it.length == 11 }
                ?.let { StreamUrlCache.toYouTubeWatchUrl(it) }
                .orEmpty()
    }
    if (fallbackCandidate.isBlank()) return resolveAlternateStreamUrlsAction(track, streamDataSource)
    val direct = if (WorshipStreamDataSource.isStreamPageUrl(fallbackCandidate)) {
        val hadCache = !forceRefresh && streamDataSource.getCachedAudioUrls(fallbackCandidate) != null
        streamDataSource.resolvePlayableAudioUrls(fallbackCandidate, forceRefresh = forceRefresh).ifEmpty {
            if (hadCache) streamDataSource.resolvePlayableAudioUrls(fallbackCandidate, forceRefresh = true) else emptyList()
        }
    } else listOf(fallbackCandidate)
    return direct.ifEmpty { resolveAlternateStreamUrlsAction(track, streamDataSource) }
}

internal fun buildExoMediaItem(track: WorshipTrack, uriString: String, mimeType: String? = null): MediaItem {
    val resolvedMime = if (isLocalPlayableUri(uriString)) null else {
        mimeType?.takeIf { it.isNotBlank() } ?: MultiSourceStreamExtractor.inferAudioMimeType(uriString)
    }
    val builder = MediaItem.Builder()
        .setMediaId(track.id)
        .setUri(normalizePlayableUri(uriString))
        .apply { if (resolvedMime != null) setMimeType(resolvedMime) }
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
                .setAlbumTitle(track.subtitle)
                .setArtworkUri(track.artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse)).build()
        )
    val start = track.clipStartMs; val end = track.clipEndMs
    if (start != null && end != null && end > start) {
        builder.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start).setEndPositionMs(end).build())
    }
    return builder.build()
}

internal fun isRetryableStreamError(error: PlaybackException): Boolean = error.errorCode in RETRYABLE_STREAM_ERRORS

internal fun isFormatOrDecodingError(error: PlaybackException): Boolean = error.errorCode in FORMAT_OR_DECODING_ERRORS

private val FORMAT_OR_DECODING_ERRORS = setOf(
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED, PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
)

private val RETRYABLE_STREAM_ERRORS = FORMAT_OR_DECODING_ERRORS + setOf(
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED
)

internal fun friendlyPlaybackError(error: PlaybackException): String {
    val detail = error.cause?.message?.takeIf { it.isNotBlank() }
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Network issue while loading this track. Please try again."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "This stream is unavailable right now. Please try another track."
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED -> "This audio stream format couldn't be played. Please try another track."
        else -> detail ?: "Playback failed. Please try again."
    }
}

internal fun resolveNextAutoTrack(
    queue: List<WorshipTrack>,
    currentId: String?,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    playedIds: Set<String>
): WorshipTrack? {
    if (queue.isEmpty()) return null
    val currentIdx = queue.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
    if (repeatMode == 1) return queue.getOrNull(currentIdx)
    if (shuffleEnabled) {
        val unplayed = queue.filter { it.id !in playedIds && it.id != currentId }
        val pool = unplayed.ifEmpty { queue.filter { it.id != currentId } }
        return pool.randomOrNull() ?: queue.firstOrNull()
    }
    val nextIdx = currentIdx + 1
    return when {
        nextIdx < queue.size -> queue[nextIdx]
        repeatMode == 2 -> queue.firstOrNull()
        else -> null
    }
}

internal suspend fun expandSmartQueueAction(
    seedTrack: WorshipTrack,
    poolTracks: List<WorshipTrack>,
    streamDataSource: WorshipStreamDataSource
): List<WorshipTrack> = withContext(Dispatchers.IO) {
    if (seedTrack.isLiveRadio) return@withContext listOf(seedTrack)
    val artistQuery = if (seedTrack.artist.isNotBlank()) "${seedTrack.artist} worship" else "${seedTrack.title} worship"
    coroutineScope {
        val relatedDeferred = async { runCatching { streamDataSource.getRelatedWorshipTracks(seedTrack.streamUrl, seedTrack.genre) }.getOrDefault(emptyList()) }
        val artistDeferred = async {
            if (seedTrack.isLocal) emptyList()
            else runCatching { streamDataSource.searchWorshipTracks(query = artistQuery, genre = seedTrack.genre, limit = 18) }.getOrDefault(emptyList())
        }
        val combinedPool = (artistDeferred.await() + poolTracks).distinctBy { it.id }
        listOf(seedTrack) + SmartQueueBuilder.buildUpNextQueue(seedTrack = seedTrack, poolTracks = combinedPool, relatedTracks = relatedDeferred.await())
    }
}
