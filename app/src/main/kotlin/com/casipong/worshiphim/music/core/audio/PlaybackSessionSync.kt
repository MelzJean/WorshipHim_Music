package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.datastore.PlaybackSessionStore
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class PlaybackSessionCoordinator(
    private val sessionStore: PlaybackSessionStore,
    private val scope: CoroutineScope
) {
    private var periodicSaveJob: Job? = null

    fun restoreOnStartup(onRestored: (WorshipTrack, List<WorshipTrack>, Long) -> Unit) {
        scope.launch(Dispatchers.IO) {
            val session = sessionStore.readSession() ?: return@launch
            val track = session.lastTrack
            if (session.wasCleanExit && track != null) {
                val queue = session.lastQueue.ifEmpty { listOf(track) }
                withContext(Dispatchers.Main.immediate) {
                    onRestored(track, queue, session.lastPositionMs)
                }
            } else {
                sessionStore.clearSession()
            }
        }
    }

    fun onPlayingStateChanged(
        isPlaying: Boolean,
        trackProvider: () -> WorshipTrack?,
        queueProvider: () -> List<WorshipTrack>,
        positionProvider: () -> Long
    ) {
        periodicSaveJob?.cancel()
        val track = trackProvider() ?: return
        val queue = queueProvider().ifEmpty { listOf(track) }
        val pos = if (track.isLiveRadio) 0L else positionProvider().coerceAtLeast(0L)
        if (isPlaying) {
            scope.launch(Dispatchers.IO) {
                sessionStore.saveSession(track, queue, pos, wasCleanExit = false)
            }
            periodicSaveJob = scope.launch(Dispatchers.IO) {
                while (isActive) {
                    delay(SAVE_INTERVAL_MS)
                    val current = trackProvider() ?: break
                    val currentQueue = queueProvider().ifEmpty { listOf(current) }
                    val currentPos = withContext(Dispatchers.Main.immediate) {
                        if (current.isLiveRadio) 0L else positionProvider().coerceAtLeast(0L)
                    }
                    sessionStore.saveSession(current, currentQueue, currentPos, wasCleanExit = false)
                }
            }
        } else {
            scope.launch(Dispatchers.IO) {
                sessionStore.saveSession(track, queue, pos, wasCleanExit = true)
            }
        }
    }

    fun saveCleanExitBlocking(track: WorshipTrack?, queue: List<WorshipTrack>, positionMs: Long) {
        periodicSaveJob?.cancel()
        if (track == null) return
        val safeQueue = queue.ifEmpty { listOf(track) }
        val safePos = if (track.isLiveRadio) 0L else positionMs.coerceAtLeast(0L)
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(FLUSH_TIMEOUT_MS) {
                sessionStore.saveSession(track, safeQueue, safePos, wasCleanExit = true)
            }
        }
    }

    private companion object {
        const val SAVE_INTERVAL_MS = 5_000L
        const val FLUSH_TIMEOUT_MS = 400L
    }
}
