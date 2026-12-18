package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.core.domain.model.ExplorePlaylistItem
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.upgradeThumbnailUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfoItem

class ExploreRemoteDataSource {
    private val avatarCache = ConcurrentHashMap<String, String>()

    suspend fun searchWorshipPlaylists(
        query: String = "Tagalog worship playlist",
        limit: Int = 8
    ): List<ExplorePlaylistItem> = withContext(Dispatchers.IO) {
        runCatching {
            NewPipeDownloader.ensureInitialized()
            val extractor = ServiceList.YouTube.getSearchExtractor(query, listOf("playlists"), "")
            extractor.fetchPage()
            extractor.initialPage.items
                .filterIsInstance<PlaylistInfoItem>()
                .mapNotNull { item ->
                    val url = item.url?.trim().orEmpty()
                    val title = item.name?.trim().orEmpty()
                    if (url.isBlank() || title.isBlank()) return@mapNotNull null
                    val rawThumb = item.thumbnails.maxByOrNull { it.width }?.url?.trim().orEmpty()
                    ExplorePlaylistItem(
                        id = "pl-${url.hashCode()}",
                        title = title,
                        curator = item.uploaderName?.trim().orEmpty().ifBlank { "Worship Ministry" },
                        trackCount = item.streamCount.coerceAtLeast(0L),
                        artworkUrl = upgradeThumbnailUrl(rawThumb),
                        playlistUrl = url
                    )
                }
                .distinctBy { it.playlistUrl }
                .take(limit)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPlaylistTracks(
        playlistUrl: String,
        limit: Int = 15
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val cleanUrl = playlistUrl.trim()
        if (cleanUrl.isBlank()) return@withContext emptyList()
        runCatching {
            NewPipeDownloader.ensureInitialized()
            val info = PlaylistInfo.getInfo(ServiceList.YouTube, cleanUrl)
            info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toWorshipTrack(HomeGenre.FOR_YOU, "worship") }
                .distinctBy { it.id }
                .take(limit)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchMinistryAvatar(ministryName: String): String? = withContext(Dispatchers.IO) {
        val clean = ministryName.trim()
        if (clean.isBlank()) return@withContext null
        avatarCache[clean.lowercase()]?.let { return@withContext it }
        runCatching {
            NewPipeDownloader.ensureInitialized()
            val extractor = ServiceList.YouTube.getSearchExtractor(clean, listOf("channels"), "")
            extractor.fetchPage()
            val channel = extractor.initialPage.items
                .filterIsInstance<ChannelInfoItem>()
                .firstOrNull { !it.thumbnails.isNullOrEmpty() }
            val rawThumb = channel?.thumbnails?.maxByOrNull { it.width }?.url?.trim().orEmpty()
            rawThumb.takeIf { it.isNotBlank() }?.let { upgradeThumbnailUrl(it) }
        }.getOrNull()?.also { avatarCache[clean.lowercase()] = it }
    }
}
