package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class YesterdayRecapUiModel(
    val dateLabel: String,
    val minutesLabel: String,
    val avgDeltaLabel: String,
    val streakLabel: String,
    val topTrack: WorshipTrack,
    val topTrackSubtitle: String,
    val yesterdayTracks: List<WorshipTrack>,
    val languagesLabel: String,
    val topMoodLabel: String,
    val shareSummary: String
)

internal object YesterdayRecapLoader {

    suspend fun loadIfReady(container: AppContainer): YesterdayRecapUiModel? = withContext(Dispatchers.IO) {
        val todayKey = currentDayKey()
        val lastShown = runCatching { container.settingsRepository.settingsFlow.first().lastDailyRecapDayKey }.getOrDefault("")
        if (lastShown == todayKey) return@withContext null

        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = currentDayKey(yesterdayCal)
        val dailyDao = container.database.dailyPlaybackDao()
        val entries = dailyDao.getByDay(yesterdayKey)
        if (entries.isEmpty()) return@withContext null

        container.settingsRepository.setLastDailyRecapDayKey(todayKey)

        val totalMinutes = (entries.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
        val allEntries = dailyDao.getAll()
        val byDay = allEntries.groupBy { it.dayKey }

        val priorTotals = byDay.filterKeys { it < yesterdayKey }.values.map { list ->
            (list.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
        }
        val avgDeltaLabel = if (priorTotals.isEmpty()) {
            "First day"
        } else {
            val delta = totalMinutes - (priorTotals.sum() / priorTotals.size)
            when {
                delta > 0 -> "+${delta}m avg"
                delta < 0 -> "${delta}m avg"
                else -> "On avg"
            }
        }

        val activeDays = byDay.keys
        var streak = 0
        val cursor = Calendar.getInstance().apply { timeInMillis = yesterdayCal.timeInMillis }
        while (currentDayKey(cursor) in activeDays) {
            streak++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        streak = streak.coerceAtLeast(1)

        val tracks = entries.map { it.toWorshipTrack() }
        val topEntry = entries.first()
        val topTrack = tracks.first()
        val playsLabel = "${topEntry.playCount} ${if (topEntry.playCount == 1) "play" else "plays"}"
        val languages = tracks.map { SongInspectorCatalog.languageBadgeFor(it) }.distinct().take(3).joinToString(" • ")
            .ifBlank { "EN" }
        val topMood = entries.groupBy { it.genreName }
            .maxByOrNull { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            ?.key
            ?.let { name -> runCatching { HomeGenre.valueOf(name) }.getOrNull() }
            ?.takeIf { it != HomeGenre.FOR_YOU }
            ?.label
            ?: "Worship"

        val shortDate = SimpleDateFormat("MMM d", Locale.getDefault()).format(yesterdayCal.time)
        val dateLabel = "Yesterday • $shortDate"
        val minutesLabel = "$totalMinutes min"
        val streakLabel = "$streak-Day"

        YesterdayRecapUiModel(
            dateLabel = dateLabel,
            minutesLabel = minutesLabel,
            avgDeltaLabel = avgDeltaLabel,
            streakLabel = streakLabel,
            topTrack = topTrack,
            topTrackSubtitle = "${topEntry.artist.ifBlank { "Worship Ministry" }} • $playsLabel",
            yesterdayTracks = tracks,
            languagesLabel = languages,
            topMoodLabel = topMood,
            shareSummary = "WorshipHim Music — $dateLabel\n$minutesLabel of devotion ($streakLabel streak)\nMost Played: ${topTrack.title} — ${topTrack.artist}"
        )
    }
}

internal fun DailyPlaybackEntity.toWorshipTrack(): WorshipTrack {
        val genre = runCatching { HomeGenre.valueOf(genreName) }.getOrDefault(HomeGenre.FOR_YOU)
        return WorshipTrack(
            id = trackId,
            title = title,
            artist = artist,
            subtitle = "${artist.ifBlank { "Worship" }} • Worship",
            artworkUrl = artworkUrl,
            genre = genre,
            accentHue = 0xFF7C5CFF
        )
}
