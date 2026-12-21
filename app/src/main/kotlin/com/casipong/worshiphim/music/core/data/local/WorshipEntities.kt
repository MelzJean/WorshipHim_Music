package com.casipong.worshiphim.music.core.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

@Entity(tableName = "saved_tracks")
data class SavedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val subtitle: String,
    val artworkUrl: String,
    val genreName: String,
    val accentHue: Long,
    val streamUrl: String,
    val lowBitrateUrl: String,
    val bitrateKbps: Int,
    val durationMs: Long,
    val isLiveRadio: Boolean,
    val isLocal: Boolean,
    val isFavorite: Boolean = false,
    val localUri: String = "",
    val downloadedAt: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val lyricsLrc: String = "",
    val lyricsPlain: String = ""
) {
    fun toDomain(): WorshipTrack = WorshipTrack(
        id = id,
        title = title,
        artist = artist,
        subtitle = subtitle,
        artworkUrl = artworkUrl,
        genre = runCatching { HomeGenre.valueOf(genreName) }.getOrDefault(HomeGenre.FOR_YOU),
        accentHue = accentHue,
        streamUrl = streamUrl.ifBlank { localUri },
        lowBitrateUrl = lowBitrateUrl.ifBlank { streamUrl.ifBlank { localUri } },
        bitrateKbps = bitrateKbps,
        durationMs = durationMs,
        isLiveRadio = isLiveRadio,
        isLocal = isLocal
    )

    companion object {
        fun fromDomain(
            track: WorshipTrack,
            isFavorite: Boolean = false,
            localUri: String = "",
            downloadedAt: Long = 0L,
            fileSizeBytes: Long = 0L,
            lastPlayedAt: Long = 0L,
            lyricsLrc: String = "",
            lyricsPlain: String = ""
        ): SavedTrackEntity = SavedTrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            subtitle = track.subtitle,
            artworkUrl = track.artworkUrl,
            genreName = track.genre.name,
            accentHue = track.accentHue,
            streamUrl = track.streamUrl,
            lowBitrateUrl = track.lowBitrateUrl,
            bitrateKbps = track.bitrateKbps,
            durationMs = track.durationMs,
            isLiveRadio = track.isLiveRadio,
            isLocal = track.isLocal,
            isFavorite = isFavorite,
            localUri = localUri,
            downloadedAt = downloadedAt,
            fileSizeBytes = fileSizeBytes,
            lastPlayedAt = lastPlayedAt,
            lyricsLrc = lyricsLrc,
            lyricsPlain = lyricsPlain
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_track_cross_ref",
    primaryKeys = ["playlistId", "trackId"],
    indices = [Index(value = ["trackId"])]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistTrackCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "trackId"
        )
    )
    val tracks: List<SavedTrackEntity>
)

@Entity(tableName = "playback_history", primaryKeys = ["trackId", "monthKey"])
data class PlaybackHistoryEntity(
    val trackId: String,
    val monthKey: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val playCount: Int = 0,
    val totalListenedMs: Long = 0L,
    val lastPlayedAt: Long = 0L
)

@Entity(tableName = "daily_playback", primaryKeys = ["trackId", "dayKey"])
data class DailyPlaybackEntity(
    val trackId: String,
    val dayKey: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val genreName: String = "FOR_YOU",
    val playCount: Int = 0,
    val totalListenedMs: Long = 0L,
    val lastPlayedAt: Long = 0L
)
