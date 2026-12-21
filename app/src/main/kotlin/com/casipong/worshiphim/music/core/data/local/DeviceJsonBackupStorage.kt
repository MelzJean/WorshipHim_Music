package com.casipong.worshiphim.music.core.data.local

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File

internal object DeviceJsonBackupStorage {
    private const val BACKUP_DIR_NAME = "WorshipHimMusic"

    fun writePayload(context: Context, fileName: String, payload: String, safTreeUri: String = ""): Boolean {
        val mediaOk = writeMediaStore(context, fileName, payload)
        val safOk = writeSafTree(context, safTreeUri, fileName, payload)
        val fileOk = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) writeLegacyFile(fileName, payload) else false
        return mediaOk || safOk || fileOk
    }

    fun readPayload(context: Context, fileName: String, safTreeUri: String = ""): String? {
        readSafTree(context, safTreeUri, fileName)?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            findMediaStoreUri(context, fileName)?.let { uri ->
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
            }
        }
        return runCatching {
            @Suppress("DEPRECATION")
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "$BACKUP_DIR_NAME/$fileName")
            if (file.isFile && file.canRead()) file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() } else null
        }.getOrNull()
    }

    private fun writeMediaStore(context: Context, fileName: String, payload: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@runCatching false
        val resolver = context.contentResolver
        val targetUri = findMediaStoreUri(context, fileName) ?: resolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$BACKUP_DIR_NAME")
            }
        ) ?: return@runCatching false
        resolver.openOutputStream(targetUri, "wt")?.use { it.write(payload.toByteArray(Charsets.UTF_8)) } ?: return@runCatching false
        true
    }.getOrDefault(false)

    private fun writeSafTree(context: Context, treeUri: String, fileName: String, payload: String): Boolean = runCatching {
        if (treeUri.isBlank()) return@runCatching false
        val dir = DocumentFile.fromTreeUri(context, Uri.parse(treeUri))?.takeIf { it.canWrite() } ?: return@runCatching false
        val existing = dir.findFile(fileName)
        val target = existing ?: dir.createFile("application/json", fileName) ?: return@runCatching false
        context.contentResolver.openOutputStream(target.uri, "wt")?.use { it.write(payload.toByteArray(Charsets.UTF_8)) } ?: return@runCatching false
        true
    }.getOrDefault(false)

    private fun readSafTree(context: Context, treeUri: String, fileName: String): String? = runCatching {
        if (treeUri.isBlank()) return@runCatching null
        val dir = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return@runCatching null
        val file = dir.findFile(fileName) ?: return@runCatching null
        context.contentResolver.openInputStream(file.uri)?.bufferedReader()?.use { it.readText() }?.takeIf { it.isNotBlank() }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun writeLegacyFile(fileName: String, payload: String): Boolean = runCatching {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), BACKUP_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        File(dir, fileName).writeText(payload, Charsets.UTF_8)
        true
    }.getOrDefault(false)

    private fun findMediaStoreUri(context: Context, fileName: String): Uri? = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@runCatching null
        val base = fileName.substringBeforeLast('.')
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("$base%.json")
        context.contentResolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cursor.getLong(0)) else null
        }
    }.getOrNull()
}
