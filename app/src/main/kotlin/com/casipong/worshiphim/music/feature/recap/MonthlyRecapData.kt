package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthlySongRankItem(
    val rank: Int,
    val track: WorshipTrack,
    val subtitle: String
)

data class MonthlyMinistryRankItem(
    val rankLabel: String,
    val ministry: WorshipMinistry,
    val hoursLabel: String
)

data class MonthlyLanguageShare(
    val code: String,
    val percent: Int
)

data class MonthlyRecapUiModel(
    val monthTitle: String,
    val badgeLabel: String,
    val countsLabel: String,
    val totalDurationLabel: String,
    val leftChipLabel: String,
    val rightChipLabel: String,
    val topSongs: List<MonthlySongRankItem>,
    val topMinistries: List<MonthlyMinistryRankItem>,
    val languageShares: List<MonthlyLanguageShare>,
    val shareSummary: String
)

internal object MonthlyRecapLoader {

    suspend fun buildMonthlyModel(container: AppContainer, milestoneMonth: Int): MonthlyRecapUiModel? {
        val allEntries = container.database.dailyPlaybackDao().getAll()
        if (allEntries.isEmpty()) return null

        val dayKeys = (30 downTo 1).map { daysAgo ->
            currentDayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) })
        }.toSet()
        val monthEntries = allEntries.filter { it.dayKey in dayKeys }
        if (monthEntries.isEmpty()) return null

        val totalMs = monthEntries.sumOf { it.totalListenedMs }
        val totalMinutes = (totalMs / 60_000L).coerceAtLeast(1L)
        val totalDurationLabel = if (totalMinutes >= 60L) "${totalMinutes / 60L}h ${totalMinutes % 60L}m" else "${totalMinutes}m"

        val songCount = monthEntries.map { it.trackId }.distinct().size
        val ministryGroups = monthEntries.groupBy { it.artist.trim() }.filterKeys { it.isNotBlank() }
        val countsLabel = "$songCount songs • ${ministryGroups.size.coerceAtLeast(1)} ministries"

        val soakingCount = monthEntries.count { it.genreName == HomeGenre.SOAKING.name }
        val activeDays = monthEntries.map { it.dayKey }.distinct().size
        val totalPlays = monthEntries.sumOf { it.playCount }.coerceAtLeast(songCount)
        val leftChipLabel = if (soakingCount > 0) "$soakingCount Soaking Plays" else "$activeDays Active Days"
        val rightChipLabel = "$totalPlays Total Plays"

        val topSongs = monthEntries.groupBy { it.trackId }
            .values
            .sortedByDescending { list -> list.sumOf { it.playCount } }
            .take(3)
            .mapIndexed { idx, list ->
                val first = list.first()
                val plays = list.sumOf { it.playCount }.coerceAtLeast(1)
                MonthlySongRankItem(
                    rank = idx + 1,
                    track = first.toWorshipTrack(),
                    subtitle = "${first.artist.ifBlank { "Worship Ministry" }} • $plays ${if (plays == 1) "play" else "plays"}"
                )
            }

        val topMinistries = ministryGroups.entries
            .sortedByDescending { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            .take(2)
            .mapIndexed { idx, (name, list) ->
                val mins = (list.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
                val hoursLabel = if (mins >= 60L) "%.1fh".format(mins / 60f) else "${mins}m"
                val ministry = ExploreCatalogData.ministries.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    ?: WorshipMinistry(
                        id = "artist-${name.lowercase().replace(" ", "-")}",
                        name = name,
                        avatarUrl = list.firstOrNull()?.artworkUrl.orEmpty(),
                        useSecondaryRing = idx == 1,
                        accentHue = 0xFF7C5CFF
                    )
                MonthlyMinistryRankItem(rankLabel = "#${idx + 1} Ministry", ministry = ministry, hoursLabel = hoursLabel)
            }

        val tracks = monthEntries.map { it.toWorshipTrack() }
        val langCounts = tracks.groupingBy { SongInspectorCatalog.languageBadgeFor(it) }.eachCount()
        val totalTrackCount = tracks.size.coerceAtLeast(1)
        val languageShares = langCounts.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { (code, count) ->
                MonthlyLanguageShare(code = code, percent = (count * 100 / totalTrackCount).coerceIn(1, 100))
            }

        val refCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(refCal.time)
        val badgeLabel = "${milestoneMonth * 30}-Day Milestone"

        return MonthlyRecapUiModel(
            monthTitle = monthTitle,
            badgeLabel = badgeLabel,
            countsLabel = countsLabel,
            totalDurationLabel = totalDurationLabel,
            leftChipLabel = leftChipLabel,
            rightChipLabel = rightChipLabel,
            topSongs = topSongs,
            topMinistries = topMinistries,
            languageShares = languageShares,
            shareSummary = "WorshipHim Music — $monthTitle ($badgeLabel)\n$totalDurationLabel in worship ($countsLabel)\n#1 Song: ${topSongs.firstOrNull()?.track?.title ?: "Worship"}"
        )
    }
}
