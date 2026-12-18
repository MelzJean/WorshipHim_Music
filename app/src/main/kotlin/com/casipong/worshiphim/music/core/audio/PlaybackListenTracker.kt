package com.casipong.worshiphim.music.core.audio

import android.content.Context
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackDao
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackDeviceBackup
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryEntity
import com.casipong.worshiphim.music.core.data.local.WorshipRecapDeviceBackup
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class PlaybackListenTracker(
    private val context: Context,
    private val dao: PlaybackHistoryDao,
    private val dailyDao: DailyPlaybackDao? = null,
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
                recordPlaybackStatsAction(context, dao, dailyDao, t, currentMonthKey(), 0L, countAsPlay = true)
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
            recordPlaybackStatsAction(
                context = context,
                dao = dao,
                dailyDao = dailyDao,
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

    private fun recordPlaybackStatsAction(
        context: Context,
        dao: PlaybackHistoryDao,
        dailyDao: DailyPlaybackDao?,
        track: WorshipTrack,
        monthKey: String,
        listenedMsDelta: Long,
        countAsPlay: Boolean
    ) {
        if (listenedMsDelta <= 0L && !countAsPlay) return
        scope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val delta = listenedMsDelta.coerceAtLeast(0L)
            val playInc = if (countAsPlay) 1 else 0
            val existing = dao.get(track.id, monthKey)
            val next = (existing ?: PlaybackHistoryEntity(
                trackId = track.id, monthKey = monthKey, title = track.title,
                artist = track.artist, artworkUrl = track.artworkUrl
            )).let {
                it.copy(
                    title = track.title, artist = track.artist, artworkUrl = track.artworkUrl,
                    playCount = it.playCount + playInc,
                    totalListenedMs = (it.totalListenedMs + delta).coerceAtLeast(0L),
                    lastPlayedAt = now
                )
            }
            dao.upsert(next)
            if (dailyDao != null) {
                val dayKey = currentDayKey()
                val prevDaily = dailyDao.get(track.id, dayKey)
                val nextDaily = (prevDaily ?: DailyPlaybackEntity(
                    trackId = track.id, dayKey = dayKey, title = track.title,
                    artist = track.artist, artworkUrl = track.artworkUrl, genreName = track.genre.name
                )).let {
                    it.copy(
                        title = track.title, artist = track.artist, artworkUrl = track.artworkUrl,
                        genreName = track.genre.name,
                        playCount = it.playCount + playInc,
                        totalListenedMs = (it.totalListenedMs + delta).coerceAtLeast(0L),
                        lastPlayedAt = now
                    )
                }
                dailyDao.upsert(nextDaily)
                DailyPlaybackDeviceBackup.syncDaily(context, dailyDao)
            }
            WorshipRecapDeviceBackup.syncRecap(context, dao)
        }
    }
}

internal fun currentMonthKey(): String {
    val cal = java.util.Calendar.getInstance()
    return "%04d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
}

internal fun currentDayKey(cal: java.util.Calendar = java.util.Calendar.getInstance()): String =
    "%04d-%02d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
