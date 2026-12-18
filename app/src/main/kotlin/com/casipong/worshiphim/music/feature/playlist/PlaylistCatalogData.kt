package com.casipong.worshiphim.music.feature.playlist

import com.casipong.worshiphim.music.core.domain.model.ArtistAlbumItem
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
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

    fun forAlbumTracks(album: ArtistAlbumItem, tracks: List<WorshipTrack>): PlaylistDetailData =
        forAlbum(
            album = album,
            tracks = tracks.map { track ->
                val total = (track.durationMs / 1000L).coerceAtLeast(0L).toInt()
                PlaylistTrackItem(
                    track = track,
                    durationLabel = "%d:%02d".format(total / 60, total % 60),
                    isDownloaded = track.isLocal
                )
            }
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

    fun forLikedTracks(likedTracks: List<WorshipTrack>): PlaylistDetailData =
        forShelf(id = "liked-worship", title = "Liked Worship", tracks = likedTracks, metaLabel = "${likedTracks.size} saved songs")

    fun forShelf(
        title: String,
        tracks: List<WorshipTrack>,
        id: String = "shelf-${title.lowercase().replace(" ", "-")}",
        metaLabel: String = "${tracks.size} worship songs"
    ): PlaylistDetailData =
        PlaylistDetailData(
            id = id,
            title = title,
            metaLabel = metaLabel,
            coverUrl = tracks.firstOrNull()?.artworkUrl.orEmpty(),
            accentHue = tracks.firstOrNull()?.accentHue ?: 0xFF7C5CFF,
            tracks = tracks.map { track ->
                val total = (track.durationMs / 1000L).coerceAtLeast(0L).toInt()
                PlaylistTrackItem(
                    track = track,
                    durationLabel = "%d:%02d".format(total / 60, total % 60),
                    isDownloaded = track.isLocal
                )
            }
        )
}
