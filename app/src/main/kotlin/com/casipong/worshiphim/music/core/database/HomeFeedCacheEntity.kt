package com.casipong.worshiphim.music.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipSearchFilter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "home_feed_cache")
data class HomeFeedCacheEntity(
    @PrimaryKey val category: String,
    val spotlightJson: String,
    val quickPicksJson: String,
    val trendingJson: String,
    val devotionalJson: String,
    val shelvesJson: String,
    val updatedAtMs: Long
)

@Serializable
private data class CachedTrackDto(
    val id: String,
    val title: String,
    val artist: String,
    val subtitle: String,
    val artworkUrl: String,
    val genre: String,
    val accentHue: Long = 0xFF7C5CFF,
    val streamUrl: String = "",
    val lowBitrateUrl: String = "",
    val bitrateKbps: Int = 320,
    val durationMs: Long = 0L,
    val isLiveRadio: Boolean = false,
    val isLocal: Boolean = false,
    val releaseYear: Int? = null,
    val renditionTag: String? = null
)

@Serializable
private data class CachedShelfDto(
    val id: String,
    val title: String,
    val genre: String,
    val tracks: List<CachedTrackDto>
)

object HomeFeedCacheCodec {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun categoryKey(genre: HomeGenre): String = when (genre) {
        HomeGenre.FOR_YOU -> "for_you"
        HomeGenre.CONTEMPORARY -> "contemporary"
        HomeGenre.GOSPEL_CHOIR -> "tagalog_worship"
        HomeGenre.ANTHEMS -> "praise_worship"
        HomeGenre.HYMNS -> "hymns"
        HomeGenre.ACOUSTIC -> "acoustic"
        HomeGenre.SOAKING -> "soaking"
    }

    fun toEntity(genre: HomeGenre, feed: HomeFeedContent, updatedAtMs: Long = System.currentTimeMillis()): HomeFeedCacheEntity =
        HomeFeedCacheEntity(
            category = categoryKey(genre),
            spotlightJson = json.encodeToString(feed.spotlight?.toDto()),
            quickPicksJson = json.encodeToString(feed.quickPicks.map { it.toDto() }),
            trendingJson = json.encodeToString(feed.trending.map { it.toDto() }),
            devotionalJson = json.encodeToString(feed.devotionalHymns.map { it.toDto() }),
            shelvesJson = json.encodeToString(feed.extraShelves.map { it.toDto() }),
            updatedAtMs = updatedAtMs
        )

    fun fromEntity(entity: HomeFeedCacheEntity): HomeFeedContent? = runCatching {
        fun List<CachedTrackDto>.toAllowedTracks() = map { it.toDomain() }
            .filter { it.hasCoverPhoto && WorshipSearchFilter.isAllowedCachedTrack(it.title, it.artist, it.isLocal) }
        val spotlight = json.decodeFromString<CachedTrackDto?>(entity.spotlightJson)?.toDomain()
            ?.takeIf { it.hasCoverPhoto && WorshipSearchFilter.isAllowedCachedTrack(it.title, it.artist, it.isLocal) }
            ?: return@runCatching null
        val quickPicks = json.decodeFromString<List<CachedTrackDto>>(entity.quickPicksJson).toAllowedTracks()
        val trending = json.decodeFromString<List<CachedTrackDto>>(entity.trendingJson).toAllowedTracks()
        val devotional = json.decodeFromString<List<CachedTrackDto>>(entity.devotionalJson).toAllowedTracks()
        if (quickPicks.isEmpty() && trending.isEmpty()) return@runCatching null
        val shelves = json.decodeFromString<List<CachedShelfDto>>(entity.shelvesJson).mapNotNull { dto ->
            val tracks = dto.tracks.toAllowedTracks()
            if (tracks.size < 3) null else dto.toDomain().copy(tracks = tracks)
        }
        HomeFeedContent(spotlight, quickPicks, trending, devotional, shelves)
    }.getOrNull()

    private fun WorshipTrack.toDto() = CachedTrackDto(
        id = id, title = title, artist = artist, subtitle = subtitle,
        artworkUrl = artworkUrl, genre = genre.name, accentHue = accentHue,
        streamUrl = streamUrl, lowBitrateUrl = lowBitrateUrl, bitrateKbps = bitrateKbps,
        durationMs = durationMs, isLiveRadio = isLiveRadio, isLocal = isLocal,
        releaseYear = releaseYear, renditionTag = renditionTag
    )

    private fun CachedTrackDto.toDomain() = WorshipTrack(
        id = id, title = title, artist = artist, subtitle = subtitle,
        artworkUrl = artworkUrl,
        genre = runCatching { HomeGenre.valueOf(genre) }.getOrDefault(HomeGenre.FOR_YOU),
        accentHue = accentHue, streamUrl = streamUrl, lowBitrateUrl = lowBitrateUrl,
        bitrateKbps = bitrateKbps, durationMs = durationMs, isLiveRadio = isLiveRadio,
        isLocal = isLocal, releaseYear = releaseYear, renditionTag = renditionTag
    )

    private fun WorshipShelf.toDto() = CachedShelfDto(id, title, genre.name, tracks.map { it.toDto() })

    private fun CachedShelfDto.toDomain() = WorshipShelf(
        id = id, title = title,
        genre = runCatching { HomeGenre.valueOf(genre) }.getOrDefault(HomeGenre.FOR_YOU),
        tracks = tracks.map { it.toDomain() }
    )
}
