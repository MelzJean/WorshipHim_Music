package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.CoroutineScope

internal class PlaybackListenTracker(
    private val dao: PlaybackHistoryDao,
    private val scope: CoroutineScope,
    private val preferenceStore: WorshipPreferenceStore? = null
) {
    private var track: WorshipTrack? = null
    private var counted = false
    private var lastPosMs = 0L
    private var accumMs = 0L

    fun start(next: WorshipTrack) {
        track = next
        counted = false
        lastPosMs = 0L
        accumMs = 0L
    }

    fun onProgress(current: WorshipTrack?, posMs: Long, isPlaying: Boolean) {
        val t = track ?: return
        if (current?.id != t.id) return
        if (isPlaying) {
            val delta = (posMs - lastPosMs).coerceIn(0L, 5_000L)
            if (lastPosMs > 0L) accumMs += delta
            lastPosMs = posMs
            if (!counted && accumMs >= 15_000L) {
                counted = true
                scope.recordPlaybackStatsAction(dao, t, currentMonthKey(), 0L, countAsPlay = true)
            }
        } else {
            lastPosMs = posMs
        }
    }

    fun flush(finalizePlay: Boolean) {
        val t = track ?: return
        val shouldCountFinish = finalizePlay && !counted
        if (accumMs > 0L || shouldCountFinish) {
            if (accumMs > 0L) preferenceStore?.recordPlayDuration(t, accumMs)
            scope.recordPlaybackStatsAction(
                dao = dao,
                track = t,
                monthKey = currentMonthKey(),
                listenedMsDelta = accumMs.coerceAtLeast(0L),
                countAsPlay = shouldCountFinish
            )
        }
        lastPosMs = 0L
        accumMs = 0L
        if (shouldCountFinish) counted = true
    }
}
