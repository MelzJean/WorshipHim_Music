package com.casipong.worshiphim.music.core.audio

import android.content.Context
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

private const val FADE_STEP_MS = 50L

internal class PlaybackTransitionHelper(
    private val context: Context,
    private val scope: CoroutineScope,
    private val qualityResolver: NetworkQualityResolver,
    private val savedTrackDao: SavedTrackDao,
    private val streamDataSource: WorshipStreamDataSource
) {
    private var crossfadeJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pendingFadeInMs: Long = 0L

    val isCrossfading: Boolean get() = crossfadeJob?.isActive == true
    val hasPendingFadeIn: Boolean get() = pendingFadeInMs > 0L

    fun reset(controller: MediaController?, clearPendingFadeIn: Boolean = true) {
        crossfadeJob?.cancel()
        crossfadeJob = null
        if (clearPendingFadeIn) {
            pendingFadeInMs = 0L
            controller?.volume = 1.0f
        }
    }

    fun applyPendingFadeIn(controller: MediaController, autoPlay: Boolean) {
        val fadeInMs = pendingFadeInMs.also { pendingFadeInMs = 0L }
        if (fadeInMs > 0L && autoPlay) {
            crossfadeJob = launchFadeIn(controller, fadeInMs)
        } else {
            controller.volume = 1.0f
        }
    }

    fun maybeStartCrossfade(
        controller: MediaController,
        posMs: Long,
        durMs: Long,
        settings: UserSettings,
        currentTrack: WorshipTrack?,
        queue: List<WorshipTrack>,
        repeatMode: Int,
        shuffleEnabled: Boolean,
        playedIds: Set<String>,
        onAdvance: () -> Unit
    ) {
        if (!controller.isPlaying || settings.crossfadeSeconds <= 0f || durMs <= 1_000L || isCrossfading) return
        if (resolveNextAutoTrack(queue, currentTrack?.id, repeatMode, shuffleEnabled, playedIds) == null) return
        val fadeMs = (settings.crossfadeSeconds * 1000L).toLong().coerceAtMost(durMs / 2)
        val remainingMs = durMs - posMs
        if (remainingMs in 1L..fadeMs) {
            crossfadeJob = launchFadeOut(controller, remainingMs) {
                pendingFadeInMs = (fadeMs / 2L).coerceAtLeast(300L)
                onAdvance()
            }
        }
    }

    fun syncGaplessIfReady(
        controller: MediaController?,
        currentTrack: WorshipTrack?,
        queue: List<WorshipTrack>,
        repeatMode: Int,
        shuffleEnabled: Boolean,
        playedIds: Set<String>,
        settings: UserSettings
    ) {
        if (controller == null || controller.playbackState != Player.STATE_READY) return
        val shouldQueueGapless = settings.gaplessEnabled &&
            settings.crossfadeSeconds <= 0f &&
            currentTrack != null &&
            !currentTrack.isLiveRadio
        val currentIdx = controller.currentMediaItemIndex.coerceAtLeast(0)
        if (!shouldQueueGapless) {
            while (controller.mediaItemCount > currentIdx + 1) {
                controller.removeMediaItem(controller.mediaItemCount - 1)
            }
            return
        }
        if (controller.mediaItemCount > currentIdx + 1) return
        val currentId = currentTrack?.id ?: return
        val nextTrack = resolveNextAutoTrack(queue, currentId, repeatMode, shuffleEnabled, playedIds) ?: return
        if (nextTrack.id == currentId || nextTrack.isLiveRadio) return

        scope.launch {
            val resolved = qualityResolver.resolveStream(nextTrack, settings)
            val cached = streamDataSource.getCachedAudioUrls(resolved.url)
            val urls = if (!cached.isNullOrEmpty()) {
                cached
            } else {
                withContext(Dispatchers.IO) {
                    resolvePlayableUrisAction(context, nextTrack, resolved.url, savedTrackDao, streamDataSource)
                }
            }
            val primary = urls.firstOrNull() ?: return@launch
            val activeItem = controller.currentMediaItem ?: return@launch
            if (activeItem.mediaId != currentId) return@launch
            if (controller.mediaItemCount > controller.currentMediaItemIndex.coerceAtLeast(0) + 1) return@launch
            controller.addMediaItem(
                buildExoMediaItem(nextTrack, primary, streamDataSource.getCachedMimeType(nextTrack.streamUrl, primary))
            )
        }
    }

    fun scheduleSleepTimer(index: Int, controller: MediaController?, onReset: suspend () -> Unit) {
        sleepTimerJob?.cancel()
        val mins = when (index) { 1 -> 15L; 2 -> 30L; else -> return }
        sleepTimerJob = scope.launch { delay(mins * 60_000L); controller?.pause(); onReset() }
    }

    fun fadeOutAndPause(controller: MediaController, fadeDurationMs: Long = 1_500L) {
        crossfadeJob?.cancel()
        crossfadeJob = launchFadeOut(controller, fadeDurationMs) {
            controller.pause()
            controller.volume = 1.0f
        }
    }

    private fun launchFadeOut(controller: MediaController, fadeDurationMs: Long, onFadeComplete: () -> Unit): Job =
        scope.launch {
            val safeFadeMs = fadeDurationMs.coerceAtLeast(250L)
            val steps = (safeFadeMs / FADE_STEP_MS).toInt().coerceAtLeast(4)
            val startVolume = controller.volume.coerceIn(0f, 1f)
            for (step in 1..steps) {
                if (!controller.isPlaying) {
                    controller.volume = 1.0f
                    return@launch
                }
                val fraction = 1f - (step.toFloat() / steps.toFloat())
                controller.volume = (startVolume * fraction).coerceIn(0f, 1f)
                delay(FADE_STEP_MS)
            }
            controller.volume = 0f
            onFadeComplete()
        }

    private fun launchFadeIn(controller: MediaController, fadeDurationMs: Long): Job =
        scope.launch {
            val safeFadeMs = fadeDurationMs.coerceIn(300L, 2_500L)
            val steps = (safeFadeMs / FADE_STEP_MS).toInt().coerceAtLeast(4)
            controller.volume = 0f
            for (step in 1..steps) {
                controller.volume = (step.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                delay(FADE_STEP_MS)
            }
            controller.volume = 1.0f
        }
}
