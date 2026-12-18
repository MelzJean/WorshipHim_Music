package com.casipong.worshiphim.music.core.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BUFFERING_WATCHDOG_TIMEOUT_MS = 12_000L

internal class PlaybackWatchdogController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val qualityResolver: NetworkQualityResolver,
    private val savedTrackDao: SavedTrackDao,
    private val streamDataSource: WorshipStreamDataSource,
    private val currentTrackProvider: () -> WorshipTrack?
) {
    private var bufferingWatchdogJob: Job? = null
    private var retriedBufferingTimeout: Boolean = false
    @Volatile
    var pendingExternalPause: Boolean = false
        private set

    fun onExternalPauseRequested() {
        pendingExternalPause = true
        bufferingWatchdogJob?.cancel()
    }

    fun clearPendingPause() {
        pendingExternalPause = false
    }

    fun onPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) pendingExternalPause = false else bufferingWatchdogJob?.cancel()
    }

    fun resetForNewTrack(clearPause: Boolean = false) {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
        retriedBufferingTimeout = false
        if (clearPause) pendingExternalPause = false
    }

    fun onMediaItemTransition(
        mediaItem: MediaItem?,
        track: WorshipTrack,
        settings: UserSettings,
        onResolved: (WorshipTrack, List<String>) -> Unit
    ) {
        resetForNewTrack()
        val uriString = mediaItem?.localConfiguration?.uri?.toString().orEmpty().trim()
        val needsResolve = uriString.isEmpty() ||
            WorshipStreamDataSource.isStreamPageUrl(uriString) ||
            (isLocalPlayableUri(uriString) && !isLocalUriReadable(context, normalizePlayableUri(uriString)))
        if (!needsResolve) return

        scope.launch {
            val resolved = qualityResolver.resolveStream(track, settings)
            val urls = withContext(Dispatchers.IO) {
                resolvePlayableUrisAction(context, track, resolved.url, savedTrackDao, streamDataSource)
            }
            if (currentTrackProvider()?.id == track.id && urls.isNotEmpty()) {
                onResolved(track, urls)
            }
        }
    }

    fun onPlaybackStateChanged(
        controller: MediaController,
        playbackState: Int,
        queue: List<WorshipTrack>,
        settings: UserSettings,
        previousPrefetchJob: Job?,
        onPrefetchJobUpdated: (Job?) -> Unit,
        onFreshResolved: (WorshipTrack, List<String>) -> Unit,
        onSkipNext: () -> Unit,
        onAutoAdvance: () -> Unit
    ) {
        when (playbackState) {
            Player.STATE_BUFFERING -> {
                val track = currentTrackProvider()
                if (controller.playWhenReady && track != null && bufferingWatchdogJob?.isActive != true) {
                    bufferingWatchdogJob = startWatchdog(controller, track, onFreshResolved, onSkipNext)
                }
            }
            Player.STATE_READY -> {
                resetForNewTrack()
                val nextJob = prefetchNextTrack(queue, currentTrackProvider()?.id, settings, previousPrefetchJob)
                onPrefetchJobUpdated(nextJob)
            }
            Player.STATE_ENDED -> {
                bufferingWatchdogJob?.cancel()
                bufferingWatchdogJob = null
                onAutoAdvance()
            }
            else -> {
                bufferingWatchdogJob?.cancel()
                bufferingWatchdogJob = null
            }
        }
    }

    private fun startWatchdog(
        controller: MediaController,
        track: WorshipTrack,
        onFreshResolved: (WorshipTrack, List<String>) -> Unit,
        onSkipNext: () -> Unit
    ): Job = scope.launch {
        delay(BUFFERING_WATCHDOG_TIMEOUT_MS)
        if (currentTrackProvider()?.id != track.id) return@launch
        if (controller.playbackState != Player.STATE_BUFFERING || !controller.playWhenReady) return@launch

        if (!retriedBufferingTimeout) {
            retriedBufferingTimeout = true
            val fresh = withContext(Dispatchers.IO) {
                if (WorshipStreamDataSource.isStreamPageUrl(track.streamUrl)) {
                    streamDataSource.evictStreamCache(track.streamUrl)
                }
                resolvePlayableUrisAction(context, track, track.streamUrl, savedTrackDao, streamDataSource, forceRefresh = true)
            }
            if (currentTrackProvider()?.id != track.id) return@launch
            if (fresh.isNotEmpty()) onFreshResolved(track, fresh) else onSkipNext()
        } else {
            onSkipNext()
        }
    }

    private fun prefetchNextTrack(
        queue: List<WorshipTrack>,
        currentTrackId: String?,
        settings: UserSettings,
        previousJob: Job?
    ): Job? {
        if (queue.size <= 1 || currentTrackId == null) return previousJob
        val currentIdx = queue.indexOfFirst { it.id == currentTrackId }
        val nextTrack = queue.getOrNull(currentIdx + 1) ?: return previousJob
        previousJob?.cancel()
        return scope.launch(Dispatchers.IO) {
            val resolved = qualityResolver.resolveStream(nextTrack, settings)
            resolvePlayableUrisAction(context, nextTrack, resolved.url, savedTrackDao, streamDataSource)
        }
    }

    fun handlePlayPause(
        controller: MediaController?,
        currentTrack: WorshipTrack?,
        queue: List<WorshipTrack>,
        restoredSeekMs: Long,
        onClearRestoredSeek: () -> Unit,
        onLoadQueue: (List<WorshipTrack>, WorshipTrack, Long) -> Unit
    ) {
        if (controller == null || controller.mediaItemCount == 0) {
            val track = currentTrack ?: return
            onClearRestoredSeek()
            onLoadQueue(queue.ifEmpty { listOf(track) }, track, restoredSeekMs)
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            clearPendingPause()
            if (controller.playerError != null) {
                val track = currentTrack ?: return
                onLoadQueue(queue.ifEmpty { listOf(track) }, track, controller.currentPosition.coerceAtLeast(0L))
                return
            }
            if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) {
                if (controller.playbackState == Player.STATE_ENDED) controller.seekTo(0L)
                controller.prepare()
            }
            controller.play()
        }
    }
}
