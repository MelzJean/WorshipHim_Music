package com.casipong.worshiphim.music.core.audio

import android.content.Context
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.MultiSourceStreamExtractor
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun handlePlayerErrorAction(
    error: PlaybackException,
    controller: MediaController?,
    track: WorshipTrack?,
    activeCandidateUrls: List<String>,
    activeCandidateIndex: Int,
    retriedFreshExtract: Boolean,
    retriedAlternateSearch: Boolean,
    context: Context,
    savedTrackDao: SavedTrackDao,
    streamDataSource: WorshipStreamDataSource,
    scope: CoroutineScope,
    onRetryCandidate: (Int, String) -> Unit,
    onFreshStreamsReady: (List<String>) -> Unit,
    onMarkRetried: () -> Unit,
    onMarkAlternateRetried: () -> Unit,
    onError: (String) -> Unit
) {
    if (controller != null && track != null && isRetryableStreamError(error)) {
        val failedUrl = activeCandidateUrls.getOrNull(activeCandidateIndex)
        val failedMime = failedUrl?.let(MultiSourceStreamExtractor::inferAudioMimeType)
        val isFormatError = isFormatOrDecodingError(error)
        val isGoneError = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        val nextIdx = activeCandidateIndex + 1
        val maxRetries = minOf(activeCandidateUrls.size, 6)
        if (isFormatError) {
            val altIdx = (nextIdx until maxRetries).firstOrNull { idx ->
                val candMime = MultiSourceStreamExtractor.inferAudioMimeType(activeCandidateUrls[idx])
                candMime != null && candMime != failedMime
            }
            if (altIdx != null) {
                onRetryCandidate(altIdx, activeCandidateUrls[altIdx])
                return
            }
        } else if (!isGoneError && nextIdx < maxRetries) {
            onRetryCandidate(nextIdx, activeCandidateUrls[nextIdx])
            return
        }
        if (!retriedFreshExtract && (isLocalPlayableUri(track.streamUrl) || (failedUrl != null && isLocalPlayableUri(failedUrl)))) {
            onMarkRetried()
            scope.launch {
                val fresh = withContext(Dispatchers.IO) {
                    if (failedUrl != null && isLocalPlayableUri(failedUrl)) {
                        validateOrClearOfflineUri(context, track.id, failedUrl, savedTrackDao)
                    }
                    savedTrackDao.clearDownload(track.id)
                    resolvePlayableUrisAction(context, track, "", savedTrackDao, streamDataSource, forceRefresh = true)
                }
                if (fresh.isNotEmpty()) onFreshStreamsReady(fresh) else onError(friendlyPlaybackError(error))
            }
            return
        }
        if (!retriedFreshExtract && !isLocalPlayableUri(track.streamUrl)) {
            onMarkRetried()
            if (WorshipStreamDataSource.isStreamPageUrl(track.streamUrl)) {
                streamDataSource.evictStreamCache(track.streamUrl)
            }
            scope.launch {
                val fresh = withContext(Dispatchers.IO) {
                    val urlHint = if (WorshipStreamDataSource.isStreamPageUrl(track.streamUrl)) track.streamUrl else ""
                    resolvePlayableUrisAction(context, track, urlHint, savedTrackDao, streamDataSource, forceRefresh = true)
                }
                val reordered = when {
                    isFormatError && failedMime != null -> {
                        val diff = fresh.filter { MultiSourceStreamExtractor.inferAudioMimeType(it) != failedMime }
                        val same = fresh.filter { MultiSourceStreamExtractor.inferAudioMimeType(it) == failedMime && it != failedUrl }
                        diff + same
                    }
                    failedUrl != null && fresh.firstOrNull() == failedUrl && fresh.size > 1 -> fresh.drop(1) + failedUrl
                    else -> fresh
                }
                if (reordered.isNotEmpty()) {
                    onFreshStreamsReady(reordered)
                } else if (nextIdx < maxRetries) {
                    onRetryCandidate(nextIdx, activeCandidateUrls[nextIdx])
                } else {
                    onError(friendlyPlaybackError(error))
                }
            }
            return
        }
        if (nextIdx < maxRetries) {
            onRetryCandidate(nextIdx, activeCandidateUrls[nextIdx])
            return
        }
        if (!retriedAlternateSearch && !track.isLocal && !track.isLiveRadio) {
            onMarkAlternateRetried()
            scope.launch {
                val alt = withContext(Dispatchers.IO) { resolveAlternateStreamUrlsAction(track, streamDataSource) }
                if (alt.isNotEmpty()) onFreshStreamsReady(alt) else onError(friendlyPlaybackError(error))
            }
            return
        }
    }
    onError(friendlyPlaybackError(error))
}
