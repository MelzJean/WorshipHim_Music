package com.casipong.worshiphim.music.feature.playlist

import com.casipong.worshiphim.music.core.domain.model.ArtistAlbumItem
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
object PlaylistCatalogData {
    fun forPlaylist(item: LibraryCollectionItem, tracks: List<PlaylistTrackItem> = emptyList()): PlaylistDetailData =
        PlaylistDetailData(
            id = item.id,
            title = item.title,
            metaLabel = item.subtitle,
            coverUrl = item.artworkUrl,
            accentHue = item.accentHue,
            tracks = tracks
        )

    fun forAlbum(album: ArtistAlbumItem, tracks: List<PlaylistTrackItem> = emptyList()): PlaylistDetailData =
        PlaylistDetailData(
            id = album.id,
            title = album.title,
            metaLabel = album.yearAndType,
            coverUrl = album.artworkUrl,
            accentHue = album.accentHue,
            tracks = tracks
        )

    fun forArtist(ministry: com.casipong.worshiphim.music.core.domain.model.WorshipMinistry, tracks: List<PlaylistTrackItem> = emptyList()): PlaylistDetailData =
        PlaylistDetailData(
            id = "artist-${ministry.id}",
            title = ministry.name,
            metaLabel = "Top worship tracks",
            coverUrl = ministry.avatarUrl,
            accentHue = ministry.accentHue,
            tracks = tracks
        )
}
