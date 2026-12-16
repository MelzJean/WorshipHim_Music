package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.Uri
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import java.io.File

data class PlaybackUiState(
    val currentTrack: WorshipTrack? = null,
    val queue: List<WorshipTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val qualityLabel: String = "Wi-Fi • Hi-Res"
)

fun isLocalPlayableUri(rawUri: String): Boolean {
    val trimmed = rawUri.trim()
    return trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("/")
}

fun normalizePlayableUri(rawUri: String): Uri {
    val trimmed = rawUri.trim()
    return if (trimmed.startsWith("/")) {
        Uri.fromFile(File(trimmed))
    } else {
        Uri.parse(trimmed)
    }
}

internal fun isLocalUriReadable(context: Context, uri: Uri): Boolean = when (uri.scheme) {
    "file" -> {
        val path = uri.path ?: ""
        path.isNotBlank() && File(path).let { it.exists() && it.canRead() }
    }
    "content" -> runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
    }.getOrDefault(false)
    else -> false
}
