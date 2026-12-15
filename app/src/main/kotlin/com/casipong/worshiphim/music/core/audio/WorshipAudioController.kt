package com.casipong.worshiphim.music.core.audio

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaybackUiState(
    val currentTrack: WorshipTrack? = null,
    val queue: List<WorshipTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val qualityLabel: String = "Wi-Fi • Hi-Res"
)

class WorshipAudioController(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val qualityResolver: NetworkQualityResolver,
    private val savedTrackDao: SavedTrackDao,
    private val playbackHistoryDao: PlaybackHistoryDao,
    private val downloadManager: WorshipDownloadManager,
    private val streamDataSource: WorshipStreamDataSource,
    private val preferenceStore: WorshipPreferenceStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _currentTrack = MutableStateFlow<WorshipTrack?>(null)
    val currentTrack: StateFlow<WorshipTrack?> = _currentTrack.asStateFlow()
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()
    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()
    private val _queue = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val queue: StateFlow<List<WorshipTrack>> = _queue.asStateFlow()
    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()
    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()
    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()
    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var latestSettings: UserSettings = UserSettings()
    private var sleepTimerJob: Job? = null
    private var progressJob: Job? = null
    private var pendingLoad: (() -> Unit)? = null
    private var activeCandidateUrls: List<String> = emptyList()
    private var activeCandidateIndex: Int = 0
    private var retriedFreshExtract: Boolean = false
    private val playedIds = linkedSetOf<String>()
    private var preResolvedNextId: String? = null
    private var preResolvedNextUrls: List<String> = emptyList()
    private val listenTracker = PlaybackListenTracker(playbackHistoryDao, scope)

    init {
        scope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                latestSettings = settings
                mediaController?.volume = 1.0f
                scheduleSleepTimer(settings.sleepTimerIndex)
            }
        }
        connect()
    }

    private fun connect() {
        if (mediaController != null) return
        val existing = controllerFuture
        if (existing != null && !existing.isDone && !existing.isCancelled) return
        val token = SessionToken(context, ComponentName(context, WorshipPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val controller = runCatching { future.get() }.getOrNull()
            if (controller == null) {
                controllerFuture = null; pendingLoad = null
                _playbackError.value = "Unable to start audio player. Please try again."
                return@addListener
            }
            mediaController = controller
            controller.volume = 1.0f
            controller.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                    _uiState.update { it.copy(isPlaying = isPlaying) }
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val matched = _queue.value.firstOrNull { it.id == mediaItem?.mediaId }
                        ?: _queue.value.getOrNull(controller.currentMediaItemIndex)
                    if (matched != null) {
                        _currentTrack.value = matched
                        _uiState.update { it.copy(currentTrack = matched) }
                        playedIds += matched.id
                        scope.recordPlayHistoryAction(matched, savedTrackDao, preferenceStore)
                    }
                    if (latestSettings.sleepTimerIndex == 3 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) controller.pause()
                }
                override fun onPlayerError(error: PlaybackException) { handlePlayerError(error) }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    publishProgress()
                    if (playbackState == Player.STATE_ENDED && _repeatMode.value != Player.REPEAT_MODE_ONE) {
                        autoAdvanceOnEnd()
                    }
                }
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) { publishProgress() }
            })
            startProgressTicker()
            pendingLoad?.invoke(); pendingLoad = null
        }, ContextCompat.getMainExecutor(context))
    }

    private fun autoAdvanceOnEnd() {
        listenTracker.flush(true)
        val pre = _queue.value.firstOrNull { it.id == preResolvedNextId && preResolvedNextUrls.isNotEmpty() }
        val next = pre ?: resolveNextAutoTrack(_queue.value, _currentTrack.value?.id, _repeatMode.value, _shuffleEnabled.value, playedIds.toSet()) ?: return
        loadQueue(queue = _queue.value, startTrack = next, autoPlay = true)
    }

    private fun handlePlayerError(error: PlaybackException) {
        val controller = mediaController
        val track = _currentTrack.value
        if (controller != null && track != null && isRetryableStreamError(error)) {
            val nextIdx = activeCandidateIndex + 1
            if (nextIdx < minOf(activeCandidateUrls.size, 3)) {
                activeCandidateIndex = nextIdx
                _playbackError.value = null
                controller.setMediaItem(buildExoMediaItem(track, activeCandidateUrls[nextIdx]))
                controller.prepare(); controller.play(); return
            }
            if (!retriedFreshExtract && WorshipStreamDataSource.isYouTubePageUrl(track.streamUrl)) {
                retriedFreshExtract = true
                scope.launch {
                    val fresh = withContext(Dispatchers.IO) {
                        resolvePlayableUrisAction(context, track, track.streamUrl, savedTrackDao, streamDataSource)
                    }
                    if (fresh.isNotEmpty()) {
                        activeCandidateUrls = fresh; activeCandidateIndex = 0; _playbackError.value = null
                        controller.setMediaItem(buildExoMediaItem(track, fresh.first()))
                        controller.prepare(); controller.play()
                    } else _playbackError.value = friendlyPlaybackError(error)
                }
                return
            }
        }
        _playbackError.value = friendlyPlaybackError(error)
    }

    fun playTrack(track: WorshipTrack, queue: List<WorshipTrack> = listOf(track)) =
        loadQueue(queue = queue, startTrack = track, autoPlay = true)

    fun loadQueue(queue: List<WorshipTrack>, startTrack: WorshipTrack? = queue.firstOrNull(), autoPlay: Boolean = true) {
        val resolvedQueue = when {
            startTrack == null -> queue
            queue.any { it.id == startTrack.id } -> queue
            else -> listOf(startTrack) + queue
        }
        val active = startTrack ?: resolvedQueue.firstOrNull() ?: return
        val startIndex = resolvedQueue.indexOfFirst { it.id == active.id && it.streamUrl == active.streamUrl }
            .takeIf { it >= 0 } ?: resolvedQueue.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        val selected = resolvedQueue.getOrNull(startIndex) ?: active
        val resolved = qualityResolver.resolveStream(selected, latestSettings)
        listenTracker.flush(false)
        _currentTrack.value = selected; _queue.value = resolvedQueue
        _uiState.update { it.copy(currentTrack = selected, queue = resolvedQueue, qualityLabel = resolved.qualityLabel) }
        playedIds += selected.id
        listenTracker.start(selected)
        preResolvedNextId = null; preResolvedNextUrls = emptyList()
        scope.recordPlayHistoryAction(selected, savedTrackDao, preferenceStore)
        val controller = mediaController ?: run {
            pendingLoad = { loadQueue(resolvedQueue, selected, autoPlay) }; connect(); return
        }
        _playbackError.value = null
        scope.launch {
            val urls = preResolvedUrlsFor(selected) ?: withContext(Dispatchers.IO) {
                resolvePlayableUrisAction(context, selected, resolved.url, savedTrackDao, streamDataSource)
            }
            if (urls.isEmpty()) { _playbackError.value = "Unable to load audio stream. Please try another track."; return@launch }
            activeCandidateUrls = urls; activeCandidateIndex = 0; retriedFreshExtract = false
            controller.setMediaItem(buildExoMediaItem(selected, urls.first()))
            controller.prepare()
            if (autoPlay) controller.play()
            preResolveNextIfNeeded()
        }
    }

    private fun preResolvedUrlsFor(track: WorshipTrack): List<String>? =
        if (preResolvedNextId == track.id && preResolvedNextUrls.isNotEmpty()) preResolvedNextUrls else null

    private fun preResolveNextIfNeeded() {
        val next = resolveNextAutoTrack(_queue.value, _currentTrack.value?.id, _repeatMode.value, _shuffleEnabled.value, playedIds.toSet()) ?: return
        if (preResolvedNextId == next.id && preResolvedNextUrls.isNotEmpty()) return
        val resolved = qualityResolver.resolveStream(next, latestSettings)
        scope.launch {
            val urls = withContext(Dispatchers.IO) { resolvePlayableUrisAction(context, next, resolved.url, savedTrackDao, streamDataSource) }
            if (urls.isNotEmpty()) { preResolvedNextId = next.id; preResolvedNextUrls = urls }
        }
    }

    fun toggleLike(track: WorshipTrack) = scope.toggleLikeAction(track, savedTrackDao, downloadManager, latestSettings, preferenceStore)
    fun clearPlaybackError() { _playbackError.value = null }
    fun playPause() { val c = mediaController ?: return; if (c.isPlaying) c.pause() else c.play() }
    fun seekTo(positionMs: Long) { mediaController?.seekTo(positionMs.coerceAtLeast(0L)) }
    fun skipNext() { stepQueue(1) }
    fun skipPrevious() { stepQueue(-1) }
    private fun stepQueue(delta: Int) {
        val list = _queue.value; if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _currentTrack.value?.id }.coerceAtLeast(0)
        loadQueue(queue = list, startTrack = list[(idx + delta + list.size) % list.size], autoPlay = true)
    }
    fun toggleShuffle() { val next = !_shuffleEnabled.value; _shuffleEnabled.value = next; mediaController?.shuffleModeEnabled = next }
    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }
        _repeatMode.value = next; mediaController?.repeatMode = next
    }
    private fun publishProgress() {
        val c = mediaController ?: return
        val pos = c.currentPosition.coerceAtLeast(0L)
        val trackDur = _currentTrack.value?.durationMs?.takeIf { it > 0L } ?: 0L
        val dur = c.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: trackDur
        _isPlaying.value = c.isPlaying; _currentPositionMs.value = pos; _durationMs.value = dur
        _uiState.update { it.copy(isPlaying = c.isPlaying, positionMs = pos, durationMs = dur) }
        listenTracker.onProgress(_currentTrack.value, pos, c.isPlaying)
        if (dur > 0L && pos >= (dur * 0.75f).toLong()) preResolveNextIfNeeded()
    }
    private fun startProgressTicker() { progressJob?.cancel(); progressJob = scope.launch { while (true) { publishProgress(); delay(250L) } } }
    private fun scheduleSleepTimer(index: Int) {
        sleepTimerJob?.cancel(); val minutes = when (index) { 1 -> 15L; 2 -> 30L; else -> return }
        sleepTimerJob = scope.launch { delay(minutes * 60_000L); mediaController?.pause(); settingsRepository.setSleepTimerIndex(0) }
    }
}
