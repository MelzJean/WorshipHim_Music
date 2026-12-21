package com.casipong.worshiphim.music.feature.recap

import android.content.Context
import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class WeeklyBarPoint(
    val dayInitial: String,
    val minutes: Long,
    val fraction: Float,
    val isPeak: Boolean
)

data class WeeklyTopSongUi(
    val track: WorshipTrack,
    val playsLabel: String,
    val badge: String
)

data class WeeklyRecapUiModel(
    val milestoneLabel: String,
    val summarySubtitle: String,
    val totalDurationLabel: String,
    val deltaLabel: String,
    val peakDayLabel: String,
    val bars: List<WeeklyBarPoint>,
    val topMinistry: WorshipMinistry,
    val topMinistrySubtitle: String,
    val topLanguageCode: String,
    val topLanguageLabel: String,
    val devotionModeLabel: String,
    val devotionModeValue: String,
    val prepLabel: String,
    val prepValue: String,
    val topSongs: List<WeeklyTopSongUi>,
    val shareSummary: String
)

sealed interface StartupRecapResult {
    data class Daily(val model: YesterdayRecapUiModel) : StartupRecapResult
    data class Weekly(val model: WeeklyRecapUiModel) : StartupRecapResult
    data class Monthly(val model: MonthlyRecapUiModel) : StartupRecapResult
    data class Yearly(val model: YearlyRecapUiModel) : StartupRecapResult
}

internal object WeeklyRecapLoader {

