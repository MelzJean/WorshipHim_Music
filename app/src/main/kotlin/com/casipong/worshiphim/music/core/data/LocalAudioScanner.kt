package com.casipong.worshiphim.music.core.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAudioScanner(private val context: Context) {

    suspend fun scanDeviceAudio(
        folderPath: String = DEFAULT_FOLDER_PATH,
        hideShortUnder60s: Boolean = true
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val results = mutableListOf<WorshipTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        val cleanFolder = folderPath.trim().trimEnd('/')
        val minDurationMs = if (hideShortUnder60s) MIN_LONG_AUDIO_MS else MIN_ANY_AUDIO_MS
        val selection = if (cleanFolder.isNotBlank()) {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ? AND ${MediaStore.Audio.Media.DATA} LIKE ?"
        } else {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        }
        val selectionArgs = if (cleanFolder.isNotBlank()) {
            arrayOf(minDurationMs.toString(), "$cleanFolder/%")
        } else {
            arrayOf(minDurationMs.toString())
        }
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val albumNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: continue
                    val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Local Worship"
                    val albumName = cursor.getString(albumNameCol)?.takeIf { it != "<unknown>" && it.isNotBlank() } ?: "Local Device"
                    val albumId = cursor.getLong(albumCol)
                    val durationMs = cursor.getLong(durCol)
                    if (hideShortUnder60s && durationMs < MIN_LONG_AUDIO_MS) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
                    } else null
                    val resolvedArtwork = albumArtUri?.takeIf { uri ->
                        runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false }
                            .getOrDefault(false)
                    }?.toString().orEmpty()

                    results += WorshipTrack(
                        id = "local-$id",
                        title = title,
                        artist = artist,
                        subtitle = "$artist • $albumName",
                        artworkUrl = resolvedArtwork,
                        genre = HomeGenre.FOR_YOU,
                        accentHue = 0xFF4F46E5,
                        streamUrl = contentUri.toString(),
                        lowBitrateUrl = contentUri.toString(),
                        bitrateKbps = 320,
                        durationMs = durationMs,
                        isLiveRadio = false,
                        isLocal = true,
                        sourceBadge = "Local"
                    )
                }
            }
        }
        results
    }

    companion object {
        const val DEFAULT_FOLDER_PATH = "/storage/emulated/0/Music"
        const val MIN_LONG_AUDIO_MS = 60_000L
        private const val MIN_ANY_AUDIO_MS = 1_000L

        fun resolveTreeDisplayPath(uri: Uri): String {
            val segment = uri.lastPathSegment.orEmpty()
            return when {
                segment.startsWith("primary:") -> {
                    val rel = segment.removePrefix("primary:").trimStart('/')
                    if (rel.isBlank()) "/storage/emulated/0" else "/storage/emulated/0/$rel"
                }
                segment.contains(":") -> {
                    val volume = segment.substringBefore(":")
                    val rel = segment.substringAfter(":").trimStart('/')
                    if (rel.isBlank()) "/storage/$volume" else "/storage/$volume/$rel"
                }
                segment.isNotBlank() -> segment
                else -> uri.toString()
            }
        }
    }
}
