package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.RecapTopTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.network.StreamUrlCache
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class WorshipRecapPeriod(val label: String) {
    YESTERDAY("Yesterday"),
    WEEKLY("Last 7 Days"),
    LAST_MONTH("Last Month"),
    THIS_MONTH("This Month"),
    YEARLY("Annual")
}

data class WorshipRecapUiState(
    val period: WorshipRecapPeriod,
    val titleLabel: String,
    val streakLabel: String,
    val totalDurationLabel: String,
    val summaryText: String,
    val peakHourLabel: String,
    val soakingLabel: String,
    val audioLabel: String,
    val topMinistry: WorshipMinistry,
    val topMinistryHours: String,
    val topStyleLabel: String,
    val topStylePercent: String,
    val languageShares: List<MonthlyLanguageShare>,
    val topTracks: List<RecapTopTrackItem>,
    val shareSummary: String
)

internal object WorshipRecapCalculator {
    suspend fun build(container: AppContainer, allEntries: List<DailyPlaybackEntity>, period: WorshipRecapPeriod): WorshipRecapUiState {
        val now = Calendar.getInstance()
        val (entries, title) = entriesForPeriod(allEntries, period, now)
        val rawMs = entries.sumOf { it.totalListenedMs }
        val totalMinutes = if (entries.isEmpty()) 0L else (rawMs / 60_000L).coerceAtLeast(1L)
        val totalDuration = formatHoursMinutes(totalMinutes)
        val songCount = entries.map { it.trackId }.distinct().size
        val totalPlays = entries.sumOf { it.playCount }.coerceAtLeast(songCount)
        val ministries = entries.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct()
        val streak = computeStreakDays(allEntries.map { it.dayKey }.distinct())
        val peakHour = peakHourLabel(entries)
        val soakingDays = entries.filter { it.genreName == HomeGenre.SOAKING.name }.map { it.dayKey }.distinct().size
        val soakingLabel = if (soakingDays > 0) "$soakingDays ${if (soakingDays == 1) "Day" else "Days"}" else "0 Days"

        val ministryGroups = entries.groupBy { it.artist.trim() }.filterKeys { it.isNotBlank() }
        val artistByNorm = ExploreCatalogData.ministries.associateBy { normalizeArtistKey(it.name) }
        val topMinistryEntry = ministryGroups.entries.maxByOrNull { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
        val topMinistry = topMinistryEntry?.let { (name, list) -> artistByNorm[normalizeArtistKey(name)] ?: fallbackMinistry(name).copy(avatarUrl = list.firstOrNull()?.artworkUrl.orEmpty()) }
            ?: ExploreCatalogData.ministries.first()
        val topMinistryHours = topMinistryEntry?.let { (_, list) -> formatHoursMinutes((list.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)) } ?: "0m"

        val genreGroups = entries.groupBy { runCatching { HomeGenre.valueOf(it.genreName) }.getOrNull() ?: HomeGenre.FOR_YOU }
        val totalGenreMs = genreGroups.values.sumOf { list -> list.sumOf { it.totalListenedMs } }.coerceAtLeast(1L)
        val topGenre = genreGroups.maxByOrNull { (_, list) -> list.sumOf { it.totalListenedMs } }
        val topStyle = (topGenre?.key ?: HomeGenre.FOR_YOU).let { if (it == HomeGenre.FOR_YOU) "Worship Mix" else it.label }
        val topStylePct = (((topGenre?.value?.sumOf { it.totalListenedMs } ?: 0L) * 100f) / totalGenreMs.toFloat()).toInt().coerceIn(0, 100)

        val langCounts = entries.groupBy { recapLanguageBadge(it.title, it.artist) }.mapValues { (_, e) -> e.sumOf { it.totalListenedMs }.coerceAtLeast(1L) }
        val totalLang = langCounts.values.sum().coerceAtLeast(1L)
        val languageShares = langCounts.entries.sortedByDescending { it.value }.take(3).map { (code, v) -> MonthlyLanguageShare(code, ((v * 100f) / totalLang).toInt().coerceIn(1, 100)) }

        val savedDao = container.database.savedTrackDao()
        val topTracks = entries.groupBy { it.trackId }.values
            .sortedByDescending { list -> list.sumOf { it.playCount * 10_000L + it.totalListenedMs } }
            .take(10).mapIndexed { idx, list ->
                val first = list.maxByOrNull { it.lastPlayedAt } ?: list.first()
                val plays = list.sumOf { it.playCount }.coerceAtLeast(1)
                val track = first.toWorshipTrack(savedDao.getById(first.trackId)).let { t ->
                    val url = t.streamUrl.ifBlank { StreamUrlCache.watchUrlFromTrackId(t.id) }
                    t.copy(streamUrl = url, lowBitrateUrl = t.lowBitrateUrl.ifBlank { url })
                }
                RecapTopTrackItem(rank = idx + 1, track = track, playCountLabel = "$plays ${if (plays == 1) "play" else "plays"}")
            }

        val summary = if (entries.isEmpty()) "Start listening to worship songs to build your recap."
        else "You listened to $totalPlays ${if (totalPlays == 1) "play" else "plays"} across ${ministries.size.coerceAtLeast(1)} worship ${if (ministries.size == 1) "ministry" else "ministries"}."
        val share = buildString {
            appendLine("WorshipHim Music — $title Recap")
            appendLine("$totalDuration in worship ($totalPlays plays across ${ministries.size.coerceAtLeast(1)} ministries)")
            topTracks.take(3).forEach { appendLine("${it.rank}. ${it.track.title} — ${it.track.artist}") }
        }.trim()

        return WorshipRecapUiState(
            period = period, titleLabel = title, streakLabel = if (streak > 0) "$streak-Day Streak" else "",
            totalDurationLabel = totalDuration, summaryText = summary, peakHourLabel = peakHour,
            soakingLabel = soakingLabel, audioLabel = if (entries.isEmpty()) "—" else "In-app", topMinistry = topMinistry,
            topMinistryHours = topMinistryHours, topStyleLabel = topStyle, topStylePercent = "$topStylePct%",
            languageShares = languageShares, topTracks = topTracks, shareSummary = share
        )
    }

    private fun entriesForPeriod(all: List<DailyPlaybackEntity>, period: WorshipRecapPeriod, now: Calendar): Pair<List<DailyPlaybackEntity>, String> {
        return when (period) {
            WorshipRecapPeriod.YESTERDAY -> {
                val cal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                val key = currentDayKey(cal)
                all.filter { it.dayKey == key } to "Yesterday"
            }
            WorshipRecapPeriod.WEEKLY -> {
                val keys = (7 downTo 1).map { d -> currentDayKey((now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -d) }) }.toSet()
                all.filter { it.dayKey in keys } to "Last 7 Days"
            }
            WorshipRecapPeriod.THIS_MONTH -> {
                val prefix = SimpleDateFormat("yyyy-MM", Locale.US).format(now.time)
                all.filter { it.dayKey.startsWith(prefix) } to SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.time)
            }
            WorshipRecapPeriod.LAST_MONTH -> {
                val cal = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -1) }
                val prefix = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
                all.filter { it.dayKey.startsWith(prefix) } to SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
            }
            WorshipRecapPeriod.YEARLY -> {
                val targetYear = targetAnnualYear(all, now)
                all.filter { it.dayKey.startsWith("$targetYear-") } to "$targetYear Annual"
            }
        }
    }

    fun targetAnnualYear(all: List<DailyPlaybackEntity>, now: Calendar = Calendar.getInstance()): Int {
        val currentYear = now.get(Calendar.YEAR)
        val prevYear = currentYear - 1
        val hasCurrent = all.any { it.dayKey.startsWith("$currentYear-") }
        val hasPrev = all.any { it.dayKey.startsWith("$prevYear-") }
        return if (now.get(Calendar.MONTH) == Calendar.JANUARY) {
            when {
                hasPrev -> prevYear
                hasCurrent -> currentYear
                else -> prevYear
            }
        } else {
            when {
                hasCurrent -> currentYear
                hasPrev -> prevYear
                else -> currentYear
            }
        }
    }

    private fun peakHourLabel(entries: List<DailyPlaybackEntity>): String {
        val peak = entries.mapNotNull { e -> e.lastPlayedAt.takeIf { it > 0L }?.let { Calendar.getInstance().apply { timeInMillis = it }.get(Calendar.HOUR_OF_DAY) } }
            .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: return "—"
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, peak); set(Calendar.MINUTE, 0) }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }

    private fun computeStreakDays(dayKeys: List<String>): Int {
        if (dayKeys.isEmpty()) return 0
        val set = dayKeys.toSet()
        var streak = 0
        val cursor = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) } // include yesterday/today pattern
        // count consecutive days ending today or yesterday
        val todayKey = currentDayKey(Calendar.getInstance())
        val start = if (todayKey in set) Calendar.getInstance() else cursor
        val c = (start.clone() as Calendar)
        while (currentDayKey(c) in set) { streak++; c.add(Calendar.DAY_OF_YEAR, -1) }
        return streak
    }

    private fun formatHoursMinutes(totalMinutes: Long): String =
        if (totalMinutes >= 60L) "${totalMinutes / 60L}h ${totalMinutes % 60L}m" else "${totalMinutes}m"
}
