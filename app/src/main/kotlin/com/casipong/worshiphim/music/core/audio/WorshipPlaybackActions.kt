package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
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
    preferenceStore: WorshipPreferenceStore? = null
) {
    launch(Dispatchers.IO) {
        val existing = savedTrackDao.getById(track.id)
        val nextFavorite = !(existing?.isFavorite ?: false)
        if (existing == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track, isFavorite = nextFavorite))
        } else {
            savedTrackDao.setFavorite(track.id, nextFavorite)
        }
        if (nextFavorite) {
            preferenceStore?.recordInteraction(track, weight = 2)
        }
        if (nextFavorite && settings.autoDownloadLiked && existing?.localUri.isNullOrBlank()) {
            downloadManager.enqueueDownload(track)
        }
    }
}

internal fun CoroutineScope.recordPlayHistoryAction(
    track: WorshipTrack,
    savedTrackDao: SavedTrackDao,
    preferenceStore: WorshipPreferenceStore? = null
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
    forceRefresh: Boolean = false
): List<String> {
    val readableOffline = resolveReadableOfflineUriAction(context, track.id, savedTrackDao)
    if (readableOffline != null) return listOf(readableOffline)

    val rawCandidate = rawStreamUrl.trim()
    if (rawCandidate.isNotBlank() && isLocalPlayableUri(rawCandidate)) {
        validateOrClearOfflineUri(context, track.id, rawCandidate, savedTrackDao)?.let { return listOf(it) }
    }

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
    if (fallbackCandidate.isBlank()) return emptyList()
    return if (WorshipStreamDataSource.isStreamPageUrl(fallbackCandidate)) {
        streamDataSource.resolvePlayableAudioUrls(fallbackCandidate, forceRefresh = forceRefresh)
    } else {
        listOf(fallbackCandidate)
    }
}

internal fun buildExoMediaItem(track: WorshipTrack, uriString: String, mimeType: String? = null): MediaItem {
    val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: MultiSourceStreamExtractor.inferAudioMimeType(uriString)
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

private val RETRYABLE_STREAM_ERRORS = setOf(
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED, PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED, PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED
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

internal fun CoroutineScope.recordPlaybackStatsAction(
    dao: com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao,
    track: WorshipTrack,
    monthKey: String,
    listenedMsDelta: Long,
    countAsPlay: Boolean
) {
    if (listenedMsDelta <= 0L && !countAsPlay) return
    launch(Dispatchers.IO) {
        val existing = dao.get(track.id, monthKey)
        val next = (existing ?: com.casipong.worshiphim.music.core.data.local.PlaybackHistoryEntity(
            trackId = track.id,
            monthKey = monthKey,
            title = track.title,
            artist = track.artist,
            artworkUrl = track.artworkUrl
        )).let {
            it.copy(
                title = track.title,
                artist = track.artist,
                artworkUrl = track.artworkUrl,
                playCount = it.playCount + if (countAsPlay) 1 else 0,
                totalListenedMs = (it.totalListenedMs + listenedMsDelta).coerceAtLeast(0L),
                lastPlayedAt = System.currentTimeMillis()
            )
        }
        dao.upsert(next)
    }
}

internal fun currentMonthKey(): String {
    val cal = java.util.Calendar.getInstance()
    val y = cal.get(java.util.Calendar.YEAR)
    val m = cal.get(java.util.Calendar.MONTH) + 1
    return "%04d-%02d".format(y, m)
}

internal suspend fun expandSmartQueueAction(
    seedTrack: WorshipTrack,
    poolTracks: List<WorshipTrack>,
    streamDataSource: WorshipStreamDataSource
): List<WorshipTrack> = withContext(Dispatchers.IO) {
    if (seedTrack.isLiveRadio) return@withContext listOf(seedTrack)
    val seedYear = seedTrack.releaseYear ?: 2025
    val eraQuery = "${seedTrack.artist} $seedYear worship".trim()
    coroutineScope {
        val relatedDeferred = async {
            runCatching {
                streamDataSource.getRelatedWorshipTracks(seedTrack.streamUrl, seedTrack.genre)
            }.getOrDefault(emptyList())
        }
        val eraDeferred = async {
            if (seedTrack.isLocal) emptyList()
            else runCatching {
                streamDataSource.searchWorshipTracks(
                    query = eraQuery,
                    genre = seedTrack.genre,
                    limit = 15
                )
            }.getOrDefault(emptyList())
        }
        val relatedTracks = relatedDeferred.await()
        val eraTracks = eraDeferred.await()
        val combinedPool = (poolTracks + eraTracks).distinctBy { it.id }
        val refinedUpNext = SmartQueueBuilder.buildUpNextQueue(
            seedTrack = seedTrack,
            poolTracks = combinedPool,
            relatedTracks = relatedTracks
        )
        listOf(seedTrack) + refinedUpNext
    }
}
