package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import java.text.SimpleDateFormat
import java.util.Locale

data class YearlyRecapUiModel(
    val previousYear: Int,
    val currentYear: Int,
    val streakLabel: String,
    val totalHoursLabel: String,
    val breakdownLabel: String,
    val rhythmTitle: String,
    val rhythmSubtitle: String,
    val topSongs: List<MonthlySongRankItem>,
    val languageBadges: List<String>,
    val shareSummary: String
)

internal object YearlyRecapLoader {

    suspend fun buildYearlyModel(container: AppContainer, previousYear: Int, currentYear: Int): YearlyRecapUiModel? {
        val allEntries = container.database.dailyPlaybackDao().getAll()
        val yearPrefix = "$previousYear-"
        val yearEntries = allEntries.filter { it.dayKey.startsWith(yearPrefix) }
        if (yearEntries.isEmpty()) return null

        val totalMinutes = (yearEntries.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
        val totalHoursLabel = if (totalMinutes >= 60L) {
            "%,d hrs".format(totalMinutes / 60L)
        } else {
            "${totalMinutes} min"
        }

        val songCount = yearEntries.map { it.trackId }.distinct().size
        val ministryCount = yearEntries.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct().size
        val tracks = yearEntries.map { it.toWorshipTrack() }
        val langCodes = tracks.map { SongInspectorCatalog.languageBadgeFor(it) }.distinct()
        val languageBadges = langCodes.map { code ->
            when (code) {
                "TL" -> "TL • Tagalog"
                "CEB" -> "CEB • Bisaya"
                else -> "EN • English"
            }
        }
        val breakdownLabel = "%,d songs played across %d ministries and %d %s.".format(
            songCount,
            ministryCount.coerceAtLeast(1),
            languageBadges.size.coerceAtLeast(1),
            if (languageBadges.size == 1) "language" else "languages"
        )

        val longestStreak = computeLongestStreak(yearEntries.map { it.dayKey }.distinct().sorted())
        val streakLabel = "$longestStreak-day streak"

        val topGenres = yearEntries.groupBy { it.genreName }
            .entries
            .sortedByDescending { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            .mapNotNull { (name, _) -> runCatching { HomeGenre.valueOf(name) }.getOrNull() }
            .filter { it != HomeGenre.FOR_YOU }
            .take(2)
        val rhythmTitle = when {
            topGenres.size >= 2 -> "${topGenres[0].label} & ${topGenres[1].label}"
            topGenres.size == 1 -> "${topGenres[0].label} Worshipper"
            else -> "Contemplative & Praise"
        }
        val rhythmSubtitle = "Morning soaking sets & Sunday anthems."

        val topSongs = yearEntries.groupBy { it.trackId }
            .values
            .sortedByDescending { list -> list.sumOf { it.playCount } }
            .take(5)
            .mapIndexed { idx, list ->
                val first = list.first()
                val plays = list.sumOf { it.playCount }.coerceAtLeast(1)
                MonthlySongRankItem(
                    rank = idx + 1,
                    track = first.toWorshipTrack(),
                    subtitle = "${first.artist.ifBlank { "Worship Ministry" }} • $plays ${if (plays == 1) "play" else "plays"}"
                )
            }

        return YearlyRecapUiModel(
            previousYear = previousYear,
            currentYear = currentYear,
            streakLabel = streakLabel,
            totalHoursLabel = totalHoursLabel,
            breakdownLabel = breakdownLabel,
            rhythmTitle = rhythmTitle,
            rhythmSubtitle = rhythmSubtitle,
            topSongs = topSongs,
            languageBadges = languageBadges,
            shareSummary = "WorshipHim Music — $previousYear Year in Worship\n$totalHoursLabel ($streakLabel)\n#1 Song: ${topSongs.firstOrNull()?.track?.title ?: "Worship"}"
        )
    }

    private fun computeLongestStreak(sortedDayKeys: List<String>): Int {
        if (sortedDayKeys.isEmpty()) return 1
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var best = 1
        var current = 1
        var prevTime = runCatching { fmt.parse(sortedDayKeys.first())?.time }.getOrNull() ?: return 1
        val oneDayMs = 86_400_000L
        for (i in 1 until sortedDayKeys.size) {
            val t = runCatching { fmt.parse(sortedDayKeys[i])?.time }.getOrNull() ?: continue
            val diffDays = ((t - prevTime) / oneDayMs).toInt()
            current = if (diffDays == 1) current + 1 else 1
            if (current > best) best = current
            prevTime = t
        }
        return best
    }
}
