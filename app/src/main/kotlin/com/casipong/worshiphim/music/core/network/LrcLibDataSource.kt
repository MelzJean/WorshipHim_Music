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
    val duration: Double? = null,
    val instrumental: Boolean? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
) {
    val hasLyrics: Boolean
        get() = instrumental != true && (!syncedLyrics.isNullOrBlank() || !plainLyrics.isNullOrBlank())
}

class LrcLibDataSource(private val httpClient: HttpClient) {

    suspend fun fetchExact(artist: String, title: String): LrcLibTrackDto? = runCatching {
        if (artist.isBlank() || title.isBlank()) return null
        httpClient.get("https://lrclib.net/api/get") {
            parameter("artist_name", artist)
            parameter("track_name", title)
            header(HttpHeaders.UserAgent, USER_AGENT)
        }.body<LrcLibTrackDto>().takeIf { it.hasLyrics }
    }.getOrNull()

    suspend fun searchByTrackAndArtist(title: String, artist: String): List<LrcLibTrackDto> = runCatching {
        if (title.isBlank() || artist.isBlank()) return emptyList()
        httpClient.get("https://lrclib.net/api/search") {
            parameter("track_name", title)
            parameter("artist_name", artist)
            header(HttpHeaders.UserAgent, USER_AGENT)
        }.body<List<LrcLibTrackDto>>().filter { it.hasLyrics }
    }.getOrDefault(emptyList())

    suspend fun searchCandidates(query: String): List<LrcLibTrackDto> = runCatching {
        if (query.isBlank()) return emptyList()
        httpClient.get("https://lrclib.net/api/search") {
            parameter("q", query)
            header(HttpHeaders.UserAgent, USER_AGENT)
        }.body<List<LrcLibTrackDto>>().filter { it.hasLyrics }
    }.getOrDefault(emptyList())

    private companion object {
        const val USER_AGENT = "WorshipHimMusic/1.0.0"
    }
}
