package com.casipong.worshiphim.music.feature.recap

import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.StreamUrlCache
import com.casipong.worshiphim.music.feature.player.SongInspectorCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class YesterdaySessionSlice(
    val label: String,
    val minutes: Long,
    val fraction: Float
)

data class YesterdayTopSong(
    val track: WorshipTrack,
    val playsLabel: String,
    val badge: String
)

data class YesterdayRecapUiModel(
    val dateLabel: String,
    val summaryText: String,
    val minutesLabel: String,
    val avgDeltaLabel: String,
    val streakLabel: String,
    val sessions: List<YesterdaySessionSlice>,
    val topSongs: List<YesterdayTopSong>,
    val totalPlaysLabel: String,
    val languagesLabel: String,
    val topMoodLabel: String,
    val audioEngineLabel: String,
    val syncedLyricsLabel: String,
    val lyricQuote: String?,
    val lyricQuoteAttribution: String?,
    val continueTracks: List<WorshipTrack>,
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
        val avgDeltaLabel = if (priorTotals.isEmpty()) "First day" else {
            val delta = totalMinutes - (priorTotals.sum() / priorTotals.size)
            when {
                delta > 0 -> "+${delta}m vs avg"
                delta < 0 -> "${delta}m vs avg"
                else -> "On avg"
            }
        }

        val activeDays = byDay.keys
        var streak = 0
        val cursor = Calendar.getInstance().apply { timeInMillis = yesterdayCal.timeInMillis }
        while (currentDayKey(cursor) in activeDays) { streak++; cursor.add(Calendar.DAY_OF_YEAR, -1) }
        streak = streak.coerceAtLeast(1)

        val savedDao = container.database.savedTrackDao()
        val savedById = entries.associate { it.trackId to savedDao.getById(it.trackId) }
        val tracks = entries.map { entry -> entry.toWorshipTrack(savedById[entry.trackId]) }
        val topSongs = tracks.take(3).mapIndexed { index, track ->
            val entry = entries[index]
            YesterdayTopSong(
                track = track,
                playsLabel = "${entry.playCount} ${if (entry.playCount == 1) "play" else "plays"}",
                badge = if (index == 0) "" else topSongBadge(track, savedById[entry.trackId])
            )
        }
        val totalPlays = entries.sumOf { it.playCount }.coerceAtLeast(entries.size)
        val sessionCount = computeSessionCount(entries)
        val sessions = computeSessionSlices(entries)
        val languages = tracks.map { SongInspectorCatalog.languageBadgeFor(it) }.distinct().take(2).joinToString(" • ").ifBlank { "EN" }
        val topMood = topMoodLabel(entries)
        val topTrack = tracks.first()
        val topEntry = entries.first()
        val topSaved = savedById[topEntry.trackId]
        val audioEngineLabel = audioEngineLabel(topTrack, topSaved)
        val syncedLyricsCount = entries.count { idHasLyrics(savedById[it.trackId]) }
        val lyricQuote = lyricQuote(topSaved)
        val shortDate = SimpleDateFormat("MMM d", Locale.getDefault()).format(yesterdayCal.time)
        val dateLabel = "Yesterday • $shortDate"
        val minutesLabel = "$totalMinutes min"
        val streakLabel = "$streak-Day"
        val summaryText = "You spent $totalMinutes minutes in worship across $totalPlays ${if (totalPlays == 1) "song" else "songs"} and $sessionCount ${if (sessionCount == 1) "session" else "sessions"} yesterday."

        YesterdayRecapUiModel(
            dateLabel = dateLabel,
            summaryText = summaryText,
            minutesLabel = minutesLabel,
            avgDeltaLabel = avgDeltaLabel,
            streakLabel = streakLabel,
            sessions = sessions,
            topSongs = topSongs,
            totalPlaysLabel = "$totalPlays total plays",
            languagesLabel = languageSummary(tracks),
            topMoodLabel = topMood,
            audioEngineLabel = audioEngineLabel,
            syncedLyricsLabel = if (syncedLyricsCount > 0) "$syncedLyricsCount ${if (syncedLyricsCount == 1) "Song Ready" else "Songs Ready"}" else "Not available",
            lyricQuote = lyricQuote,
            lyricQuoteAttribution = if (lyricQuote != null) "${topTrack.title} • ${topTrack.artist}" else null,
            continueTracks = tracks,
            shareSummary = "WorshipHim Music — $dateLabel\n$minutesLabel of devotion ($streakLabel streak)\nMost Played: ${topTrack.title} — ${topTrack.artist}"
        )
    }

    private fun idHasLyrics(saved: SavedTrackEntity?): Boolean =
        !saved?.lyricsLrc.isNullOrBlank() || !saved?.lyricsPlain.isNullOrBlank()

    private fun audioEngineLabel(track: WorshipTrack, saved: SavedTrackEntity?): String {
        val specs = SongInspectorCatalog.inspect(track, UserSettings(), localFileBytes = saved?.fileSizeBytes?.takeIf { it > 0L })
        return when {
            specs.codecContainer.contains("FLAC", ignoreCase = true) -> "FLAC Hi-Res"
            specs.codecContainer.contains("Opus", ignoreCase = true) -> "Opus Audio"
            specs.codecContainer.contains("MP3", ignoreCase = true) -> "MP3 Audio"
            else -> "AAC Audio"
        }
    }

    private fun topSongBadge(track: WorshipTrack, saved: SavedTrackEntity?): String {
        val specs = SongInspectorCatalog.inspect(track, UserSettings(), localFileBytes = saved?.fileSizeBytes?.takeIf { it > 0L })
        return when {
            specs.codecContainer.contains("FLAC", ignoreCase = true) -> "FLAC"
            else -> SongInspectorCatalog.languageBadgeFor(track)
        }
    }

    private fun languageSummary(tracks: List<WorshipTrack>): String {
        if (tracks.isEmpty()) return "EN"
        val total = tracks.size.toFloat().coerceAtLeast(1f)
        val counts = tracks.groupingBy { SongInspectorCatalog.languageBadgeFor(it) }.eachCount()
        return counts.entries.sortedByDescending { it.value }.take(2)
            .joinToString(" • ") { (code, count) -> "$code ${((count / total) * 100).toInt()}%" }
            .ifBlank { "EN" }
    }

    private fun topMoodLabel(entries: List<DailyPlaybackEntity>): String {
        return entries.groupBy { it.genreName }
            .maxByOrNull { (_, list) -> list.sumOf { it.totalListenedMs + it.playCount * 60_000L } }
            ?.key
            ?.let { name -> runCatching { HomeGenre.valueOf(name) }.getOrNull() }
            ?.takeIf { it != HomeGenre.FOR_YOU }
            ?.label
            ?: "Worship"
    }

    private fun lyricQuote(saved: SavedTrackEntity?): String? {
        val plain = saved?.lyricsPlain?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.length >= 12 && !it.startsWith("[") }
        if (!plain.isNullOrBlank()) return "“$plain”"
        val lrc = saved?.lyricsLrc?.lineSequence()
            ?.map { it.replace(Regex("^\\[[^]]+]\\s*"), "").trim() }
            ?.firstOrNull { it.length >= 12 }
        return if (lrc.isNullOrBlank()) null else "“$lrc”"
    }

    private fun computeSessionCount(entries: List<DailyPlaybackEntity>): Int {
        val times = entries.map { it.lastPlayedAt }.filter { it > 0L }.sorted()
        if (times.isEmpty()) return 1
        var sessions = 1
        for (i in 1 until times.size) {
            if (times[i] - times[i - 1] > 45L * 60_000L) sessions++
        }
        return sessions.coerceAtLeast(1)
    }

    private fun computeSessionSlices(entries: List<DailyPlaybackEntity>): List<YesterdaySessionSlice> {
        data class Bucket(val label: String, val startHour: Int, val endHour: Int)
        val buckets = listOf(
            Bucket("Dawn", 4, 11),
            Bucket("Afternoon", 12, 17),
            Bucket("Night", 18, 23),
            Bucket("Late Night", 0, 3)
        )
        val grouped = linkedMapOf<String, MutableList<DailyPlaybackEntity>>()
        entries.forEach { entry ->
            val hour = Calendar.getInstance().apply { timeInMillis = entry.lastPlayedAt.takeIf { it > 0L } ?: System.currentTimeMillis() }
                .get(Calendar.HOUR_OF_DAY)
            val bucket = buckets.firstOrNull { hour in it.startHour..it.endHour } ?: buckets.last()
            grouped.getOrPut(bucket.label) { mutableListOf() }.add(entry)
        }
        val slices = grouped.entries.map { (label, list) ->
            val mins = (list.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L)
            val earliest = list.mapNotNull { it.lastPlayedAt.takeIf { t -> t > 0L } }.minOrNull()
            val timeLabel = earliest?.let { SimpleDateFormat("h:mm a", Locale.getDefault()).format(it) } ?: ""
            label to Pair(if (timeLabel.isBlank()) label else "$label $timeLabel", mins)
        }.sortedByDescending { it.second.second }.take(2)
        val total = slices.sumOf { it.second.second }.coerceAtLeast(1L)
        return slices.map { (_, pair) ->
            val (label, mins) = pair
            YesterdaySessionSlice(label = label, minutes = mins, fraction = (mins.toFloat() / total.toFloat()).coerceIn(0.15f, 1f))
        }.ifEmpty { listOf(YesterdaySessionSlice("Yesterday", (entries.sumOf { it.totalListenedMs } / 60_000L).coerceAtLeast(1L), 1f)) }
    }
}

internal fun DailyPlaybackEntity.toWorshipTrack(saved: SavedTrackEntity? = null): WorshipTrack {
    val genre = runCatching { HomeGenre.valueOf(genreName) }.getOrDefault(HomeGenre.FOR_YOU)
    val fallbackUrl = StreamUrlCache.watchUrlFromTrackId(trackId)
    if (saved != null) {
        val domain = saved.toDomain()
        val resolvedStream = domain.streamUrl.ifBlank { fallbackUrl }
        return domain.copy(
            genre = if (domain.genre == HomeGenre.FOR_YOU && genre != HomeGenre.FOR_YOU) genre else domain.genre,
            streamUrl = resolvedStream,
            lowBitrateUrl = domain.lowBitrateUrl.ifBlank { resolvedStream }
        )
    }
    return WorshipTrack(
        id = trackId, title = title, artist = artist,
        subtitle = "${artist.ifBlank { "Worship" }} • Worship",
        artworkUrl = artworkUrl, genre = genre, accentHue = 0xFF7C5CFF,
        streamUrl = fallbackUrl, lowBitrateUrl = fallbackUrl
    )
}
