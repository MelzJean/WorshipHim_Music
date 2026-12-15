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

    suspend fun scanDeviceAudio(): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val results = mutableListOf<WorshipTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 10000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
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

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    )

                    results += WorshipTrack(
                        id = "local-$id",
                        title = title,
                        artist = artist,
                        subtitle = "$artist • $albumName",
                        artworkUrl = albumArtUri.toString(),
                        genre = HomeGenre.FOR_YOU,
                        accentHue = 0xFF4F46E5,
                        streamUrl = contentUri.toString(),
                        lowBitrateUrl = contentUri.toString(),
                        bitrateKbps = 320,
                        durationMs = durationMs,
                        isLiveRadio = false,
                        isLocal = true
                    )
                }
            }
        }
        results
    }
}
