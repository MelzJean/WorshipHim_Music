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
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackDao
import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.datastore.PlaybackSessionStore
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

class WorshipAudioController(
    private val context: Context, private val settingsRepository: SettingsRepository, private val qualityResolver: NetworkQualityResolver,
    private val savedTrackDao: SavedTrackDao, private val playbackHistoryDao: PlaybackHistoryDao, private val dailyPlaybackDao: DailyPlaybackDao? = null,
    private val downloadManager: WorshipDownloadManager, private val streamDataSource: WorshipStreamDataSource,
    private val preferenceStore: WorshipPreferenceStore, sessionStore: PlaybackSessionStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _currentTrack = MutableStateFlow<WorshipTrack?>(null); val currentTrack: StateFlow<WorshipTrack?> = _currentTrack.asStateFlow(); private val _isPlaying = MutableStateFlow(false); val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    private val _currentPositionMs = MutableStateFlow(0L); val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow(); private val _durationMs = MutableStateFlow(0L); val durationMs: StateFlow<Long> = _durationMs.asStateFlow()
    private val _queue = MutableStateFlow<List<WorshipTrack>>(emptyList()); val queue: StateFlow<List<WorshipTrack>> = _queue.asStateFlow(); private val _shuffleEnabled = MutableStateFlow(false); val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()
    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF); val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow(); private val _uiState = MutableStateFlow(PlaybackUiState()); val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()
    private val _playbackError = MutableStateFlow<String?>(null); val playbackError: StateFlow<String?> = _playbackError.asStateFlow()
    private var controllerFuture: ListenableFuture<MediaController>? = null; private var mediaController: MediaController? = null; private var latestSettings: UserSettings = UserSettings(); private var progressJob: Job? = null; private var pendingLoad: (() -> Unit)? = null
    private var activeCandidateUrls: List<String> = emptyList(); private var activeCandidateIndex: Int = 0; private var retriedFreshExtract: Boolean = false; private var retriedAlternateSearch: Boolean = false
    private val playedIds = linkedSetOf<String>(); @Volatile private var offlineTracks: List<WorshipTrack> = emptyList(); @Volatile private var offlineIds: Set<String> = emptySet(); @Volatile private var offlineUris: Map<String, String> = emptyMap()
    private var preResolveJob: Job? = null; private var queueExpansionJob: Job? = null; private var compilationSplitJob: Job? = null; private var replenishJob: Job? = null; private var loadTrackJob: Job? = null; private var restoredPendingSeekMs: Long = 0L; var onRepeatModeUpdated: ((Int) -> Unit)? = null
    private val listenTracker = PlaybackListenTracker(context, playbackHistoryDao, dailyPlaybackDao, scope, preferenceStore); private val sessionCoordinator = PlaybackSessionCoordinator(sessionStore, scope)
    private val watchdog = PlaybackWatchdogController(context, scope, qualityResolver, savedTrackDao, streamDataSource) { _currentTrack.value }; private val transitions = PlaybackTransitionHelper(context, scope, qualityResolver, savedTrackDao, streamDataSource)
    init {
        scope.launch { settingsRepository.settingsFlow.collectLatest { latestSettings = it; if (!transitions.isCrossfading) mediaController?.volume = 1.0f; transitions.scheduleSleepTimer(it.sleepTimerIndex, mediaController) { settingsRepository.setSleepTimerIndex(0) }; syncGapless() } }
        scope.launch(Dispatchers.IO) { savedTrackDao.observeOfflineDownloads().collectLatest { list -> offlineTracks = list.map { it.toDomain() }; offlineIds = list.map { it.id }.toSet(); offlineUris = list.filter { it.localUri.isNotBlank() }.associate { it.id to it.localUri } } }
        scope.launch(Dispatchers.IO) { savedTrackDao.observeFavorites().collectLatest { favs -> SmartQueueBuilder.updateTasteProfile(favs.map { it.id }.toSet(), preferenceStore.topArtists(5), preferenceStore.topGenres(3)) } }
        sessionCoordinator.restoreOnStartup { t, q, pos -> if (_currentTrack.value == null) applyRestoredSession(t, q, pos) }
        connect()
    }
    private fun applyRestoredSession(t: WorshipTrack, q: List<WorshipTrack>, posMs: Long) {
        val dur = t.durationMs.coerceAtLeast(0L); val safePos = if (dur > 0L) posMs.coerceIn(0L, dur) else posMs.coerceAtLeast(0L)
        restoredPendingSeekMs = safePos; _currentTrack.value = t; _queue.value = q; _currentPositionMs.value = safePos; _durationMs.value = dur
        _uiState.update { it.copy(currentTrack = t, queue = q, isPlaying = false, positionMs = safePos, durationMs = dur) }
    }
    private fun isOfflinePlayable(t: WorshipTrack): Boolean = t.isLocal || isLocalPlayableUri(t.streamUrl) || t.id in offlineIds
    private fun connect() {
        if (mediaController != null) return
        val existing = controllerFuture; if (existing != null && !existing.isDone && !existing.isCancelled) return
        val future = MediaController.Builder(context, SessionToken(context, ComponentName(context, WorshipPlaybackService::class.java))).buildAsync()
        controllerFuture = future
        future.addListener({
            val controller = runCatching { future.get() }.getOrNull() ?: run { controllerFuture = null; pendingLoad = null; _playbackError.value = "Unable to start audio player. Please try again."; return@addListener }
            mediaController = controller
            controller.volume = 1.0f
            controller.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) _playbackError.value = null
                    watchdog.onPlayingChanged(isPlaying)
                    _isPlaying.value = isPlaying; _uiState.update { it.copy(isPlaying = isPlaying) }
                    sessionCoordinator.onPlayingStateChanged(isPlaying, { _currentTrack.value }, { _queue.value }) {
                        if ((mediaController?.mediaItemCount ?: 0) > 0) mediaController?.currentPosition ?: _currentPositionMs.value else _currentPositionMs.value
                    }
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val matched = _queue.value.firstOrNull { it.id == mediaItem?.mediaId } ?: _queue.value.getOrNull(controller.currentMediaItemIndex)
                    if (matched != null) {
                        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) { listenTracker.flush(reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO); listenTracker.start(matched) }
                        streamDataSource.getCachedAudioUrls(qualityResolver.resolveStream(matched, latestSettings).url)?.takeIf { it.isNotEmpty() }?.let { cached -> activeCandidateUrls = cached; activeCandidateIndex = 0; retriedFreshExtract = false; retriedAlternateSearch = false }
                        _currentTrack.value = matched; _uiState.update { it.copy(currentTrack = matched) }
                        playedIds += matched.id; scope.recordPlayHistoryAction(matched, savedTrackDao, preferenceStore, context)
                        _queue.value.indexOfFirst { it.id == matched.id }.takeIf { it >= 0 }?.let { idx -> replenishQueueIfNeeded(idx); preResolveNeighbors(_queue.value, idx) }
                        watchdog.onMediaItemTransition(mediaItem, matched, latestSettings) { t, urls -> applyResolvedMedia(controller, t, urls) }
                        syncGapless()
                    } else watchdog.resetForNewTrack()
                    if (latestSettings.sleepTimerIndex == 3 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) controller.pause()
                }
                override fun onRepeatModeChanged(repeatMode: Int) { _repeatMode.value = repeatMode; onRepeatModeUpdated?.invoke(repeatMode) }
                override fun onPlayerError(error: PlaybackException) = handlePlayerError(error)
                override fun onPlaybackStateChanged(playbackState: Int) {
                    publishProgress(); watchdog.onPlaybackStateChanged(controller, playbackState, _queue.value, latestSettings, preResolveJob, { preResolveJob = it }, { t, urls -> applyResolvedMedia(controller, t, urls) }, { skipNext() }, { if (_repeatMode.value != Player.REPEAT_MODE_ONE) autoAdvanceOnEnd() })
                    if (playbackState == Player.STATE_READY) { _playbackError.value = null; syncGapless() }
                }
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) = publishProgress()
            })
            startProgressTicker()
            pendingLoad?.invoke(); pendingLoad = null
        }, ContextCompat.getMainExecutor(context))
    }

    private fun applyResolvedMedia(controller: MediaController, track: WorshipTrack, urls: List<String>) {
        val primary = urls.firstOrNull() ?: return
        activeCandidateUrls = urls; activeCandidateIndex = 0; retriedFreshExtract = false; retriedAlternateSearch = false
        controller.setMediaItem(buildExoMediaItem(track, primary, streamDataSource.getCachedMimeType(track.streamUrl, primary)))
        controller.prepare(); if (!watchdog.pendingExternalPause) controller.play()
    }

    private fun autoAdvanceOnEnd() {
        listenTracker.flush(true)
        val next = resolveNextAutoTrack(_queue.value, _currentTrack.value?.id, _repeatMode.value, _shuffleEnabled.value, playedIds.toSet()) ?: return
        loadQueue(queue = _queue.value, startTrack = next, autoPlay = true)
    }

    private fun handlePlayerError(error: PlaybackException) {
        val controller = mediaController; val track = _currentTrack.value
        handlePlayerErrorAction(error, controller, track, activeCandidateUrls, activeCandidateIndex, retriedFreshExtract, retriedAlternateSearch, context, savedTrackDao, streamDataSource, scope,
            onRetryCandidate = { idx, url -> val a = track ?: return@handlePlayerErrorAction; activeCandidateIndex = idx; _playbackError.value = null; controller?.apply { setMediaItem(buildExoMediaItem(a, url, streamDataSource.getCachedMimeType(a.streamUrl, url))); prepare(); play() } },
            onFreshStreamsReady = { fresh -> val a = track ?: return@handlePlayerErrorAction; val first = fresh.firstOrNull() ?: return@handlePlayerErrorAction; activeCandidateUrls = fresh; activeCandidateIndex = 0; _playbackError.value = null; controller?.apply { setMediaItem(buildExoMediaItem(a, first, streamDataSource.getCachedMimeType(a.streamUrl, first))); prepare(); play() } },
            onMarkRetried = { retriedFreshExtract = true }, onMarkAlternateRetried = { retriedAlternateSearch = true }, onError = { _playbackError.value = it })
    }

    private fun resetCrossfade(clearPendingFadeIn: Boolean = true) = transitions.reset(mediaController, clearPendingFadeIn)

    private fun cancelActiveQueueJobs() { loadTrackJob?.cancel(); preResolveJob?.cancel(); queueExpansionJob?.cancel(); compilationSplitJob?.cancel(); resetCrossfade() }

    fun playTrack(track: WorshipTrack, queue: List<WorshipTrack> = listOf(track)) {
        cancelActiveQueueJobs()
        if (track.isLiveRadio) { loadQueue(queue = listOf(track), startTrack = track, autoPlay = true); return }
        val offline = qualityResolver.isOffline()
        val cachedRelated = if (offline) emptyList() else streamDataSource.getCachedRelatedTracks(track.streamUrl)
        val pool = if (offline) (queue + offlineTracks).filter(::isOfflinePlayable) else queue
        loadQueue(queue = listOf(track) + SmartQueueBuilder.buildUpNextQueue(track, pool, cachedRelated, playedIds.toSet()), startTrack = track, autoPlay = true) {
            if (!offline) scope.launchPostStartBackgroundWork(track, queue, streamDataSource, { _currentTrack.value }, { _queue.value }) { updated -> updateQueue(updated); preResolveNeighbors(updated, 0) }.let { (s, e) -> compilationSplitJob = s; queueExpansionJob = e }
        }
    }

    fun continueTrackSet(setTracks: List<WorshipTrack>, fallbackPool: List<WorshipTrack> = emptyList()) {
        val first = setTracks.firstOrNull() ?: return; cancelActiveQueueJobs(); val offline = qualityResolver.isOffline()
        val initial = WorshipQueueMutations.buildContinuedSetQueue(setTracks, fallbackPool, offlineTracks, offline, ::isOfflinePlayable)
        loadQueue(queue = initial, startTrack = first, autoPlay = true) {
            if (!offline) queueExpansionJob = scope.launchSetContinuationExpansion(setTracks.last(), setTracks.map { it.id }.toSet(), fallbackPool, streamDataSource, { _queue.value }) { updated -> updateQueue(updated); preResolveNeighbors(updated, updated.indexOfFirst { it.id == _currentTrack.value?.id }.coerceAtLeast(0)); syncGapless() }
        }
    }

    fun loadQueue(queue: List<WorshipTrack>, startTrack: WorshipTrack? = queue.firstOrNull(), autoPlay: Boolean = true, initialSeekMs: Long = 0L, onPlaybackStarted: (() -> Unit)? = null) {
        val resolvedQueue = when { startTrack == null -> queue; queue.any { it.id == startTrack.id } -> queue; else -> listOf(startTrack) + queue }
        val active = startTrack ?: resolvedQueue.firstOrNull() ?: return
        val startIndex = resolvedQueue.indexOfFirst { it.id == active.id && it.streamUrl == active.streamUrl }.takeIf { it >= 0 } ?: resolvedQueue.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        val selected = resolvedQueue.getOrNull(startIndex) ?: active
        val previousStreamUrl = _currentTrack.value?.streamUrl; val trackChanged = _currentTrack.value?.id != selected.id
        val resolved = qualityResolver.resolveStream(selected, latestSettings)
        restoredPendingSeekMs = 0L; watchdog.resetForNewTrack(clearPause = autoPlay)
        listenTracker.flush(false)
        if (trackChanged) { _isPlaying.value = false; _currentPositionMs.value = initialSeekMs }
        _currentTrack.value = selected; _queue.value = resolvedQueue
        _uiState.update { it.copy(currentTrack = selected, queue = resolvedQueue, qualityLabel = resolved.qualityLabel, isPlaying = if (trackChanged) false else it.isPlaying, positionMs = if (trackChanged) initialSeekMs else it.positionMs) }
        playedIds += selected.id; listenTracker.start(selected)
        scope.recordPlayHistoryAction(selected, savedTrackDao, preferenceStore, context)
        preResolveJob?.cancel()
        val controller = mediaController ?: run { pendingLoad = { loadQueue(resolvedQueue, selected, autoPlay, initialSeekMs, onPlaybackStarted) }; connect(); return }
        _playbackError.value = null; loadTrackJob?.cancel(); resetCrossfade(clearPendingFadeIn = !transitions.hasPendingFadeIn)
        val localUri = resolved.url.takeIf(::isLocalPlayableUri) ?: offlineUris[selected.id]?.takeIf(::isLocalPlayableUri)
        val directUrls = when {
            localUri != null && isLocalUriReadable(context, normalizePlayableUri(localUri)) -> listOf(localUri)
            selected.streamUrl.isNotBlank() && previousStreamUrl == selected.streamUrl && activeCandidateUrls.isNotEmpty() -> activeCandidateUrls
            resolved.url.isNotBlank() && !isLocalPlayableUri(resolved.url) && !WorshipStreamDataSource.isStreamPageUrl(resolved.url) -> listOf(resolved.url)
            else -> streamDataSource.getCachedAudioUrls(resolved.url)
        }
        if (!directUrls.isNullOrEmpty()) { startMedia(controller, selected, directUrls, autoPlay, initialSeekMs, onPlaybackStarted); return }
        loadTrackJob = scope.launch {
            val offline = qualityResolver.isOffline()
            val urls = withContext(Dispatchers.IO) { resolvePlayableUrisAction(context, selected, resolved.url, savedTrackDao, streamDataSource, isOffline = offline) }
            if (urls.isEmpty()) { _playbackError.value = if (offline) "Offline mode: download this track first to play without internet." else "Unable to load audio stream. Please try another track."; return@launch }
            startMedia(controller, selected, urls, autoPlay, initialSeekMs, onPlaybackStarted)
        }
    }
    private fun startMedia(controller: MediaController, track: WorshipTrack, urls: List<String>, autoPlay: Boolean, initialSeekMs: Long, onPlaybackStarted: (() -> Unit)?) {
        val primary = urls.first()
        if (isLocalPlayableUri(primary) && !isLocalUriReadable(context, normalizePlayableUri(primary))) {
            loadTrackJob = scope.launch {
                val online = withContext(Dispatchers.IO) { validateOrClearOfflineUri(context, track.id, primary, savedTrackDao); resolvePlayableUrisAction(context, track, track.streamUrl, savedTrackDao, streamDataSource) }
                if (online.isEmpty()) _playbackError.value = "Unable to load audio stream. Please try another track." else startMedia(controller, track, online, autoPlay, initialSeekMs, onPlaybackStarted)
            }; return
        }
        activeCandidateUrls = urls; activeCandidateIndex = 0; retriedFreshExtract = false; retriedAlternateSearch = false
        controller.setMediaItem(buildExoMediaItem(track, primary, streamDataSource.getCachedMimeType(track.streamUrl, primary)))
        if (initialSeekMs > 0L) controller.seekTo(initialSeekMs); controller.prepare(); if (autoPlay && !watchdog.pendingExternalPause) controller.play(); transitions.applyPendingFadeIn(controller, autoPlay); onPlaybackStarted?.invoke()
        val q = _queue.value; val idx = q.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        preResolveNeighbors(q, idx); replenishQueueIfNeeded(idx)
    }
    fun toggleLikeCurrentTrack() { _currentTrack.value?.let(::toggleLike) }; fun clearPlaybackError() { _playbackError.value = null }
    fun pauseForSleep(fadeOut: Boolean = true) { val c = mediaController ?: return; if (c.isPlaying) if (fadeOut) transitions.fadeOutAndPause(c) else c.pause() }
    fun onExternalPauseRequested() = watchdog.onExternalPauseRequested()
    fun retryCurrentTrackFresh() { _currentTrack.value?.let { t -> if (WorshipStreamDataSource.isStreamPageUrl(t.streamUrl)) streamDataSource.evictStreamCache(t.streamUrl); loadQueue(_queue.value.ifEmpty { listOf(t) }, t, autoPlay = true) } }
    fun swapPlaybackSourceKeepingPosition(track: WorshipTrack, overrideUri: String? = null) { val c = mediaController ?: return; val pos = c.currentPosition.coerceAtLeast(0L); val wasPlaying = c.playWhenReady || c.isPlaying; if (overrideUri != null) { val mime = when { overrideUri.endsWith(".flac", true) -> "audio/flac"; overrideUri.endsWith(".m4a", true) -> "audio/mp4"; overrideUri.endsWith(".mp3", true) -> "audio/mpeg"; else -> "audio/wav" }; c.setMediaItem(buildExoMediaItem(track, overrideUri, mime)); c.seekTo(pos); c.prepare(); if (wasPlaying) c.play() } else loadQueue(_queue.value.ifEmpty { listOf(track) }, track, autoPlay = wasPlaying, initialSeekMs = pos) }
    private fun preResolveNeighbors(queue: List<WorshipTrack>, currentIndex: Int) { preResolveJob = scope.preResolveNeighborsAction(context, queue, currentIndex, latestSettings, qualityResolver, savedTrackDao, streamDataSource, preResolveJob) }
    fun toggleLike(track: WorshipTrack) = scope.toggleLikeAction(track, savedTrackDao, downloadManager, latestSettings, preferenceStore, context)
    fun playPause() = watchdog.handlePlayPause(mediaController, _currentTrack.value, _queue.value, restoredPendingSeekMs, { restoredPendingSeekMs = 0L }) { q, t, s -> loadQueue(q, t, true, s) }
    fun seekTo(positionMs: Long) { resetCrossfade(); val safe = positionMs.coerceAtLeast(0L); val c = mediaController; if (c == null || c.mediaItemCount == 0) { restoredPendingSeekMs = safe; _currentPositionMs.value = safe; _uiState.update { it.copy(positionMs = safe) } } else c.seekTo(safe) }
    fun saveCleanExitBlocking(positionMs: Long) = sessionCoordinator.saveCleanExitBlocking(_currentTrack.value, _queue.value, if ((mediaController?.mediaItemCount ?: 0) > 0) positionMs else _currentPositionMs.value)
    fun skipNext() = stepQueue(1); fun skipPrevious() = stepQueue(-1)
    fun playNext(track: WorshipTrack) { updateQueue(WorshipQueueMutations.insertPlayNext(_queue.value, _currentTrack.value, track)); val idx = _queue.value.indexOfFirst { it.id == _currentTrack.value?.id }.coerceAtLeast(0); preResolveNeighbors(_queue.value, idx); syncGapless() } fun addToQueue(track: WorshipTrack) = updateQueue(WorshipQueueMutations.appendToQueue(_queue.value, _currentTrack.value, track))
    fun reorderUpcomingQueue(reorderedUpcoming: List<WorshipTrack>) = updateQueue(WorshipQueueMutations.withReorderedUpcoming(_currentTrack.value, reorderedUpcoming))
    fun startWorshipMix(track: WorshipTrack, poolTracks: List<WorshipTrack> = _queue.value) { if (!_shuffleEnabled.value) toggleShuffle(); playTrack(track, poolTracks) }
    private fun updateQueue(updated: List<WorshipTrack>) { _queue.value = updated; _uiState.update { it.copy(queue = updated) } }
    private fun stepQueue(delta: Int) {
        val list = _queue.value.takeIf { it.isNotEmpty() } ?: return; resetCrossfade()
        val idx = list.indexOfFirst { it.id == _currentTrack.value?.id }.coerceAtLeast(0)
        if (delta < 0 && idx == 0) { mediaController?.let { c -> c.seekTo(0L); if (!c.isPlaying) { c.prepare(); c.play() }; return } }
        val target = WorshipQueueMutations.resolveSteppedTrack(list, idx, delta, _shuffleEnabled.value, playedIds.toSet(), qualityResolver.isOffline(), ::isOfflinePlayable)
        val c = mediaController; val nextIdx = c?.nextMediaItemIndex ?: C.INDEX_UNSET
        if (delta == 1 && !_shuffleEnabled.value && c != null && nextIdx != C.INDEX_UNSET && c.playerError == null && c.playbackState != Player.STATE_IDLE) {
            val nextItem = c.getMediaItemAt(nextIdx); val nextUri = nextItem.localConfiguration?.uri?.toString().orEmpty()
            if (nextItem.mediaId == target.id && nextUri.isNotBlank() && !WorshipStreamDataSource.isStreamPageUrl(nextUri)) { watchdog.resetForNewTrack(clearPause = true); c.seekTo(nextIdx, 0L); c.play(); return }
        }
        loadQueue(queue = list, startTrack = target, autoPlay = true)
    }
    private fun replenishQueueIfNeeded(currentIndex: Int) {
        if (_repeatMode.value != Player.REPEAT_MODE_OFF || qualityResolver.isOffline()) return
        val q = _queue.value; val current = _currentTrack.value ?: return
        if (q.isEmpty() || current.isLiveRadio || currentIndex < q.size - 3 || replenishJob?.isActive == true) return
        replenishJob = scope.replenishQueueAction(current, q, streamDataSource) { additions -> val updated = (_queue.value + additions).distinctBy { it.id }; updateQueue(updated); preResolveNeighbors(updated, currentIndex) }
    }
    fun toggleShuffle() { _shuffleEnabled.value = !_shuffleEnabled.value; mediaController?.shuffleModeEnabled = _shuffleEnabled.value }
    fun cycleRepeatMode(): Int = when (_repeatMode.value) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }.also { next -> _repeatMode.value = next; mediaController?.repeatMode = next; onRepeatModeUpdated?.invoke(next) }
    private fun publishProgress() {
        val c = mediaController ?: return
        if (c.mediaItemCount == 0 && _currentTrack.value != null) return
        val pos = c.currentPosition.coerceAtLeast(0L)
        val dur = c.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: (_currentTrack.value?.durationMs?.takeIf { it > 0L } ?: 0L)
        _isPlaying.value = c.isPlaying; _currentPositionMs.value = pos; _durationMs.value = dur
        _uiState.update { it.copy(isPlaying = c.isPlaying, positionMs = pos, durationMs = dur) }
        listenTracker.onProgress(_currentTrack.value, pos, c.isPlaying)
        transitions.maybeStartCrossfade(c, pos, dur, latestSettings, _currentTrack.value, _queue.value, _repeatMode.value, _shuffleEnabled.value, playedIds.toSet()) { autoAdvanceOnEnd() }
    }
    private fun syncGapless() = transitions.syncGaplessIfReady(mediaController, _currentTrack.value, _queue.value, _repeatMode.value, _shuffleEnabled.value, playedIds.toSet(), latestSettings)
    fun prefetchTracks(tracks: List<WorshipTrack>) { if (!qualityResolver.isOffline()) streamDataSource.prefetchTracks(tracks) }
    private fun startProgressTicker() { progressJob?.cancel(); progressJob = scope.launch { while (true) { publishProgress(); delay(250L) } } }
}
