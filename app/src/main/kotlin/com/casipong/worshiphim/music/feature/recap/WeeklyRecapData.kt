package com.casipong.worshiphim.music.feature.recap

import android.content.Context
import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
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
    val fraction: Float,
    val isPeak: Boolean
)

data class WeeklyRecapUiModel(
    val milestoneLabel: String,
    val summarySubtitle: String,
    val totalDurationLabel: String,
    val peakDayLabel: String,
    val bars: List<WeeklyBarPoint>,
    val topMinistry: WorshipMinistry,
    val topLanguageCode: String,
    val topLanguageLabel: String,
    val topTrack: WorshipTrack,
    val topTrackSubtitle: String,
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
            val todayKey = currentDayKey()
            val settings = runCatching { container.settingsRepository.settingsFlow.first() }.getOrNull()
                ?: return@withContext null
            if (settings.lastDailyRecapDayKey == todayKey) return@withContext null

            val firstInstallMs = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
            }.getOrDefault(System.currentTimeMillis())
            val daysSinceInstall = TimeUnit.MILLISECONDS.toDays(
                (System.currentTimeMillis() - firstInstallMs).coerceAtLeast(0L)
            ).toInt()
            val milestoneWeek = daysSinceInstall / 7
            val milestoneMonth = daysSinceInstall / 30
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            val previousYear = currentYear - 1

            if (previousYear > settings.lastYearlyRecapYear) {
                val yearly = YearlyRecapLoader.buildYearlyModel(container, previousYear, currentYear)
                if (yearly != null) {
                    container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                    if (milestoneWeek > settings.lastWeeklyRecapMilestone) {
                        container.settingsRepository.setLastWeeklyRecapMilestone(milestoneWeek)
                    }
                    if (milestoneMonth > settings.lastMonthlyRecapMilestone) {
                        container.settingsRepository.setLastMonthlyRecapMilestone(milestoneMonth)
                    }
                    container.settingsRepository.setLastYearlyRecapYear(previousYear)
                    return@withContext StartupRecapResult.Yearly(yearly)
                }
            }

            if (milestoneMonth >= 1 && milestoneMonth > settings.lastMonthlyRecapMilestone) {
                val monthly = MonthlyRecapLoader.buildMonthlyModel(container, milestoneMonth)
                if (monthly != null) {
                    container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                    if (milestoneWeek > settings.lastWeeklyRecapMilestone) {
                        container.settingsRepository.setLastWeeklyRecapMilestone(milestoneWeek)
                    }
                    container.settingsRepository.setLastMonthlyRecapMilestone(milestoneMonth)
                    return@withContext StartupRecapResult.Monthly(monthly)
                }
            }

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

        val totalMs = weekEntries.sumOf { it.totalListenedMs }
        val totalMinutes = (totalMs / 60_000L).coerceAtLeast(1L)
        val totalDurationLabel = formatDuration(totalMinutes)

        val dayMinutes = dayKeys.map { key ->
            val ms = weekEntries.filter { it.dayKey == key }.sumOf { it.totalListenedMs }
            (ms / 60_000L).coerceAtLeast(if (ms > 0L) 1L else 0L)
        }
        val maxMin = dayMinutes.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val peakIndex = dayMinutes.indices.maxByOrNull { dayMinutes[it] } ?: 0
        val dayFmt = SimpleDateFormat("EEEEE", Locale.getDefault())
        val shortDayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val bars = dayCalendars.mapIndexed { idx, cal ->
            WeeklyBarPoint(
                dayInitial = dayFmt.format(cal.time).uppercase(),
                fraction = if (dayMinutes[idx] == 0L) 0.12f else (dayMinutes[idx].toFloat() / maxMin.toFloat()).coerceIn(0.2f, 1f),
                isPeak = idx == peakIndex && dayMinutes[idx] > 0L
            )
        }
        val peakDayLabel = "Peak: ${shortDayFmt.format(dayCalendars[peakIndex].time)} ${formatDuration(dayMinutes[peakIndex])}"

        val songCount = weekEntries.map { it.trackId }.distinct().size
        val ministryCount = weekEntries.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct().size
        val activeDays = dayMinutes.count { it > 0L }.coerceAtLeast(1)
        val summarySubtitle = "$activeDays days of devotion • $songCount songs across ${ministryCount.coerceAtLeast(1)} ministries."

        val topArtist = weekEntries.groupBy { it.artist.trim() }
            .filterKeys { it.isNotBlank() }
            .maxByOrNull { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            ?.key
            ?: "Victory Worship"
        val topMinistry = ExploreCatalogData.ministries.firstOrNull { it.name.equals(topArtist, ignoreCase = true) }
            ?: WorshipMinistry(
                id = "artist-${topArtist.lowercase().replace(" ", "-")}",
                name = topArtist,
                avatarUrl = weekEntries.firstOrNull { it.artist.equals(topArtist, ignoreCase = true) }?.artworkUrl.orEmpty(),
                useSecondaryRing = false,
                accentHue = 0xFF7C5CFF
            )

        val tracks = weekEntries.map { it.toWorshipTrack() }
        val langCounts = tracks.groupingBy { SongInspectorCatalog.languageBadgeFor(it) }.eachCount()
        val topLangCode = langCounts.maxByOrNull { it.value }?.key ?: "EN"
        val topLangPct = ((langCounts[topLangCode] ?: 1) * 100 / tracks.size.coerceAtLeast(1)).coerceIn(1, 100)
        val topLangName = when (topLangCode) {
            "TL" -> "Tagalog"
            "CEB" -> "Bisaya"
            else -> "English"
        }

        val groupedTracks = weekEntries.groupBy { it.trackId }
        val topTrackEntries = groupedTracks.maxByOrNull { (_, list) -> list.sumOf { it.playCount } }?.value ?: weekEntries
        val topEntry = topTrackEntries.first()
        val topPlays = topTrackEntries.sumOf { it.playCount }.coerceAtLeast(1)
        val topTrack = topEntry.toWorshipTrack()

        val rangeFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val startDate = rangeFmt.format(dayCalendars.first().time)
        val endDate = SimpleDateFormat("d", Locale.getDefault()).format(dayCalendars.last().time)
        val milestoneDays = milestoneWeek * 7
        val milestoneLabel = "$milestoneDays-Day Milestone • $startDate–$endDate"

        return WeeklyRecapUiModel(
            milestoneLabel = milestoneLabel,
            summarySubtitle = summarySubtitle,
            totalDurationLabel = totalDurationLabel,
            peakDayLabel = peakDayLabel,
            bars = bars,
            topMinistry = topMinistry,
            topLanguageCode = topLangCode,
            topLanguageLabel = "$topLangName $topLangPct%",
            topTrack = topTrack,
            topTrackSubtitle = "${topEntry.artist.ifBlank { "Worship Ministry" }} • $topPlays ${if (topPlays == 1) "play" else "plays"}",
            shareSummary = "WorshipHim Music — $milestoneLabel\n$totalDurationLabel in worship ($summarySubtitle)\n#1 Song: ${topTrack.title} — ${topTrack.artist}"
        )
    }

    private fun formatDuration(totalMinutes: Long): String =
        if (totalMinutes >= 60L) "${totalMinutes / 60L}h ${totalMinutes % 60L}m" else "${totalMinutes}m"
}
