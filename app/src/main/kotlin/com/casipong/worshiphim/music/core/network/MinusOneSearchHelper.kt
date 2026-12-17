package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem

internal object MinusOneSearchHelper {
    suspend fun search(title: String, artist: String): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val query = "${title.trim()} ${artist.trim()} minus one instrumental".trim()
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            NewPipeDownloader.ensureInitialized()
            val extractor = ServiceList.YouTube.getSearchExtractor(query, emptyList(), "")
            extractor.fetchPage()
            extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .filter { it.duration in 60L..720L }
                .mapNotNull { item ->
                    val videoId = extractYouTubeId(item.url) ?: return@mapNotNull null
                    val thumb = item.thumbnails.maxByOrNull { it.width * it.height }?.url
                        ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                    val resolvedTitle = item.name?.trim().orEmpty().ifBlank { "$title (Minus-One)" }
                    val resolvedArtist = item.uploaderName?.trim().orEmpty().ifBlank { artist }
                    WorshipTrack(
                        id = "yt-$videoId",
                        title = resolvedTitle,
                        artist = resolvedArtist,
                        subtitle = "$resolvedArtist • Minus-One",
                        artworkUrl = thumb,
                        streamUrl = item.url.orEmpty(),
                        durationMs = (item.duration.takeIf { it > 0L } ?: 240L) * 1000L,
                        genre = HomeGenre.ACOUSTIC,
                        accentHue = 0xFF7C5CFF
                    )
                }
        }.getOrDefault(emptyList())
    }

    private fun extractYouTubeId(url: String?): String? {
        val raw = url?.trim().orEmpty()
        return Regex("""(?:v=|youtu\.be/|shorts/)([A-Za-z0-9_-]{11})""").find(raw)?.groupValues?.getOrNull(1)
    }
}
