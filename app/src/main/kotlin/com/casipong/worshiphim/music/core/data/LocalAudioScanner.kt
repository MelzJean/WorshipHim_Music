package com.casipong.worshiphim.music.core.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalAudioScanner(private val context: Context) {

    suspend fun scanDeviceAudio(
        folderPath: String = DEFAULT_FOLDER_PATH,
        hideShortUnder60s: Boolean = true,
        folderUri: String? = null
    ): List<WorshipTrack> = withContext(Dispatchers.IO) {
        val byUriOrPath = LinkedHashMap<String, WorshipTrack>()
        val seenFileNames = HashSet<String>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATA
        )
        val cleanFolder = folderPath.trim().trimEnd('/')
        val minDurationMs = if (hideShortUnder60s) MIN_LONG_AUDIO_MS else MIN_ANY_AUDIO_MS
        val selection = if (cleanFolder.isNotBlank()) {
            "${MediaStore.Audio.Media.DURATION} >= ? AND ${MediaStore.Audio.Media.DATA} LIKE ?"
        } else {
            "${MediaStore.Audio.Media.DURATION} >= ?"
        }
        val selectionArgs = if (cleanFolder.isNotBlank()) {
            arrayOf(minDurationMs.toString(), "$cleanFolder/%")
        } else {
            arrayOf(minDurationMs.toString())
        }

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val albumNameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                    val rawTitle = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: displayName.substringBeforeLast('.').takeIf { it.isNotBlank() }
                        ?: continue
                    val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" && it.isNotBlank() } ?: "Local Worship"
                    val albumName = cursor.getString(albumNameCol)?.takeIf { it != "<unknown>" && it.isNotBlank() } ?: "Local Device"
                    val albumId = cursor.getLong(albumCol)
                    val durationMs = cursor.getLong(durCol)
                    if (hideShortUnder60s && durationMs < MIN_LONG_AUDIO_MS) continue

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val resolvedArtwork = if (albumId > 0L) {
                        val artUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
                        artUri.takeIf { u ->
                            runCatching { context.contentResolver.openAssetFileDescriptor(u, "r")?.use { true } ?: false }.getOrDefault(false)
                        }?.toString().orEmpty()
                    } else ""
                    val lossless = isLosslessFormat(mime, displayName.ifBlank { rawPath })
                    if (displayName.isNotBlank()) seenFileNames += displayName.lowercase()
                    if (rawPath.isNotBlank()) seenFileNames += File(rawPath).name.lowercase()

                    val track = WorshipTrack(
                        id = "local-$id",
                        title = rawTitle,
                        artist = artist,
                        subtitle = "$artist • $albumName",
                        artworkUrl = resolvedArtwork,
                        genre = HomeGenre.FOR_YOU,
                        accentHue = 0xFF4F46E5,
                        streamUrl = contentUri.toString(),
                        lowBitrateUrl = contentUri.toString(),
                        bitrateKbps = if (lossless) 960 else 320,
                        durationMs = durationMs,
                        isLiveRadio = false,
                        isLocal = true,
                        sourceBadge = "Local"
                    )
                    byUriOrPath[track.id] = track
                }
            }
        }

        scanDirectFolderFallback(cleanFolder, folderUri, minDurationMs, seenFileNames, byUriOrPath)
        byUriOrPath.values.sortedBy { it.title.lowercase() }
    }

    private fun scanDirectFolderFallback(
        cleanFolder: String,
        folderUri: String?,
        minDurationMs: Long,
        seenFileNames: MutableSet<String>,
        out: MutableMap<String, WorshipTrack>
    ) {
        if (!folderUri.isNullOrBlank()) {
            runCatching {
                val tree = DocumentFile.fromTreeUri(context, Uri.parse(folderUri))
                tree?.listFiles()?.forEach { doc ->
                    val name = doc.name?.takeIf { isSupportedAudioFileName(it) } ?: return@forEach
                    if (!doc.isFile || name.lowercase() in seenFileNames) return@forEach
                    buildDirectTrack(doc.uri, name, doc.type.orEmpty(), minDurationMs)?.let { t ->
                        seenFileNames += name.lowercase()
                        out.putIfAbsent(t.id, t)
                    }
                }
            }
        }
        if (cleanFolder.isNotBlank()) {
            runCatching {
                val dir = File(cleanFolder)
                if (!dir.isDirectory || !dir.canRead()) return@runCatching
                dir.walkTopDown().maxDepth(3).forEach { file ->
                    if (!file.isFile || !isSupportedAudioFileName(file.name) || file.name.lowercase() in seenFileNames) return@forEach
                    buildDirectTrack(Uri.fromFile(file), file.name, "", minDurationMs)?.let { t ->
                        seenFileNames += file.name.lowercase()
                        out.putIfAbsent(t.id, t)
                    }
                }
            }
        }
    }

    private fun buildDirectTrack(uri: Uri, fileName: String, mime: String, minDurationMs: Long): WorshipTrack? {
        var title = fileName.substringBeforeLast('.').replace('_', ' ').trim()
        var artist = "Local Worship"
        var durationMs = 0L
        val retriever = MediaMetadataRetriever()
        try {
            runCatching {
                if (uri.scheme == "file") retriever.setDataSource(uri.path) else retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() && it != "<unknown>" }?.let { artist = it.trim() }
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            }
        } finally {
            runCatching { retriever.release() }
        }
        if (durationMs in 1 until minDurationMs) return null
        if (title.isBlank()) return null
        val lossless = isLosslessFormat(mime, fileName)
        val stableHash = uri.toString().hashCode().toUInt().toString(16)
        return WorshipTrack(
            id = "local-f-$stableHash",
            title = title,
            artist = artist,
            subtitle = "$artist • Local Device",
            artworkUrl = "",
            genre = HomeGenre.FOR_YOU,
            accentHue = 0xFF4F46E5,
            streamUrl = uri.toString(),
            lowBitrateUrl = uri.toString(),
            bitrateKbps = if (lossless) 960 else 320,
            durationMs = durationMs,
            isLiveRadio = false,
            isLocal = true,
            sourceBadge = "Local"
        )
    }

    companion object {
        const val DEFAULT_FOLDER_PATH = "/storage/emulated/0/Music"
        const val MIN_LONG_AUDIO_MS = 60_000L
        private const val MIN_ANY_AUDIO_MS = 1_000L
        private val AUDIO_EXTS = setOf("flac", "wav", "alac", "mp3", "m4a", "aac", "ogg", "opus", "webm")

        private fun isSupportedAudioFileName(name: String): Boolean {
            if (name.startsWith(".")) return false
            return name.substringAfterLast('.', "").lowercase() in AUDIO_EXTS
        }

        private fun isLosslessFormat(mime: String, nameOrPath: String): Boolean {
            val m = mime.lowercase()
            val ext = nameOrPath.substringAfterLast('.', "").lowercase()
            return "flac" in m || "wav" in m || "alac" in m || ext == "flac" || ext == "wav" || ext == "alac"
        }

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
