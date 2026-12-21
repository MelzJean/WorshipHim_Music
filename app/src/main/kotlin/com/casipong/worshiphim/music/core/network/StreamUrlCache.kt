package com.casipong.worshiphim.music.core.network

import java.util.concurrent.ConcurrentHashMap

data class CachedStreamEntry(
    val streamUrl: String,
    val mimeType: String,
    val expiresAtMs: Long,
    val fallbackUrls: List<String> = emptyList(),
    val urlMimeTypes: Map<String, String> = emptyMap()
)

class StreamUrlCache(
    private val ttlMs: Long = DEFAULT_TTL_MS
) {
    private val entries = ConcurrentHashMap<String, CachedStreamEntry>()

    fun get(videoIdOrUrl: String): CachedStreamEntry? {
        val key = normalizeKey(videoIdOrUrl) ?: return null
        val entry = entries[key] ?: return null
        return if (System.currentTimeMillis() < entry.expiresAtMs) {
            entry
        } else {
            entries.remove(key, entry)
            null
        }
    }

    fun put(
        videoIdOrUrl: String,
        streamUrl: String,
        mimeType: String,
        fallbackUrls: List<String> = emptyList(),
        urlMimeTypes: Map<String, String> = emptyMap()
    ) {
        val key = normalizeKey(videoIdOrUrl) ?: return
        val cleanUrl = streamUrl.trim()
        if (cleanUrl.isBlank()) return
        entries[key] = CachedStreamEntry(
            streamUrl = cleanUrl,
            mimeType = mimeType.ifBlank { "audio/mp4" },
            expiresAtMs = System.currentTimeMillis() + ttlMs,
            fallbackUrls = fallbackUrls.filter { it.isNotBlank() && it != cleanUrl },
            urlMimeTypes = urlMimeTypes
        )
    }

    fun evict(videoIdOrUrl: String) {
        val key = normalizeKey(videoIdOrUrl) ?: return
        entries.remove(key)
    }

    fun evictOnHttp403(videoIdOrUrl: String, statusCode: Int) {
        if (statusCode == HTTP_FORBIDDEN) evict(videoIdOrUrl)
    }

    fun evictIfForbidden(videoIdOrUrl: String, error: Throwable?) {
        var cursor: Throwable? = error
        while (cursor != null) {
            val msg = cursor.message.orEmpty()
            if (msg.contains("403") || msg.contains("forbidden", ignoreCase = true)) {
                evict(videoIdOrUrl)
                return
            }
            cursor = cursor.cause
        }
    }

    fun clearExpired() {
        val now = System.currentTimeMillis()
        entries.entries.removeIf { (_, value) -> now >= value.expiresAtMs }
    }

    companion object {
        const val DEFAULT_TTL_MS = 4L * 60L * 60L * 1000L
        private const val HTTP_FORBIDDEN = 403

        fun normalizeKey(videoIdOrUrl: String): String? {
            val trimmed = videoIdOrUrl.trim()
            if (trimmed.isBlank()) return null
            return extractVideoId(trimmed) ?: trimmed
        }

        private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

        fun extractVideoId(value: String): String? {
            val trimmed = value.trim()
            if (trimmed.isBlank()) return null
            if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                if (VIDEO_ID_REGEX.matches(trimmed)) return trimmed
                if (trimmed.startsWith("yt-")) {
                    val stripped = trimmed.removePrefix("yt-")
                    if (VIDEO_ID_REGEX.matches(stripped)) return stripped
                }
                return null
            }
            val candidate = when {
                trimmed.contains("v=") -> trimmed.substringAfter("v=").substringBefore("&").substringBefore("#")
                trimmed.contains("youtu.be/") -> trimmed.substringAfter("youtu.be/").substringBefore("?").substringBefore("#").substringBefore("/")
                trimmed.contains("/shorts/") -> trimmed.substringAfter("/shorts/").substringBefore("?").substringBefore("#").substringBefore("/")
                trimmed.contains("/live/") -> trimmed.substringAfter("/live/").substringBefore("?").substringBefore("#").substringBefore("/")
                trimmed.contains("/embed/") -> trimmed.substringAfter("/embed/").substringBefore("?").substringBefore("#").substringBefore("/")
                else -> null
            }?.trim()
            return candidate?.takeIf { VIDEO_ID_REGEX.matches(it) }
        }

        fun toYouTubeWatchUrl(videoIdOrUrl: String): String {
            val trimmed = videoIdOrUrl.trim()
            if (MultiSourceStreamExtractor.isSoundCloudUrl(trimmed) ||
                MultiSourceStreamExtractor.isBandcampUrl(trimmed)
            ) {
                return trimmed
            }
            val videoId = extractVideoId(trimmed)
            return if (videoId != null) {
                "https://www.youtube.com/watch?v=$videoId"
            } else {
                trimmed
            }
        }

        fun watchUrlFromTrackId(trackId: String): String =
            extractVideoId(trackId)?.let { "https://www.youtube.com/watch?v=$it" }.orEmpty()
    }
}
