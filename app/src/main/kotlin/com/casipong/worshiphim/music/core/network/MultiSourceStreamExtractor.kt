package com.casipong.worshiphim.music.core.network

import android.util.Log
import androidx.media3.common.MimeTypes
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import okhttp3.Request
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream

object MultiSourceStreamExtractor {

    fun isSoundCloudUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return isHttpUrl(lower) && ("://soundcloud.com/" in lower || "://m.soundcloud.com/" in lower || "://on.soundcloud.com/" in lower)
    }

    fun isBandcampUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return isHttpUrl(lower) && (".bandcamp.com/" in lower || lower.endsWith(".bandcamp.com") || "://bandcamp.com/" in lower)
    }

    fun isYouTubeUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return isHttpUrl(lower) && ("youtube.com/watch" in lower || "youtu.be/" in lower || "youtube.com/shorts/" in lower || "youtube.com/live/" in lower || "youtube.com/embed/" in lower)
    }

    fun isSupportedStreamPageUrl(url: String): Boolean =
        isYouTubeUrl(url) || isSoundCloudUrl(url) || isBandcampUrl(url)

    fun detectSourceBadge(url: String): String = when {
        isSoundCloudUrl(url) -> "SoundCloud"
        isBandcampUrl(url) -> "Bandcamp"
        else -> "YouTube"
    }

    fun serviceForUrl(url: String): StreamingService = when {
        isSoundCloudUrl(url) -> ServiceList.SoundCloud
        isBandcampUrl(url) -> ServiceList.Bandcamp
        else -> ServiceList.YouTube
    }

    fun getStreamInfo(pageUrlOrId: String): StreamInfo {
        NewPipeDownloader.ensureInitialized()
        val targetUrl = StreamUrlCache.toYouTubeWatchUrl(pageUrlOrId)
        return StreamInfo.getInfo(serviceForUrl(targetUrl), targetUrl)
    }

    fun resolveAndCache(
        key: String,
        pageUrlOrId: String,
        cache: StreamUrlCache,
        onStreamInfo: (StreamInfo) -> Unit = {}
    ): CachedStreamEntry? = runCatching {
        val targetUrl = StreamUrlCache.toYouTubeWatchUrl(pageUrlOrId)
        val info = getStreamInfo(targetUrl)
        onStreamInfo(info)
        val (urls, mimeType) = extractBestAudioStreamsWithMime(info, targetUrl)
        val verifiedUrls = filterPlayableContainerUrls(urls)
        val muxedFallback = if (!isSoundCloudUrl(targetUrl) && !isBandcampUrl(targetUrl)) {
            extractMuxedMp4FallbackUrls(info).filter { it !in verifiedUrls }
        } else emptyList()
        val combinedUrls = (verifiedUrls + muxedFallback).ifEmpty { urls.take(2) }.distinct()
        val primary = combinedUrls.firstOrNull() ?: return@runCatching null
        val urlMimeTypes = info.extractAudioMimeMap()
        val primaryMime = urlMimeTypes[primary] ?: inferAudioMimeType(primary) ?: mimeType
        cache.put(key, primary, primaryMime, combinedUrls.drop(1), urlMimeTypes)
        cache.get(key)
    }.onFailure { err ->
        cache.evictIfForbidden(key, err)
    }.getOrNull()

    fun extractBestAudioStreamsWithMime(
        info: StreamInfo,
        sourceUrl: String
    ): Pair<List<String>, String> {
        if (!isSoundCloudUrl(sourceUrl) && !isBandcampUrl(sourceUrl)) {
            return info.extractPlayableAudioUrlsWithMime()
        }
        val valid = info.audioStreams.filter(::isProgressiveHttpStream)
        val opus = valid.filter { it.isWebmOpusFormat() }.sortedByDescending { it.averageBitrate }.thenSortFallback()
        val m4a = valid.filter { it.isM4aFormat() && !it.isWebmOpusFormat() }.sortedByDescending { it.averageBitrate }.thenSortFallback()
        val mp3 = valid.filter { it.isMp3Format() && !it.isWebmOpusFormat() && !it.isM4aFormat() }.sortedByDescending { it.averageBitrate }.thenSortFallback()
        val others = valid.filter { !it.isWebmOpusFormat() && !it.isM4aFormat() && !it.isMp3Format() }.sortedByDescending { it.averageBitrate }.thenSortFallback()
        val ordered = opus + m4a + mp3 + others
        val urls = ordered.map { it.content.trim() }.distinct()
        val mimeType = resolveExoMimeType(ordered.firstOrNull(), MimeTypes.AUDIO_MPEG)
        return urls to mimeType
    }

    @Suppress("DEPRECATION")
    fun extractMuxedMp4FallbackUrls(info: StreamInfo): List<String> = info.videoStreams
        .filter { s ->
            !s.isVideoOnly() && s.isUrl && s.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP &&
                !s.content.isNullOrBlank() && isHttpUrl(s.content.trim().lowercase()) &&
                (s.format == MediaFormat.MPEG_4 || s.format?.mimeType.orEmpty().contains("mp4", ignoreCase = true))
        }
        .sortedWith(compareBy<VideoStream> { when (it.getResolution().lowercase()) { "144p" -> 0; "240p" -> 1; "360p" -> 2; else -> 3 } }.thenBy { it.bitrate })
        .map { it.content.trim() }.distinct()

    fun isProgressiveHttpStream(stream: AudioStream): Boolean {
        if (!stream.isUrl) return false
        val url = stream.content.trim()
        if (url.isBlank()) return false
        val lower = url.lowercase()
        if (!isHttpUrl(lower) || isManifestUrl(lower)) return false
        return stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
    }

    private fun List<AudioStream>.thenSortFallback(): List<AudioStream> =
        sortedWith(compareByDescending<AudioStream> { it.averageBitrate }.thenByDescending { it.bitrate })

    private fun AudioStream.isWebmOpusFormat(): Boolean =
        format == MediaFormat.WEBMA_OPUS || format == MediaFormat.WEBMA ||
            format?.mimeType.orEmpty().contains("webm", ignoreCase = true) ||
            codec.orEmpty().contains("opus", ignoreCase = true)

    private fun AudioStream.isM4aFormat(): Boolean =
        format == MediaFormat.M4A || codec.orEmpty().contains("mp4a", ignoreCase = true)

    private fun AudioStream.isMp3Format(): Boolean =
        format == MediaFormat.MP3 || format?.mimeType.orEmpty().contains("mpeg", ignoreCase = true)

    fun resolveExoMimeType(stream: AudioStream?, fallback: String = MimeTypes.AUDIO_MP4): String {
        if (stream == null) return fallback
        val fmt = stream.format
        val mime = fmt?.mimeType.orEmpty().lowercase()
        val codecLower = stream.codec.orEmpty().lowercase()
        return when {
            fmt == MediaFormat.WEBMA_OPUS || fmt == MediaFormat.WEBMA || "webm" in mime || "opus" in codecLower ->
                MimeTypes.AUDIO_WEBM
            fmt == MediaFormat.M4A || "mp4" in mime || "aac" in mime || "mp4a" in codecLower ->
                MimeTypes.AUDIO_MP4
            fmt == MediaFormat.MP3 || "mpeg" in mime || "mp3" in mime || "mp3" in codecLower ->
                MimeTypes.AUDIO_MPEG
            else -> fmt?.mimeType?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    private fun isManifestUrl(lowerUrl: String): Boolean {
        val cleanPath = lowerUrl.substringBefore('?').substringBefore('#')
        return cleanPath.endsWith(".m3u8") ||
            cleanPath.endsWith(".mpd") ||
            "manifest.googlevideo.com" in lowerUrl ||
            "/api/manifest/" in lowerUrl
    }

    private val probeExecutor = Executors.newFixedThreadPool(4)

    private fun filterPlayableContainerUrls(urls: List<String>): List<String> {
        if (urls.isEmpty()) return urls
        val client = NewPipeDownloader.playbackOkHttpClient()
        val verified = mutableListOf<String>(); val uncertain = mutableListOf<String>(); val invalid = hashSetOf<String>()
        val candidates = urls.take(5)
        when (probeAudioContainer(client, candidates.first())) {
            ProbeResult.VALID -> verified += candidates.first()
            ProbeResult.UNCERTAIN -> uncertain += candidates.first()
            ProbeResult.INVALID -> invalid += candidates.first()
        }
        if (verified.isEmpty() && candidates.size > 1) {
            val restCandidates = candidates.drop(1)
            val futures = restCandidates.map { u -> CompletableFuture.supplyAsync({ u to probeAudioContainer(client, u) }, probeExecutor) }
            futures.forEach { f ->
                val (u, res) = f.join()
                when (res) { ProbeResult.VALID -> verified += u; ProbeResult.UNCERTAIN -> uncertain += u; ProbeResult.INVALID -> invalid += u }
            }
        }
        val rest = urls.filter { it !in verified && it !in uncertain && it !in invalid }
        return when {
            verified.isNotEmpty() -> verified + uncertain + rest
            uncertain.isNotEmpty() -> uncertain + rest
            else -> emptyList()
        }
    }

    private enum class ProbeResult { VALID, INVALID, UNCERTAIN }

    private fun probeAudioContainer(client: okhttp3.OkHttpClient, url: String): ProbeResult = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", NewPipeDownloader.userAgentForStreamUrl(url))
            .header("Range", "bytes=0-15")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 403 || response.code == 404 || response.code == 410) {
                Log.w("MultiSourceStream", "Rejected ${response.code} for ${request.url.host}")
                return@use ProbeResult.INVALID
            }
            if (!response.isSuccessful && response.code != 206) {
                Log.w("MultiSourceStream", "HTTP ${response.code} for ${request.url.host}")
                return@use ProbeResult.UNCERTAIN
            }
            val source = response.body?.source() ?: return@use ProbeResult.INVALID
            source.request(16L)
            val available = minOf(16L, source.buffer.size)
            if (available < 4L) {
                Log.w("MultiSourceStream", "Short container (${available}B) for ${request.url.host}")
                return@use ProbeResult.INVALID
            }
            val bytes = source.readByteArray(available)
            if (!isKnownAudioHeader(bytes)) {
                val preview = bytes.take(4).joinToString(" ") { "%02X".format(it) }
                Log.w("MultiSourceStream", "Invalid container (${bytes.size}B, [$preview]) for ${request.url.host}")
                return@use ProbeResult.INVALID
            }
            ProbeResult.VALID
        }
    }.getOrElse { err ->
        Log.w("MultiSourceStream", "Probe error: ${err.message}")
        ProbeResult.UNCERTAIN
    }

    private fun isKnownAudioHeader(b: ByteArray): Boolean {
        val isEbml = b[0] == 0x1A.toByte() && b[1] == 0x45.toByte() && b[2] == 0xDF.toByte() && b[3] == 0xA3.toByte()
        val isMp4 = b.size >= 8 && b[4] == 'f'.code.toByte() && b[5] == 't'.code.toByte() && b[6] == 'y'.code.toByte() && b[7] == 'p'.code.toByte()
        val isId3 = b[0] == 'I'.code.toByte() && b[1] == 'D'.code.toByte() && b[2] == '3'.code.toByte()
        val isOgg = b[0] == 'O'.code.toByte() && b[1] == 'g'.code.toByte() && b[2] == 'g'.code.toByte() && b[3] == 'S'.code.toByte()
        val isFlac = b[0] == 'f'.code.toByte() && b[1] == 'L'.code.toByte() && b[2] == 'a'.code.toByte() && b[3] == 'C'.code.toByte()
        val isMpegSync = b[0] == 0xFF.toByte() && (b[1].toInt() and 0xE0) == 0xE0
        return isEbml || isMp4 || isId3 || isOgg || isFlac || isMpegSync
    }

    fun inferAudioMimeType(uriString: String): String? {
        val lower = uriString.lowercase()
        val cleanPath = lower.substringBefore('?').substringBefore('#')
        return when {
            cleanPath.endsWith(".webm") || "mime=audio%2fwebm" in lower || "mime=audio/webm" in lower || "itag=251" in lower || "itag=250" in lower || "itag=249" in lower || "itag=171" in lower -> MimeTypes.AUDIO_WEBM
            "mime=video%2fmp4" in lower || "mime=video/mp4" in lower || "itag=18" in lower || "itag=22" in lower -> MimeTypes.VIDEO_MP4
            cleanPath.endsWith(".m4a") || cleanPath.endsWith(".mp4") || "mime=audio%2fmp4" in lower || "mime=audio/mp4" in lower || "itag=140" in lower || "itag=139" in lower || "itag=141" in lower -> MimeTypes.AUDIO_MP4
            cleanPath.endsWith(".mp3") || "mime=audio%2fmpeg" in lower || "mime=audio/mpeg" in lower -> MimeTypes.AUDIO_MPEG
            cleanPath.endsWith(".aac") -> MimeTypes.AUDIO_AAC
            cleanPath.endsWith(".ogg") || cleanPath.endsWith(".oga") -> MimeTypes.AUDIO_OGG
            cleanPath.endsWith(".opus") -> MimeTypes.AUDIO_OPUS
            cleanPath.endsWith(".flac") -> MimeTypes.AUDIO_FLAC
            cleanPath.endsWith(".wav") -> MimeTypes.AUDIO_WAV
            else -> null
        }
    }

    private fun isHttpUrl(lowerUrl: String): Boolean =
        lowerUrl.startsWith("https://") || lowerUrl.startsWith("http://")
}
