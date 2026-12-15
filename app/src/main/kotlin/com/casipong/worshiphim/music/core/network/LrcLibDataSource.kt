package com.casipong.worshiphim.music.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable

@Serializable
data class LrcLibTrackDto(
    val id: Int? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)

data class LyricsResult(
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
) {
    val hasContent: Boolean get() = !syncedLyrics.isNullOrBlank() || !plainLyrics.isNullOrBlank()
}

class LrcLibDataSource(private val httpClient: HttpClient) {

    suspend fun fetchLyrics(artist: String, title: String): LyricsResult? {
        val cleanArtist = artist.trim()
        val cleanTitle = title.trim()
        if (cleanArtist.isBlank() || cleanTitle.isBlank()) return null
        return runCatching { fetchByGet(cleanArtist, cleanTitle) }.getOrNull()
            ?: runCatching { fetchBySearch(cleanArtist, cleanTitle) }.getOrNull()
    }

    private suspend fun fetchByGet(artist: String, title: String): LyricsResult? {
        val dto: LrcLibTrackDto = httpClient.get("https://lrclib.net/api/get") {
            parameter("artist_name", artist)
            parameter("track_name", title)
            header(HttpHeaders.UserAgent, "WorshipHimMusic/1.0.0")
        }.body()
        return dto.toResult().takeIf { it.hasContent }
    }

    private suspend fun fetchBySearch(artist: String, title: String): LyricsResult? {
        val results: List<LrcLibTrackDto> = httpClient.get("https://lrclib.net/api/search") {
            parameter("q", "$artist $title")
            header(HttpHeaders.UserAgent, "WorshipHimMusic/1.0.0")
        }.body()
        val match = results.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
            ?: results.firstOrNull { !it.plainLyrics.isNullOrBlank() }
        return match?.toResult()?.takeIf { it.hasContent }
    }

    private fun LrcLibTrackDto.toResult() = LyricsResult(
        syncedLyrics = syncedLyrics?.takeIf { it.isNotBlank() },
        plainLyrics = plainLyrics?.takeIf { it.isNotBlank() }
    )
}
