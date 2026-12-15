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

    suspend fun fetchLiveStations(
        tags: List<String> = listOf("christian", "gospel", "worship", "praise"),
        limitPerTag: Int = 25
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val collected = linkedMapOf<String, WorshipTrack>()
        for (tag in tags) {
            val stations = runCatching {
                client.get("https://de1.api.radio-browser.info/json/stations/bytag/$tag") {
                    parameter("limit", limitPerTag)
                    parameter("order", "clickcount")
                    parameter("reverse", "true")
                    parameter("hidebroken", "true")
                }.body<List<RadioBrowserStationDto>>()
            }.getOrDefault(emptyList())

            stations.asSequence()
                .filter { it.lastCheckOk == 1 }
                .mapNotNull { dto -> dto.toWorshipTrack(tag) }
                .forEach { track -> collected.putIfAbsent(track.id, track) }
        }
        collected.values.toList()
    }

    private fun RadioBrowserStationDto.toWorshipTrack(tag: String): WorshipTrack? {
        val stream = urlResolved.trim()
        if (!stream.startsWith("https://")) return null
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
        return WorshipTrack(
            id = "radio-${stationUuid.ifBlank { cleanName.hashCode().toString() }}",
            title = cleanName,
            artist = "24/7 Live Christian Radio",
            subtitle = "Live Radio • $kbps kbps",
            artworkUrl = favicon.takeIf { it.startsWith("https://") }.orEmpty(),
            genre = genre,
            accentHue = 0xFF7C5CFF,
            streamUrl = stream,
            lowBitrateUrl = stream,
            bitrateKbps = kbps,
            durationMs = 0L,
            isLiveRadio = true
        )
    }
}
