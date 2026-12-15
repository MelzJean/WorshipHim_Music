package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.audio.ActiveNetworkType
import com.casipong.worshiphim.music.core.audio.NetworkQualityResolver
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class JamendoResponseDto(val results: List<JamendoTrackDto> = emptyList())

@Serializable
private data class JamendoTrackDto(
    val id: String = "",
    val name: String = "",
    @SerialName("artist_name") val artistName: String = "",
    @SerialName("album_name") val albumName: String = "",
    @SerialName("album_image") val albumImage: String = "",
    val image: String = "",
    val audio: String = "",
    @SerialName("audiodownload") val audioDownload: String = "",
    val duration: Int = 0
)

class JamendoDataSource(
    private val client: HttpClient,
    private val qualityResolver: NetworkQualityResolver,
    private val clientId: String = BuildConfig.JAMENDO_CLIENT_ID
) {
    suspend fun fetchChristianTracks(tags: String = "christian+gospel", limit: Int = 30): List<WorshipTrack> =
        withContext(Dispatchers.IO) {
            if (clientId.isBlank()) return@withContext emptyList()
            queryJamendo(tags, limit)
        }

    private suspend fun queryJamendo(tags: String, limit: Int): List<WorshipTrack> {
        val audioFormat = if (qualityResolver.networkType.value == ActiveNetworkType.WIFI) "flac" else "mp32"
        val response = runCatching {
            client.get("https://api.jamendo.com/v3.0/tracks/") {
                parameter("client_id", clientId)
                parameter("format", "json")
                parameter("limit", limit)
                parameter("tags", tags)
                parameter("fuzzytags", "worship+hymn+christian")
                parameter("audioformat", audioFormat)
                parameter("include", "musicinfo")
            }.body<JamendoResponseDto>()
        }.getOrNull() ?: return emptyList()

        return response.results.mapNotNull { dto ->
            val stream = dto.audio.ifBlank { dto.audioDownload }.trim()
            val title = HtmlEntityDecoder.decode(dto.name)
            val artist = HtmlEntityDecoder.decode(dto.artistName).ifBlank { "Christian Artist" }
            val album = HtmlEntityDecoder.decode(dto.albumName)
            if (stream.isBlank() || title.isBlank()) return@mapNotNull null
            WorshipTrack(
                id = "jamendo-${dto.id}",
                title = title,
                artist = artist,
                subtitle = if (album.isNotBlank()) "$artist • $album" else "$artist • Full Track",
                artworkUrl = dto.albumImage.ifBlank { dto.image },
                genre = if ("gospel" in tags.lowercase()) HomeGenre.GOSPEL_CHOIR else HomeGenre.CONTEMPORARY,
                accentHue = 0xFFFABC45,
                streamUrl = stream,
                lowBitrateUrl = stream,
                bitrateKbps = if (audioFormat == "flac") 960 else 192,
                durationMs = dto.duration * 1_000L,
                isLiveRadio = false
            )
        }
    }
}
