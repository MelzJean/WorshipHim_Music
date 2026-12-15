package com.casipong.worshiphim.music.core.network

import android.net.Uri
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
@Serializable
private data class ArchiveSearchDto(val response: ArchiveResponseBodyDto = ArchiveResponseBodyDto())
@Serializable
private data class ArchiveResponseBodyDto(val docs: List<ArchiveDocDto> = emptyList())
@Serializable
private data class ArchiveDocDto(val identifier: String = "", val title: String = "", val creator: String = "")
@Serializable
private data class ArchiveMetadataDto(val files: List<ArchiveFileDto> = emptyList())
@Serializable
private data class ArchiveFileDto(val name: String = "", val format: String = "")

class JamendoDataSource(
    private val client: HttpClient,
    private val qualityResolver: NetworkQualityResolver,
    private val clientId: String = BuildConfig.JAMENDO_CLIENT_ID
) {
    suspend fun fetchChristianTracks(tags: String = "christian+gospel", limit: Int = 30): List<WorshipTrack> =
        withContext(Dispatchers.IO) {
            if (clientId.isNotBlank()) {
                val jamendo = queryJamendo(tags, limit)
                if (jamendo.isNotEmpty()) return@withContext jamendo
            }
            queryInternetArchiveFallback(limit)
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

    private suspend fun queryInternetArchiveFallback(limit: Int): List<WorshipTrack> {
        val response = runCatching {
            client.get("https://archive.org/advancedsearch.php") {
                parameter(
                    "q",
                    "(subject:(worship OR \"contemporary christian\" OR hymns OR \"gospel music\") AND mediatype:(audio) AND format:(MP3 OR VBR+MP3) AND -subject:(sermon OR podcast OR biblecast))"
                )
                parameter("output", "json")
                parameter("rows", limit)
                parameter("fl[]", "identifier")
                parameter("fl[]", "title")
                parameter("fl[]", "creator")
            }.body<ArchiveSearchDto>()
        }.getOrNull() ?: return emptyList()

        return response.response.docs.mapNotNull { doc ->
            val id = doc.identifier.trim().ifBlank { return@mapNotNull null }
            val title = HtmlEntityDecoder.decode(doc.title).trim().ifBlank { return@mapNotNull null }
            val artist = HtmlEntityDecoder.decode(doc.creator).trim().ifBlank { "Public Domain Hymn" }
            val stream = resolveArchiveMp3Url(id) ?: return@mapNotNull null
            WorshipTrack(
                id = "archive-$id",
                title = title,
                artist = artist,
                subtitle = "$artist • Hymns & Gospel",
                artworkUrl = "https://archive.org/services/img/$id",
                genre = if ("hymn" in title.lowercase()) HomeGenre.HYMNS else HomeGenre.GOSPEL_CHOIR,
                accentHue = 0xFFB45309,
                streamUrl = stream,
                lowBitrateUrl = stream,
                bitrateKbps = 192,
                durationMs = 0L,
                isLiveRadio = false
            )
        }
    }

    private suspend fun resolveArchiveMp3Url(identifier: String): String? {
        val meta = runCatching {
            client.get("https://archive.org/metadata/$identifier").body<ArchiveMetadataDto>()
        }.getOrNull() ?: return null
        val mp3 = meta.files.firstOrNull { it.format.equals("VBR MP3", true) && it.name.endsWith(".mp3", true) }
            ?: meta.files.firstOrNull { it.format.equals("MP3", true) && it.name.endsWith(".mp3", true) }
            ?: return null
        val encoded = Uri.encode(mp3.name, "/")
        return "https://archive.org/download/$identifier/$encoded"
    }
}
