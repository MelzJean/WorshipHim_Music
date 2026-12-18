package com.casipong.worshiphim.music.core.network

import android.util.Log
import androidx.media3.common.MimeTypes
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.upgradeThumbnailUrl
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

private const val MIN_PREFERRED_BITRATE_KBPS = 128
private val YEAR_REGEX = Regex("""\b(199\d|20[0-2]\d)\b""")
private val TRAILING_TAG_REGEX = Regex(
    pattern = """(\s*[-|•]\s*|\s+)(official\s+(lyric|music|audio|live|worship)?\s*video|official\s+audio|lyric\s+video|music\s+video|lyrics?|live\s+performance|audio\s+only|hd|4k)$""",
    option = RegexOption.IGNORE_CASE
)
private val BRACKET_TAG_REGEX = Regex(
    pattern = """\s*[\(\[]\s*(official\s*(lyric|music|audio|live|worship)?\s*video|official\s+audio|lyric\s+video|music\s+video|lyrics?|live(\s+(at|in|version|session|recording)\s+[^\)\]]*|\s+(version|session|recording))?|acoustic(\s+version)?|studio(\s+version)?|instrumental|choir(\s+version)?|cover|male\s+key|female\s+key|hd|4k|audio)\s*[\)\]]\s*$""",
    option = RegexOption.IGNORE_CASE
)
private val TRAILING_RENDITION_REGEX = Regex(
    pattern = """(\s*[-|•]\s*)(live(\s+version)?|acoustic(\s+version)?|studio(\s+version)?|instrumental|choir(\s+version)?|cover|male\s+key|female\s+key)$""",
    option = RegexOption.IGNORE_CASE
)

internal fun StreamInfoItem.toWorshipTrack(
    defaultGenre: HomeGenre,
    queryContext: String,
    isUserSearch: Boolean = false,
    sourceBadge: String = "YouTube"
): WorshipTrack? {
    val pageUrl = url?.trim().orEmpty()
    val rawTitle = name?.trim().orEmpty()
    if (pageUrl.isBlank() || rawTitle.isBlank()) return null
    val artist = uploaderName?.trim().orEmpty().ifBlank { "Worship Artist" }
    val allowed = if (isUserSearch) {
        WorshipSearchFilter.isAllowedInUserSearch(rawTitle, artist, duration, queryContext)
    } else {
        WorshipSearchFilter.isAllowedInAutoDiscovery(rawTitle, artist, duration, queryContext)
    }
    if (!allowed) return null
    val renditionTag = WorshipCompilationSplitter.extractRenditionTag(rawTitle)
    val cleanTitle = cleanWorshipTitle(rawTitle)
    val rawThumb = thumbnails.maxByOrNull { it.width }?.url?.trim().orEmpty()
    val thumb = upgradeThumbnailUrl(rawThumb)
    val idPrefix = when (sourceBadge) {
        "SoundCloud" -> "sc"
        "Bandcamp" -> "bc"
        else -> "yt"
    }
    val idSuffix = if (idPrefix == "yt") {
        pageUrl.substringAfter("v=").substringBefore("&").ifBlank { pageUrl.hashCode().toString() }
    } else {
        pageUrl.hashCode().toUInt().toString(16)
    }
    val detectedGenre = if (defaultGenre == HomeGenre.FOR_YOU) inferGenre(cleanTitle) else defaultGenre
    return WorshipTrack(
        id = "$idPrefix-$idSuffix",
        title = cleanTitle,
        artist = artist,
        subtitle = "$artist • Worship",
        artworkUrl = thumb,
        genre = detectedGenre,
        accentHue = accentForGenre(detectedGenre),
        streamUrl = pageUrl,
        lowBitrateUrl = pageUrl,
        bitrateKbps = 192,
        durationMs = duration * 1_000L,
        isLiveRadio = false,
        isLocal = false,
        releaseYear = extractReleaseYear(this, rawTitle),
        renditionTag = renditionTag,
        sourceBadge = sourceBadge
    )
}

internal fun extractReleaseYear(item: StreamInfoItem, rawTitle: String): Int? {
    val fromUploadDate = runCatching { item.uploadDate?.offsetDateTime()?.year }
        .getOrNull()
        ?.takeIf { it in 1990..2026 }
    if (fromUploadDate != null) return fromUploadDate
    return parseYearFromText(item.textualUploadDate) ?: parseYearFromText(rawTitle)
}

internal fun parseYearFromText(text: String?): Int? {
    if (text.isNullOrBlank()) return null
    return YEAR_REGEX.findAll(text)
        .mapNotNull { it.value.toIntOrNull() }
        .filter { it in 1990..2026 }
        .maxOrNull()
}

internal fun StreamInfo.extractPlayableAudioUrls(): List<String> =
    extractPlayableAudioUrlsWithMime().first

internal fun StreamInfo.extractPlayableAudioUrlsWithMime(): Pair<List<String>, String> {
    val valid = audioStreams.filter(MultiSourceStreamExtractor::isProgressiveHttpStream)
    val opus = valid.filter { it.isOpus() }.sortedByBitrateDesc()
    val m4a = valid.filter { it.isM4a() && !it.isOpus() }.sortedByBitrateDesc()
    val others = valid.filter { !it.isM4a() && !it.isOpus() }.sortedByBitrateDesc()
    val ordered = opus + m4a + others
    ordered.forEach { stream ->
        Log.d("WorshipStream", "audioStream itag=${stream.itag} format=${stream.format?.name} url=${stream.content?.take(80)}")
    }
    val muxedFallback = MultiSourceStreamExtractor.extractMuxedMp4FallbackUrls(this)
    val urls = (ordered.map { it.content.trim() } + muxedFallback).distinct()
    val mimeType = if (ordered.isNotEmpty()) {
        MultiSourceStreamExtractor.resolveExoMimeType(ordered.firstOrNull())
    } else {
        MimeTypes.VIDEO_MP4
    }
    return urls to mimeType
}

