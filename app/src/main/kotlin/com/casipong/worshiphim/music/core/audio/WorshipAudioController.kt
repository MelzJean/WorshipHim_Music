package com.casipong.worshiphim.music.core.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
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
    private val downloadManager: WorshipDownloadManager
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

    init {
        scope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                latestSettings = settings
                mediaController?.volume = if (settings.loudnessNormalization) 0.92f else 1.0f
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
                controllerFuture = null
                pendingLoad = null
                _playbackError.value = "Unable to start audio player. Please try again."
                return@addListener
            }
            mediaController = controller
            controller.volume = if (latestSettings.loudnessNormalization) 0.92f else 1.0f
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
                        scope.recordPlayHistoryAction(matched, savedTrackDao)
                    }
                    if (latestSettings.sleepTimerIndex == 3 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) controller.pause()
                }
                override fun onPlayerError(error: PlaybackException) { _playbackError.value = friendlyPlaybackError(error) }
                override fun onPlaybackStateChanged(playbackState: Int) { publishProgress() }
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) { publishProgress() }
            })
            startProgressTicker()
            pendingLoad?.invoke()
            pendingLoad = null
        }, ContextCompat.getMainExecutor(context))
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
        if (resolved.url.isBlank()) {
            _playbackError.value = "This track has no playable stream yet. Pull to refresh or try another track."
            return
        }
        _currentTrack.value = selected
        _queue.value = resolvedQueue
        _uiState.update { it.copy(currentTrack = selected, queue = resolvedQueue, qualityLabel = resolved.qualityLabel) }
        scope.recordPlayHistoryAction(selected, savedTrackDao)

        val controller = mediaController
        if (controller == null) {
            pendingLoad = { loadQueue(resolvedQueue, selected, autoPlay) }
            connect()
            return
        }
        _playbackError.value = null
        scope.launch {
            val mediaItems = withContext(Dispatchers.IO) {
                resolvedQueue.map { item ->
                    val offlineUri = resolveReadableOfflineUriAction(context, item.id, savedTrackDao)
                    val uriString = offlineUri ?: qualityResolver.resolveStream(item, latestSettings).url
                    MediaItem.Builder()
                        .setMediaId(item.id)
                        .setUri(uriString)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(item.title)
                                .setArtist(item.artist)
                                .setArtworkUri(item.artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                                .build()
                        ).build()
                }
            }
            controller.setMediaItems(mediaItems, startIndex, 0L)
            controller.prepare()
            if (autoPlay) controller.play()
        }
    }

    fun toggleLike(track: WorshipTrack) =
        scope.toggleLikeAction(track, savedTrackDao, downloadManager, latestSettings)

    fun clearPlaybackError() { _playbackError.value = null }
    fun playPause() { val c = mediaController ?: return; if (c.isPlaying) c.pause() else c.play() }
    fun togglePlayPause() = playPause()
    fun seekTo(positionMs: Long) { mediaController?.seekTo(positionMs.coerceAtLeast(0L)) }
    fun skipNext() { mediaController?.seekToNextMediaItem() }
    fun skipPrevious() { mediaController?.seekToPreviousMediaItem() }

    fun toggleShuffle() {
        val next = !_shuffleEnabled.value
        _shuffleEnabled.value = next
        mediaController?.shuffleModeEnabled = next
    }

    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = next
        mediaController?.repeatMode = next
    }

    private fun publishProgress() {
        val c = mediaController ?: return
        val pos = c.currentPosition.coerceAtLeast(0L)
        val trackDur = _currentTrack.value?.durationMs?.takeIf { it > 0L } ?: 0L
        val dur = c.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: trackDur
        _isPlaying.value = c.isPlaying
        _currentPositionMs.value = pos
        _durationMs.value = dur
        _uiState.update { it.copy(isPlaying = c.isPlaying, positionMs = pos, durationMs = dur) }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                publishProgress()
                delay(250L)
            }
        }
    }

    private fun scheduleSleepTimer(index: Int) {
        sleepTimerJob?.cancel()
        val minutes = when (index) { 1 -> 15L; 2 -> 30L; else -> return }
        sleepTimerJob = scope.launch {
            delay(minutes * 60_000L)
            mediaController?.pause()
            settingsRepository.setSleepTimerIndex(0)
        }
    }
}
