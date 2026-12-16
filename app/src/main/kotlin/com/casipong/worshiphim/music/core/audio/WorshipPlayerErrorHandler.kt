package com.casipong.worshiphim.music.core.audio

import android.content.Context
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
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
    context: Context,
    savedTrackDao: SavedTrackDao,
    streamDataSource: WorshipStreamDataSource,
    scope: CoroutineScope,
    onRetryCandidate: (Int, String) -> Unit,
    onFreshStreamsReady: (List<String>) -> Unit,
    onMarkRetried: () -> Unit,
    onError: (String) -> Unit
) {
    if (controller != null && track != null && isRetryableStreamError(error)) {
        val isFormatOrGoneError = error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        val nextIdx = activeCandidateIndex + 1
        val maxRetries = minOf(activeCandidateUrls.size, 6)
        if (!isFormatOrGoneError && nextIdx < maxRetries) {
            onRetryCandidate(nextIdx, activeCandidateUrls[nextIdx])
            return
        }
        val failedUrl = activeCandidateUrls.getOrNull(activeCandidateIndex)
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
        if (!retriedFreshExtract && !isLocalPlayableUri(track.streamUrl) && WorshipStreamDataSource.isStreamPageUrl(track.streamUrl)) {
            onMarkRetried()
            streamDataSource.evictStreamCache(track.streamUrl)
            scope.launch {
                val fresh = withContext(Dispatchers.IO) {
                    resolvePlayableUrisAction(context, track, track.streamUrl, savedTrackDao, streamDataSource, forceRefresh = true)
                }
                val reordered = if (failedUrl != null && fresh.firstOrNull() == failedUrl && fresh.size > 1) {
                    fresh.drop(1) + failedUrl
                } else {
                    fresh
                }
                if (reordered.isNotEmpty()) onFreshStreamsReady(reordered) else onError(friendlyPlaybackError(error))
            }
            return
        }
        if (nextIdx < maxRetries) {
            onRetryCandidate(nextIdx, activeCandidateUrls[nextIdx])
            return
        }
    }
    onError(friendlyPlaybackError(error))
}
