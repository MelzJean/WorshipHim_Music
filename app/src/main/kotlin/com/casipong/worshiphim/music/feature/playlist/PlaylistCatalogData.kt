package com.casipong.worshiphim.music.feature.playlist

import com.casipong.worshiphim.music.core.domain.model.ArtistAlbumItem
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
import com.casipong.worshiphim.music.feature.home.HomeCatalogData

object PlaylistCatalogData {
    private val defaultTracks = listOf(
        PlaylistTrackItem(HomeCatalogData.spotlightTrack, "5:12", isDownloaded = true),
        PlaylistTrackItem(HomeCatalogData.quickPicks[2], "4:56", isDownloaded = true),
        PlaylistTrackItem(HomeCatalogData.trendingTracks[2], "4:18", isDownloaded = true),
        PlaylistTrackItem(HomeCatalogData.trendingTracks[1], "6:42", isDownloaded = false),
        PlaylistTrackItem(HomeCatalogData.devotionalHymns[0], "4:09", isDownloaded = true)
    )

    fun forPlaylist(item: LibraryCollectionItem): PlaylistDetailData = PlaylistDetailData(
        id = item.id,
        title = item.title,
        metaLabel = "18 songs • 1h 24m • Lossless Spatial",
        coverUrl = item.artworkUrl,
        accentHue = item.accentHue,
        tracks = defaultTracks
    )

    fun forAlbum(album: ArtistAlbumItem): PlaylistDetailData = PlaylistDetailData(
        id = album.id,
        title = album.title,
        metaLabel = "${album.yearAndType} • Lossless Spatial",
        coverUrl = album.artworkUrl,
        accentHue = album.accentHue,
        tracks = defaultTracks
    )
}
