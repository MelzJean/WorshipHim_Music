package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import java.text.SimpleDateFormat
import java.util.Locale

data class YearMonthBar(val label: String, val hours: Int, val fraction: Float, val isPeak: Boolean)
data class YearlyMinistryItem(val ministry: WorshipMinistry, val hoursLabel: String)

data class YearlyRecapUiModel(
    val previousYear: Int,
    val currentYear: Int,
    val streakLabel: String,
    val longestStreakLabel: String,
    val totalHoursLabel: String,
    val breakdownLabel: String,
    val monthBars: List<YearMonthBar>,
    val peakMonthLabel: String,
    val journeyNote: String,
    val rhythmTitle: String,
    val rhythmSubtitle: String,
    val activeDaysLabel: String,
    val uniqueSongsLabel: String,
    val totalPlaysLabel: String,
    val topMinistries: List<YearlyMinistryItem>,
    val topSongs: List<MonthlySongRankItem>,
    val languageShares: List<MonthlyLanguageShare>,
    val shareSummary: String
)

internal object YearlyRecapLoader {
    suspend fun buildYearlyModel(container: AppContainer, previousYear: Int, currentYear: Int): YearlyRecapUiModel? {
        val allEntries = container.database.dailyPlaybackDao().getAll()
        val yearEntries = allEntries.filter { it.dayKey.startsWith("$previousYear-") }
        if (yearEntries.isEmpty()) return null

        val totalMinutes = (yearEntries.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
        val totalHoursLabel = if (totalMinutes >= 60L) "%,d hrs".format(totalMinutes / 60L) else "${totalMinutes} min"
        val songCount = yearEntries.map { it.trackId }.distinct().size
        val totalPlays = yearEntries.sumOf { it.playCount }.coerceAtLeast(songCount)
        val ministryGroups = yearEntries.groupBy { it.artist.trim() }.filterKeys { it.isNotBlank() }
        val activeDays = yearEntries.map { it.dayKey }.distinct().size

        val langCounts = yearEntries.groupBy { recapLanguageBadge(it.title, it.artist) }.mapValues { (_, e) -> e.sumOf { it.totalListenedMs }.coerceAtLeast(1L) }
        val totalLang = langCounts.values.sum().coerceAtLeast(1L)
        val languageShares = langCounts.entries.sortedByDescending { it.value }.take(5).map { (code, v) -> MonthlyLanguageShare(code, ((v * 100f) / totalLang).toInt().coerceIn(1, 100)) }
        val breakdownLabel = "%,d songs played across %d ministries and %d %s.".format(songCount, ministryGroups.size.coerceAtLeast(1), languageShares.size.coerceAtLeast(1), if (languageShares.size == 1) "language" else "languages")

        val longestStreak = computeLongestStreak(yearEntries.map { it.dayKey }.distinct().sorted())
        val streakLabel = "$longestStreak-day streak"

        val byMonth = yearEntries.groupBy { it.dayKey.substring(0, 7) }
        val monthMinutes = (1..12).map { m -> (byMonth[String.format(Locale.US, "%04d-%02d", previousYear, m)].orEmpty().sumOf { it.totalListenedMs } / 60_000L) }
        val maxMonth = monthMinutes.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val peakIdx = monthMinutes.indices.maxByOrNull { monthMinutes[it] } ?: 0
        val monthBars = (1..12).map { m ->
            val mins = monthMinutes[m - 1]
            val label = monthName(m - 1).take(1)
            YearMonthBar(label = label, hours = (mins / 60L).toInt(), fraction = if (mins <= 0L) 0.08f else (mins.toFloat() / maxMonth.toFloat()).coerceIn(0.12f, 1f), isPeak = (m - 1) == peakIdx && mins > 0L)
        }
        val peakMonthName = SimpleDateFormat("MMM", Locale.getDefault()).format(java.util.Calendar.getInstance().apply { set(java.util.Calendar.MONTH, peakIdx) }.time)
        val peakMonthLabel = "Peak: $peakMonthName ${formatHoursMinutes(monthMinutes[peakIdx])}"
        val topTwoMonths = monthMinutes.indices.sortedByDescending { monthMinutes[it] }.take(2).sorted()
        val journeyNote = if (topTwoMonths.size == 2 && monthMinutes[topTwoMonths[0]] > 0L) {
            val a = monthName(topTwoMonths[0]); val b = monthName(topTwoMonths[1])
            if (a == b) "Your worship was steady through $a." else "$a & $b were your deepest worship seasons."
        } else "Keep building your worship rhythm this year."

        val topGenres = yearEntries.groupBy { it.genreName }.entries.sortedByDescending { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            .mapNotNull { (name, _) -> runCatching { HomeGenre.valueOf(name) }.getOrNull() }.filter { it != HomeGenre.FOR_YOU }.take(2)
        val rhythmTitle = when { topGenres.size >= 2 -> "${topGenres[0].label} & ${topGenres[1].label}"; topGenres.size == 1 -> "${topGenres[0].label} Worshipper"; else -> "Contemplative & Praise" }
        val rhythmSubtitle = rhythmSubtitleFor(topGenres.firstOrNull())

        val artistByNorm = ExploreCatalogData.ministries.associateBy { normalizeArtistKey(it.name) }
        val topMinistries = ministryGroups.entries.sortedByDescending { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }.take(3).map { (name, list) ->
            val mins = (list.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
            val ministry = artistByNorm[normalizeArtistKey(name)] ?: fallbackMinistry(name).copy(avatarUrl = list.firstOrNull()?.artworkUrl.orEmpty())
            YearlyMinistryItem(ministry = ministry, hoursLabel = formatHoursMinutes(mins))
        }

        val savedDao = container.database.savedTrackDao()
        val topSongs = yearEntries.groupBy { it.trackId }.values.sortedByDescending { list -> list.sumOf { it.playCount * 10_000L + it.totalListenedMs } }.take(5).mapIndexed { idx, list ->
            val first = list.maxByOrNull { it.lastPlayedAt } ?: list.first()
            val plays = list.sumOf { it.playCount }.coerceAtLeast(1)
            val track = first.toWorshipTrack(savedDao.getById(first.trackId))
            MonthlySongRankItem(idx + 1, track, "${first.artist.ifBlank { "Worship Ministry" }} • $plays ${if (plays == 1) "play" else "plays"}", recapLanguageBadge(first.title, first.artist))
        }

        return YearlyRecapUiModel(
            previousYear = previousYear, currentYear = currentYear, streakLabel = streakLabel,
            longestStreakLabel = "$longestStreak ${if (longestStreak == 1) "Day" else "Days"}",
            totalHoursLabel = totalHoursLabel, breakdownLabel = breakdownLabel, monthBars = monthBars,
            peakMonthLabel = peakMonthLabel, journeyNote = journeyNote, rhythmTitle = rhythmTitle, rhythmSubtitle = rhythmSubtitle,
            activeDaysLabel = "$activeDays ${if (activeDays == 1) "Day" else "Days"}",
            uniqueSongsLabel = "$songCount ${if (songCount == 1) "Song" else "Songs"}",
            totalPlaysLabel = "$totalPlays Plays",
            topMinistries = topMinistries, topSongs = topSongs, languageShares = languageShares,
            shareSummary = "WorshipHim Music — $previousYear Year in Worship\n$totalHoursLabel ($streakLabel)\n#1 Song: ${topSongs.firstOrNull()?.track?.title ?: "Worship"} — ${topSongs.firstOrNull()?.track?.artist.orEmpty()}"
        )
    }

    private fun rhythmSubtitleFor(genre: HomeGenre?): String = when (genre) {
        HomeGenre.SOAKING -> "Quiet soaking sets and reflective worship."
        HomeGenre.GOSPEL_CHOIR -> "Heartfelt Tagalog worship and devotion."
        HomeGenre.ANTHEMS -> "Praise-filled worship and anthems."
        HomeGenre.HYMNS -> "Hymns and steady devotional worship."
        HomeGenre.ACOUSTIC -> "Acoustic and reflective worship."
        HomeGenre.CONTEMPORARY -> "Contemporary praise and worship."
        else -> "Morning soaking sets & Sunday anthems."
    }

    private fun monthName(index: Int): String = SimpleDateFormat("MMM", Locale.getDefault()).format(java.util.Calendar.getInstance().apply { set(java.util.Calendar.MONTH, index.coerceIn(0, 11)) }.time)
    private fun formatHoursMinutes(totalMinutes: Long): String = if (totalMinutes >= 60L) "${totalMinutes / 60L}h ${totalMinutes % 60L}m" else "${totalMinutes}m"

    private fun computeLongestStreak(sortedDayKeys: List<String>): Int {
        if (sortedDayKeys.isEmpty()) return 0
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        var best = 1; var current = 1
        var prevTime = runCatching { fmt.parse(sortedDayKeys.first())?.time }.getOrNull() ?: return 1
        for (i in 1 until sortedDayKeys.size) {
            val t = runCatching { fmt.parse(sortedDayKeys[i])?.time }.getOrNull() ?: continue
            val diffDays = ((t - prevTime) / 86_400_000L).toInt()
            current = if (diffDays == 1) current + 1 else if (diffDays > 1) 1 else current
            if (current > best) best = current
            prevTime = t
        }
        return best
    }
}
