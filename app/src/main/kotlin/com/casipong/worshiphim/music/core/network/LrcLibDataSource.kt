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
) {
    val hasLyrics: Boolean get() = !syncedLyrics.isNullOrBlank() || !plainLyrics.isNullOrBlank()
}

data class LyricsResult(
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
) {
    val hasContent: Boolean get() = !syncedLyrics.isNullOrBlank() || !plainLyrics.isNullOrBlank()
}

class LrcLibDataSource(private val httpClient: HttpClient) {

    suspend fun fetchLyrics(artist: String, title: String): LyricsResult? {
        val cleanArtist = artist.trim()
        val cleanTitle = cleanWorshipTitle(title).substringBefore("|").trim().ifBlank { title.trim() }
        if (cleanTitle.isBlank()) return null
        val dto = fetchExact(cleanArtist, cleanTitle)
            ?: searchCandidates(listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" "))
                .let { list -> list.firstOrNull { !it.syncedLyrics.isNullOrBlank() } ?: list.firstOrNull() }
            ?: return null
        return LyricsResult(
            syncedLyrics = dto.syncedLyrics?.takeIf { it.isNotBlank() },
            plainLyrics = dto.plainLyrics?.takeIf { it.isNotBlank() }
        ).takeIf { it.hasContent }
    }

    suspend fun fetchExact(artist: String, title: String): LrcLibTrackDto? = runCatching {
        if (artist.isBlank() || title.isBlank()) return null
        httpClient.get("https://lrclib.net/api/get") {
            parameter("artist_name", artist)
            parameter("track_name", title)
            header(HttpHeaders.UserAgent, USER_AGENT)
        }.body<LrcLibTrackDto>().takeIf { it.hasLyrics }
    }.getOrNull()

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
