package com.casipong.worshiphim.music.core.network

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
private data class RadioBrowserStationDto(
    @SerialName("stationuuid") val stationUuid: String = "",
    val name: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val url: String = "",
    val favicon: String = "",
    val tags: String = "",
    val bitrate: Int = 128,
    @SerialName("lastcheckok") val lastCheckOk: Int = 1
)

class RadioBrowserDataSource(private val client: HttpClient) {

    private val apiHosts = listOf(
        "https://all.api.radio-browser.info",
        "https://de1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info"
    )

    private val curatedQueries = listOf(
        "K-LOVE",
        "Air1",
        "Worship 24/7",
        "Moody Radio Praise",
        "DZAS"
    )

    private val priorityKeywords = listOf(
        "k-love", "klove", "air1", "air 1", "worship 24/7",
        "moody radio", "dzas", "praise & worship", "702 dzas"
    )

    suspend fun fetchLiveStations(
        tags: List<String> = listOf("tagalog christian", "opm christian", "christian", "gospel", "worship"),
        limitPerTag: Int = 25
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val collected = linkedMapOf<String, WorshipTrack>()
        for (query in curatedQueries) {
            fetchByNameFromAnyHost(query, 6).asSequence()
                .filter { it.lastCheckOk == 1 && it.bitrate >= MIN_BITRATE_KBPS }
                .mapNotNull { dto -> dto.toWorshipTrack(query) }
                .forEach { track -> collected.putIfAbsent(track.id, track) }
        }
        for (tag in tags) {
            val stations = fetchTagFromAnyHost(tag, limitPerTag)
            stations.asSequence()
                .filter { it.lastCheckOk == 1 && it.bitrate >= MIN_BITRATE_KBPS }
                .mapNotNull { dto -> dto.toWorshipTrack(tag) }
                .forEach { track -> collected.putIfAbsent(track.id, track) }
        }
        collected.values.sortedWith(
            compareByDescending<WorshipTrack> { isPriorityStation(it.title) }
                .thenByDescending { it.bitrateKbps }
        )
    }

    private suspend fun fetchByNameFromAnyHost(name: String, limit: Int): List<RadioBrowserStationDto> {
        for (host in apiHosts) {
            val stations = runCatching {
                client.get("$host/json/stations/byname/$name") {
                    parameter("limit", limit)
                    parameter("order", "clickcount")
                    parameter("reverse", "true")
                    parameter("hidebroken", "true")
                }.body<List<RadioBrowserStationDto>>()
            }.getOrNull()
            if (!stations.isNullOrEmpty()) return stations
        }
        return emptyList()
    }

    private fun isPriorityStation(title: String): Boolean {
        val lower = title.lowercase()
        return priorityKeywords.any { it in lower }
    }

    private suspend fun fetchTagFromAnyHost(tag: String, limit: Int): List<RadioBrowserStationDto> {
        for (host in apiHosts) {
            val stations = runCatching {
                client.get("$host/json/stations/bytag/$tag") {
                    parameter("limit", limit)
                    parameter("order", "clickcount")
                    parameter("reverse", "true")
                    parameter("hidebroken", "true")
                }.body<List<RadioBrowserStationDto>>()
            }.getOrNull()
            if (!stations.isNullOrEmpty()) return stations
        }
        return emptyList()
    }

    private fun RadioBrowserStationDto.toWorshipTrack(tag: String): WorshipTrack? {
        val stream = urlResolved.trim().ifBlank { url.trim() }
        if (!stream.startsWith("https://") && !stream.startsWith("http://")) return null
        val cleanName = HtmlEntityDecoder.decode(name).trim().ifBlank { return null }
        val combinedTags = "$tag $tags".lowercase()
        val genre = when {
            "hymn" in combinedTags -> HomeGenre.HYMNS
            "acoustic" in combinedTags -> HomeGenre.ACOUSTIC
            "soaking" in combinedTags || "ambient" in combinedTags -> HomeGenre.SOAKING
            "gospel" in combinedTags || "choir" in combinedTags -> HomeGenre.GOSPEL_CHOIR
            "praise" in combinedTags -> HomeGenre.ANTHEMS
            else -> HomeGenre.CONTEMPORARY
        }
        val kbps = bitrate.takeIf { it > 0 } ?: 128
        val cleanArtwork = favicon.trim().takeIf {
            it.startsWith("https://") || it.startsWith("http://")
        }.orEmpty()
        return WorshipTrack(
            id = "radio-${stationUuid.ifBlank { cleanName.hashCode().toString() }}",
            title = cleanName,
            artist = "24/7 Live Christian Radio",
            subtitle = "Live Radio • $kbps kbps",
            artworkUrl = cleanArtwork,
            genre = genre,
            accentHue = 0xFF7C5CFF,
            streamUrl = stream,
            lowBitrateUrl = stream,
            bitrateKbps = kbps,
            durationMs = 0L,
            isLiveRadio = true
        )
    }

    companion object {
        private const val MIN_BITRATE_KBPS = 128
    }
}
