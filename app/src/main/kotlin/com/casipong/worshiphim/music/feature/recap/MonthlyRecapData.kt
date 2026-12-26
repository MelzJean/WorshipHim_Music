package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthlyWeekBar(val label: String, val hoursLabel: String, val fraction: Float, val isPeak: Boolean)
data class MonthlySongRankItem(val rank: Int, val track: WorshipTrack, val subtitle: String, val badge: String)
data class MonthlyMinistryRankItem(val rankLabel: String, val ministry: WorshipMinistry, val hoursLabel: String)
data class MonthlyLanguageShare(val code: String, val percent: Int)
data class MonthlyRecapUiModel(
    val monthTitle: String,
    val deltaLabel: String,
    val totalDurationLabel: String,
    val totalSongsLabel: String,
    val weekBars: List<MonthlyWeekBar>,
    val leftChipLabel: String,
    val rightChipLabel: String,
    val topSongs: List<MonthlySongRankItem>,
    val ministriesCountLabel: String,
    val topMinistries: List<MonthlyMinistryRankItem>,
    val bestStreakLabel: String,
    val peakHourLabel: String,
    val activeDaysLabel: String,
    val totalPlaysLabel: String,
    val languageShares: List<MonthlyLanguageShare>,
    val audioSummaryLabel: String,
    val lyricQuote: String?,
    val lyricQuoteAttribution: String?,
    val shareSummary: String
)

internal object MonthlyRecapLoader {
    suspend fun buildMonthlyModel(container: AppContainer, monthCal: Calendar): MonthlyRecapUiModel? {
        val allEntries = container.database.dailyPlaybackDao().getAll()
        if (allEntries.isEmpty()) return null
        val monthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(monthCal.time)
        val monthEntries = allEntries.filter { it.dayKey.startsWith(monthPrefix) }
        if (monthEntries.isEmpty()) return null

        val totalMinutes = (monthEntries.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
        val totalDurationLabel = formatHoursMinutes(totalMinutes)
        val songCount = monthEntries.map { it.trackId }.distinct().size
        val totalPlays = monthEntries.sumOf { it.playCount }.coerceAtLeast(songCount)
        val ministryGroups = monthEntries.groupBy { it.artist.trim() }.filterKeys { it.isNotBlank() }
        val totalSongsLabel = "$songCount ${if (songCount == 1) "song" else "songs"}"

        val prevMonth = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -1) }
        val prevPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(prevMonth.time)
        val prevMinutes = (allEntries.filter { it.dayKey.startsWith(prevPrefix) }.sumOf { it.totalListenedMs } / 60_000L)
        val deltaLabel = if (prevMinutes > 0L) {
            val pct = (((totalMinutes - prevMinutes) * 100f) / prevMinutes.toFloat()).toInt()
            when { pct > 0 -> "+$pct% vs ${monthShort(prevMonth)}"; pct < 0 -> "$pct% vs ${monthShort(prevMonth)}"; else -> "Same as ${monthShort(prevMonth)}" }
        } else "Last Month"

        val weekBars = buildWeekBars(monthEntries, monthCal)
        val soakingDays = monthEntries.filter { it.genreName == HomeGenre.SOAKING.name }.map { it.dayKey }.distinct().size
        val leftChipLabel = if (soakingDays > 0) "$soakingDays Soaking ${if (soakingDays == 1) "Day" else "Days"}" else "${monthEntries.map { it.dayKey }.distinct().size} Active Days"
        val rightChipLabel = "$totalPlays Total Plays"

        val savedDao = container.database.savedTrackDao()
        val topSongs = monthEntries.groupBy { it.trackId }.values
            .sortedByDescending { list -> list.sumOf { it.playCount * 10_000L + it.totalListenedMs } }
            .take(5).mapIndexed { idx, list ->
                val first = list.maxByOrNull { it.lastPlayedAt } ?: list.first()
                val plays = list.sumOf { it.playCount }.coerceAtLeast(1)
                val track = first.toWorshipTrack(savedDao.getById(first.trackId))
                MonthlySongRankItem(idx + 1, track, "${first.artist.ifBlank { "Worship Ministry" }} • $plays ${if (plays == 1) "play" else "plays"}", recapLanguageBadge(first.title, first.artist))
            }