internal fun StreamInfo.extractAudioMimeMap(): Map<String, String> {
    val map = LinkedHashMap<String, String>()
    audioStreams.filter(MultiSourceStreamExtractor::isProgressiveHttpStream).forEach { stream ->
        val url = stream.content?.trim().orEmpty()
        if (url.isNotBlank()) map[url] = MultiSourceStreamExtractor.resolveExoMimeType(stream)
    }
    MultiSourceStreamExtractor.extractMuxedMp4FallbackUrls(this).forEach { url ->
        map.putIfAbsent(url, MimeTypes.VIDEO_MP4)
    }
    return map
}

internal fun StreamInfo.extractRelatedWorshipTracks(defaultGenre: HomeGenre = HomeGenre.FOR_YOU): List<WorshipTrack> =
    relatedItems
        .filterIsInstance<StreamInfoItem>()
        .mapNotNull { it.toWorshipTrack(defaultGenre, "worship") }
        .distinctBy { it.id }

internal fun cleanWorshipTitle(raw: String): String {
    var cleaned = raw.trim()
    repeat(3) {
        val next = cleaned
            .replace(BRACKET_TAG_REGEX, "")
            .replace(TRAILING_TAG_REGEX, "")
            .replace(TRAILING_RENDITION_REGEX, "")
            .trim().trimEnd('-', '|', '•').trim()
        if (next == cleaned || next.isBlank()) return@repeat
        cleaned = next
    }
    return cleaned.ifBlank { raw.trim() }
}

private fun List<AudioStream>.sortedByBitrateDesc(): List<AudioStream> = sortedByDescending { it.effectiveBitrateKbps() }
private fun AudioStream.effectiveBitrateKbps(): Int {
    val raw = averageBitrate.takeIf { it > 0 } ?: bitrate
    return if (raw >= 1000) raw / 1000 else raw
}
private fun AudioStream.isM4a(): Boolean = format == MediaFormat.M4A || codec?.contains("mp4a", ignoreCase = true) == true
private fun AudioStream.isOpus(): Boolean = format == MediaFormat.WEBMA_OPUS || format == MediaFormat.WEBMA || codec?.contains("opus", ignoreCase = true) == true

internal fun normalizeDedupeKey(value: String): String =
    value.lowercase()
        .replace(" - topic", "")
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun inferGenre(title: String): HomeGenre {
    val lower = title.lowercase()
    return when {
        "hymn" in lower -> HomeGenre.HYMNS
        "acoustic" in lower -> HomeGenre.ACOUSTIC
        "soaking" in lower || "instrumental" in lower -> HomeGenre.SOAKING
        "gospel" in lower || "choir" in lower -> HomeGenre.GOSPEL_CHOIR
        "elevation" in lower -> HomeGenre.ANTHEMS
        else -> HomeGenre.CONTEMPORARY
    }
}

private fun accentForGenre(genre: HomeGenre): Long = when (genre) {
    HomeGenre.HYMNS -> 0xFFB45309
    HomeGenre.ACOUSTIC -> 0xFF7C3AED
    HomeGenre.GOSPEL_CHOIR -> 0xFFFABC45
    HomeGenre.SOAKING -> 0xFF4F46E5
    else -> 0xFF7C5CFF
}

internal fun deduplicateTracks(tracks: Iterable<WorshipTrack>): List<WorshipTrack> {
    val seenIds = mutableSetOf<String>()
    val seenKeys = mutableSetOf<String>()
    val result = mutableListOf<WorshipTrack>()
    for (track in tracks) {
        val baseTitle = normalizeDedupeKey(track.title)
        val normArtist = normalizeDedupeKey(track.artist)
        val normRendition = track.renditionTag?.lowercase()?.trim().orEmpty()
        val normKey = "$baseTitle|$normArtist|$normRendition"
        if (seenIds.add(track.id) && seenKeys.add(normKey)) {
            result += track
        }
    }
    return result
}

internal fun queriesForGenre(genre: HomeGenre): List<Pair<String, HomeGenre>> = when (genre) {
    HomeGenre.FOR_YOU -> WorshipPreferenceStore.TAGALOG_DEFAULT_QUERIES
    HomeGenre.CONTEMPORARY -> listOf("Victory Worship Tagalog official audio" to HomeGenre.CONTEMPORARY, "Tagalog Christian worship songs" to HomeGenre.CONTEMPORARY)
    HomeGenre.ANTHEMS -> listOf("OPM Christian praise and worship" to HomeGenre.ANTHEMS)
    HomeGenre.ACOUSTIC -> listOf("Tagalog hymns acoustic worship" to HomeGenre.ACOUSTIC)
    HomeGenre.HYMNS -> listOf("Tagalog hymns acoustic worship" to HomeGenre.HYMNS)
    HomeGenre.GOSPEL_CHOIR -> listOf("Tagalog Gospel songs papuri" to HomeGenre.GOSPEL_CHOIR)
    HomeGenre.SOAKING -> listOf("Soaking worship instrumental" to HomeGenre.SOAKING)
}
