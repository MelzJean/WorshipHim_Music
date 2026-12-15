package com.casipong.worshiphim.music.core.domain.model

data class ArtistSongItem(
    val rank: Int,
    val streamsLabel: String,
    val track: WorshipTrack
)

data class ArtistAlbumItem(
    val id: String,
    val title: String,
    val yearAndType: String,
    val artworkUrl: String,
    val accentHue: Long
)

data class ArtistProfileData(
    val name: String,
    val monthlyListeners: String,
    val heroImageUrl: String,
    val popularSongs: List<ArtistSongItem>,
    val albums: List<ArtistAlbumItem>
)

data class PlaylistTrackItem(
    val track: WorshipTrack,
    val durationLabel: String,
    val isDownloaded: Boolean
)

data class PlaylistDetailData(
    val id: String,
    val title: String,
    val metaLabel: String,
    val coverUrl: String,
    val accentHue: Long,
    val tracks: List<PlaylistTrackItem>
)
