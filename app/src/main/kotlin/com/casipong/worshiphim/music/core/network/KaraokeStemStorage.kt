package com.casipong.worshiphim.music.core.network

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.zip.ZipInputStream

internal object KaraokeStemStorage {

    fun stemDirFor(context: Context, key: String): File =
        File(context.filesDir, "karaoke_stems/$key")

    fun findCachedStems(stemDir: File): KaraokeStemFiles? {
        if (!stemDir.isDirectory) return null
        val files = stemDir.listFiles()?.filter { it.isFile && it.length() > 1024L }.orEmpty()
        return classifyStems(files)
    }

    fun unzipStems(zipFile: File, stemDir: File): KaraokeStemFiles {
        if (stemDir.exists()) stemDir.deleteRecursively()
        stemDir.mkdirs()
        val canonicalDir = stemDir.canonicalPath
        val extracted = mutableListOf<File>()

        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = File(entry.name).name
                    val target = File(stemDir, name)
                    require(target.canonicalPath.startsWith(canonicalDir)) { "Invalid zip entry" }
                    target.outputStream().use { out -> zis.copyTo(out) }
                    if (target.length() > 0L) extracted += target
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return classifyStems(extracted) ?: error("No audio stems found in server ZIP")
    }

    fun copyUriToTempFile(context: Context, uri: Uri, nameHint: String): File {
        val ext = nameHint.substringAfterLast('.', "mp3").take(5).ifBlank { "mp3" }
        val temp = File(context.cacheDir, "upload_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Unable to read selected audio file")
        if (temp.length() == 0L) error("Selected audio file is empty")
        return temp
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx).orEmpty().ifBlank { "audio.mp3" }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "audio.mp3" } ?: "audio.mp3"
    }

    fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(100).ifBlank { "track" }

    private fun classifyStems(files: List<File>): KaraokeStemFiles? {
        if (files.isEmpty()) return null
        val vocal = files.firstOrNull {
            it.name.contains("vocal", ignoreCase = true) && !it.name.contains("no_vocal", ignoreCase = true)
        }
        val instrumental = files.firstOrNull {
            val n = it.name.lowercase()
            n.contains("inst") || n.contains("no_vocal") || n.contains("accompaniment") || n.contains("minus")
        } ?: files.firstOrNull { it != vocal } ?: return null
        return KaraokeStemFiles(instrumentalFile = instrumental, vocalFile = vocal)
    }
}