    suspend fun loadStartupRecap(context: Context, container: AppContainer): StartupRecapResult? =
        withContext(Dispatchers.IO) {
            val settings = runCatching { container.settingsRepository.settingsFlow.first() }.getOrNull()
                ?: return@withContext null

            val today = Calendar.getInstance()
            val todayKey = currentDayKey(today)
            val currentYear = today.get(Calendar.YEAR)
            val previousYear = currentYear - 1
            if (settings.lastYearlyRecapYear < previousYear) {
                val yearly = YearlyRecapLoader.buildYearlyModel(container, previousYear, currentYear)
                if (yearly != null) {
                    container.settingsRepository.setLastYearlyRecapYear(previousYear)
                    return@withContext StartupRecapResult.Yearly(yearly)
                }
                container.settingsRepository.setLastYearlyRecapYear(previousYear)
            }

            val previousMonth = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
            val previousMonthMilestone = previousMonth.get(Calendar.YEAR) * 100 + (previousMonth.get(Calendar.MONTH) + 1)
            if (settings.lastMonthlyRecapMilestone < previousMonthMilestone) {
                val monthly = MonthlyRecapLoader.buildMonthlyModel(container, previousMonth)
                if (monthly != null) {
                    container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
                    container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                    return@withContext StartupRecapResult.Monthly(monthly)
                }
                container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
            }

            val installPrefs = context.getSharedPreferences("worshiphim_preferences", Context.MODE_PRIVATE)
            val installEpoch = installPrefs.getLong("worship_stats_install_epoch_ms", 0L).let { existing ->
                if (existing > 0L) existing else System.currentTimeMillis().also { installPrefs.edit().putLong("worship_stats_install_epoch_ms", it).apply() }
            }
            val installCal = Calendar.getInstance().apply { timeInMillis = installEpoch }
            val installDayStart = (installCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val todayStart = (today.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val daysSinceInstall = TimeUnit.MILLISECONDS.toDays(todayStart.timeInMillis - installDayStart.timeInMillis).toInt().coerceAtLeast(0)
            val milestoneWeek = daysSinceInstall / 7

            if (milestoneWeek >= 1 && milestoneWeek > settings.lastWeeklyRecapMilestone) {
                val weekly = buildWeeklyModel(container, milestoneWeek)
                if (weekly != null) {
                    container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                    container.settingsRepository.setLastWeeklyRecapMilestone(milestoneWeek)
                    return@withContext StartupRecapResult.Weekly(weekly)
                }
            }

            YesterdayRecapLoader.loadIfReady(container)?.let { StartupRecapResult.Daily(it) }
        }

    private suspend fun buildWeeklyModel(container: AppContainer, milestoneWeek: Int): WeeklyRecapUiModel? {
        val dailyDao = container.database.dailyPlaybackDao()
        val allEntries = dailyDao.getAll()
        if (allEntries.isEmpty()) return null

        val dayCalendars = (7 downTo 1).map { daysAgo ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        }
        val dayKeys = dayCalendars.map { currentDayKey(it) }
        val dayKeySet = dayKeys.toSet()
        val weekEntries = allEntries.filter { it.dayKey in dayKeySet }
        if (weekEntries.isEmpty()) return null

        val byDay = weekEntries.groupBy { it.dayKey }
        val minutesByDay = dayKeys.map { key -> (byDay[key].orEmpty().sumOf { it.totalListenedMs } / 60_000L) }
        val maxMinutes = minutesByDay.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val peakIndex = minutesByDay.indices.maxByOrNull { minutesByDay[it] } ?: (minutesByDay.lastIndex.coerceAtLeast(0))
        val dayInitialFmt = SimpleDateFormat("EEEEE", Locale.getDefault())
        val bars = dayCalendars.mapIndexed { index, cal ->
            val minutes = minutesByDay[index]
            WeeklyBarPoint(
                dayInitial = dayInitialFmt.format(cal.time).take(1),
                minutes = minutes,
                fraction = if (minutes <= 0L) 0.08f else (minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.12f, 1f),
                isPeak = index == peakIndex && minutes > 0L
            )
        }

        val totalMinutes = minutesByDay.sum().coerceAtLeast(1L)
        val totalDurationLabel = formatDuration(totalMinutes)
        val previousWeekKeys = (14 downTo 8).map { daysAgo -> currentDayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }) }.toSet()
        val prevMinutes = (allEntries.filter { it.dayKey in previousWeekKeys }.sumOf { it.totalListenedMs } / 60_000L)
        val deltaLabel = if (prevMinutes > 0L) {
            val pct = (((totalMinutes - prevMinutes) * 100f) / prevMinutes.toFloat()).toInt()
            when {
                pct > 0 -> "+$pct% vs last wk"
                pct < 0 -> "$pct% vs last wk"
                else -> "Same as last wk"
            }
        } else "This week"

        val peakCal = dayCalendars[peakIndex]
        val peakName = SimpleDateFormat("EEE", Locale.getDefault()).format(peakCal.time)
        val peakMinutes = minutesByDay[peakIndex]
        val peakDayLabel = "Peak: $peakName ${formatDuration(peakMinutes)}"

        val totalSongs = weekEntries.sumOf { it.playCount }.coerceAtLeast(weekEntries.size)
        val uniqueMinistries = weekEntries.map { it.artist.trim().lowercase(Locale.getDefault()) }.filter { it.isNotBlank() }.toSet().size
        val avgPerDay = (totalMinutes / 7L).coerceAtLeast(1L)
        val summarySubtitle = "7 days of devotion • $totalSongs ${if (totalSongs == 1) "song" else "songs"} across $uniqueMinistries ${if (uniqueMinistries == 1) "ministry" else "ministries"} • ${avgPerDay}m/day avg."

        val artistByNorm = ExploreCatalogData.ministries.associateBy { normalizeArtistKey(it.name) }
        val topMinistryName = weekEntries.groupBy { it.artist.trim() }.maxByOrNull { (_, e) -> e.sumOf { it.totalListenedMs } }?.key.orEmpty()
        val topMinistryKey = normalizeArtistKey(topMinistryName)
        val topMinistry = artistByNorm[topMinistryKey] ?: weekEntries.firstOrNull()?.let { fallbackMinistry(it.artist) } ?: fallbackMinistry("Worship")
        val topMinistryMinutes = (weekEntries.filter { normalizeArtistKey(it.artist) == topMinistryKey || it.artist.trim() == topMinistryName }.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
        val topMinistrySubtitle = "${shortMinistryName(topMinistry.name)} • ${formatDuration(topMinistryMinutes)}"

        val languageCounts = weekEntries.groupBy { entry -> recapLanguageBadge(entry.title, entry.artist) }
            .mapValues { (_, entries) -> entries.sumOf { it.totalListenedMs }.coerceAtLeast(1L) }
        val topLang = languageCounts.maxByOrNull { it.value }
        val totalLangMs = languageCounts.values.sum().coerceAtLeast(1L)
        val topLangCode = topLang?.key ?: "EN"
        val topLangPct = (((topLang?.value ?: totalLangMs).toFloat() / totalLangMs.toFloat()) * 100f).toInt().coerceIn(1, 100)
        val topLangName = when (topLangCode) {
            "TL" -> "Tagalog"
            "EN" -> "English"
            "PT" -> "Português"
            "ES" -> "Español"
            "KO" -> "Korean"
            "ID" -> "Indonesian"
            "SW" -> "Swahili"
            else -> topLangCode
        }

        val moodEntry = weekEntries.groupBy { it.genreName }.maxByOrNull { (_, e) -> e.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
        val moodGenre = moodEntry?.key?.let { runCatching { HomeGenre.valueOf(it) }.getOrNull() } ?: HomeGenre.FOR_YOU
        val moodLabel = if (moodGenre == HomeGenre.FOR_YOU) "Worship" else moodGenre.label
        val moodSessions = moodEntry?.value?.groupBy { it.dayKey }?.size ?: 0
        val devotionModeLabel = if (moodGenre == HomeGenre.SOAKING) "Devotion Mode" else "Top Mood"
        val devotionModeValue = if (moodGenre == HomeGenre.SOAKING) "$moodSessions Soaking ${if (moodSessions == 1) "Day" else "Days"}" else "$moodLabel • $moodSessions ${if (moodSessions == 1) "day" else "days"}"

        val savedDao = container.database.savedTrackDao()
        val topTrackEntries = weekEntries.groupBy { it.trackId }.values
            .sortedByDescending { e -> e.sumOf { it.playCount * 10_000L + it.totalListenedMs } }
            .take(3).map { e -> e.maxByOrNull { it.lastPlayedAt } ?: e.first() }
        val topSongs = topTrackEntries.map { entry ->
            val plays = weekEntries.filter { it.trackId == entry.trackId }.sumOf { it.playCount }.coerceAtLeast(1)
            val track = entry.toWorshipTrack(savedDao.getById(entry.trackId))
            val saved = savedDao.getById(entry.trackId)
            WeeklyTopSongUi(
                track = track,
                playsLabel = "$plays ${if (plays == 1) "play" else "plays"}",
                badge = topSongBadge(track, saved)
            )
        }
        if (topSongs.isEmpty()) return null

        val lyricsReady = topTrackEntries.count { !savedDao.getById(it.trackId)?.lyricsPlain.isNullOrBlank() || !savedDao.getById(it.trackId)?.lyricsLrc.isNullOrBlank() }
        val prepLabel = "Lyrics Ready"
        val prepValue = if (lyricsReady > 0) "$lyricsReady ${if (lyricsReady == 1) "Song Ready" else "Songs Ready"}" else "Not available"

        val topSong = topSongs.first()
        val rangeFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val startDate = rangeFmt.format(dayCalendars.first().time)
        val endDate = SimpleDateFormat("d", Locale.getDefault()).format(dayCalendars.last().time)
        val milestoneDays = milestoneWeek * 7
        val milestoneLabel = "$milestoneDays-Day Milestone • $startDate–$endDate"

        return WeeklyRecapUiModel(
            milestoneLabel = milestoneLabel,
            summarySubtitle = summarySubtitle,
            totalDurationLabel = totalDurationLabel,
            deltaLabel = deltaLabel,
            peakDayLabel = peakDayLabel,
            bars = bars,
            topMinistry = topMinistry,
            topMinistrySubtitle = topMinistrySubtitle,
            topLanguageCode = topLangCode,
            topLanguageLabel = "$topLangName $topLangPct%",
            devotionModeLabel = devotionModeLabel,
            devotionModeValue = devotionModeValue,
            prepLabel = prepLabel,
            prepValue = prepValue,
            topSongs = topSongs,
            shareSummary = "WorshipHim Music — $milestoneLabel\n$totalDurationLabel in worship ($deltaLabel)\n#1 Song: ${topSong.track.title} — ${topSong.track.artist}"
        )
    }

    private fun topSongBadge(track: WorshipTrack, saved: com.casipong.worshiphim.music.core.data.local.SavedTrackEntity?): String {
        val specs = SongInspectorCatalog.inspect(track, com.casipong.worshiphim.music.core.domain.model.UserSettings(), localFileBytes = saved?.fileSizeBytes?.takeIf { it > 0L })
        return if (specs.codecContainer.contains("FLAC", ignoreCase = true)) "FLAC" else SongInspectorCatalog.languageBadgeFor(track)
    }

    private fun shortMinistryName(name: String): String = name.removePrefix("Musikatha ").removePrefix("His Life Worship ").ifBlank { name }
    private fun formatDuration(totalMinutes: Long): String = if (totalMinutes >= 60L) "${totalMinutes / 60L}h ${totalMinutes % 60L}m" else "${totalMinutes}m"
}