        val artistByNorm = ExploreCatalogData.ministries.associateBy { normalizeArtistKey(it.name) }
        val topMinistries = ministryGroups.entries.sortedByDescending { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            .take(2).mapIndexed { idx, (name, list) ->
                val mins = (list.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
                val ministry = artistByNorm[normalizeArtistKey(name)] ?: fallbackMinistry(name).copy(avatarUrl = list.firstOrNull()?.artworkUrl.orEmpty(), useSecondaryRing = idx == 1)
                MonthlyMinistryRankItem("#${idx + 1} Ministry", ministry, formatHoursMinutes(mins))
            }

        val bestStreak = bestStreakDays(monthEntries.map { it.dayKey }.distinct())
        val peakHourLabel = peakHourLabel(monthEntries)
        val activeDays = monthEntries.map { it.dayKey }.distinct().size
        val langCounts = monthEntries.groupBy { recapLanguageBadge(it.title, it.artist) }.mapValues { (_, e) -> e.sumOf { it.totalListenedMs }.coerceAtLeast(1L) }
        val totalLang = langCounts.values.sum().coerceAtLeast(1L)
        val languageShares = langCounts.entries.sortedByDescending { it.value }.take(3)
            .map { (code, v) -> MonthlyLanguageShare(code, ((v * 100f) / totalLang).toInt().coerceIn(1, 100)) }

        val topSaved = topSongs.firstOrNull()?.track?.let { savedDao.getById(it.id) }
        val lyricQuote = lyricQuote(topSaved)
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(monthCal.time)
        val topSong = topSongs.firstOrNull()
        return MonthlyRecapUiModel(
            monthTitle = monthTitle,
            deltaLabel = deltaLabel,
            totalDurationLabel = totalDurationLabel,
            totalSongsLabel = totalSongsLabel,
            weekBars = weekBars,
            leftChipLabel = leftChipLabel,
            rightChipLabel = rightChipLabel,
            topSongs = topSongs,
            ministriesCountLabel = "${ministryGroups.size.coerceAtLeast(1)} ${if (ministryGroups.size == 1) "ministry" else "ministries"}",
            topMinistries = topMinistries,
            bestStreakLabel = "$bestStreak ${if (bestStreak == 1) "Day" else "Days"}",
            peakHourLabel = peakHourLabel,
            activeDaysLabel = "$activeDays ${if (activeDays == 1) "Day" else "Days"}",
            totalPlaysLabel = "$totalPlays Plays",
            languageShares = languageShares,
            audioSummaryLabel = "Your worship month",
            lyricQuote = lyricQuote,
            lyricQuoteAttribution = if (lyricQuote != null && topSong != null) "${topSong.track.title} • ${topSong.track.artist}" else null,
            shareSummary = "WorshipHim Music — $monthTitle\n$totalDurationLabel in worship ($totalSongsLabel)\n#1 Song: ${topSong?.track?.title ?: "Worship"} — ${topSong?.track?.artist.orEmpty()}"
        )
    }

    private fun buildWeekBars(monthEntries: List<com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity>, monthCal: Calendar): List<MonthlyWeekBar> {
        val maxDay = (monthCal.clone() as Calendar).getActualMaximum(Calendar.DAY_OF_MONTH)
        val buckets = (0 until 4).map { i ->
            val start = i * 7 + 1
            val end = if (i == 3) maxDay else (i + 1) * 7
            val mins = monthEntries.filter { entry -> val d = entry.dayKey.takeLast(2).toIntOrNull() ?: 0; d in start..end }.sumOf { it.totalListenedMs } / 60_000L
            Triple("Wk ${i + 1}", mins, i)
        }
        val maxMins = buckets.maxOf { it.second }.coerceAtLeast(1L)
        val peak = buckets.maxByOrNull { it.second }?.third ?: 3
        return buckets.map { (label, mins, idx) ->
            val hours = mins / 60f
            val hLabel = if (mins >= 60L) String.format(Locale.US, "%.1fh", hours) else "${mins}m"
            MonthlyWeekBar(label, hLabel, if (mins <= 0L) 0.08f else (mins.toFloat() / maxMins.toFloat()).coerceIn(0.12f, 1f), idx == peak && mins > 0L)
        }
    }

    private fun bestStreakDays(dayKeys: List<String>): Int {
        if (dayKeys.isEmpty()) return 0
        val sorted = dayKeys.sorted()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        var best = 1; var cur = 1
        for (i in 1 until sorted.size) {
            val prev = runCatching { fmt.parse(sorted[i - 1])?.time ?: 0L }.getOrDefault(0L)
            val now = runCatching { fmt.parse(sorted[i])?.time ?: 0L }.getOrDefault(0L)
            val diffDays = ((now - prev) / 86_400_000L).toInt()
            if (diffDays == 1) { cur++; if (cur > best) best = cur } else if (diffDays > 1) cur = 1
        }
        return best
    }

    private fun peakHourLabel(entries: List<com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity>): String {
        val hours = entries.mapNotNull { e -> e.lastPlayedAt.takeIf { it > 0L }?.let { Calendar.getInstance().apply { timeInMillis = it }.get(Calendar.HOUR_OF_DAY) } }
        val peak = hours.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: return "—"
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, peak); set(Calendar.MINUTE, 0) }
        return SimpleDateFormat("h:00 a", Locale.getDefault()).format(cal.time)
    }

    private fun lyricQuote(saved: com.casipong.worshiphim.music.core.data.local.SavedTrackEntity?): String? {
        val plain = saved?.lyricsPlain?.lineSequence()?.map { it.trim() }?.firstOrNull { it.length >= 12 && !it.startsWith("[") }
        if (!plain.isNullOrBlank()) return "“$plain”"
        val lrc = saved?.lyricsLrc?.lineSequence()?.map { it.replace(Regex("^\\[[^]]+]\\s*"), "").trim() }?.firstOrNull { it.length >= 12 }
        return if (lrc.isNullOrBlank()) null else "“$lrc”"
    }

    private fun formatHoursMinutes(totalMinutes: Long): String = if (totalMinutes >= 60L) "${totalMinutes / 60L}h ${totalMinutes % 60L}m" else "${totalMinutes}m"
    private fun monthShort(cal: Calendar): String = SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time)
}
