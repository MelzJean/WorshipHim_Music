package com.casipong.worshiphim.music.core.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AudioStemCache(private val context: Context) {

    private val stemsDir: File
        get() = File(context.cacheDir, "stems").apply { mkdirs() }

    fun getCachedStemFile(trackId: String): File {
        val safe = sanitizeTrackId(trackId)
        for (ext in REMOTE_EXTENSIONS) {
            val f = File(stemsDir, "$safe.$ext")
            if (f.isFile && f.length() > 0L) return f
        }
        return File(stemsDir, "$safe.wav")
    }

    fun hasCachedStem(trackId: String): Boolean {
        val safe = sanitizeTrackId(trackId)
        for (ext in REMOTE_EXTENSIONS) {
            val f = File(stemsDir, "$safe.$ext")
            if (f.isFile && f.length() > 0L) return true
        }
        val wav = File(stemsDir, "$safe.wav")
        return wav.isFile && wav.length() > WAV_HEADER_BYTES
    }

    fun listCachedStems(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val files = stemsDir.listFiles().orEmpty().sortedByDescending { it.lastModified() }
        for (f in files) {
            if (!f.isFile || f.name.endsWith(".tmp", ignoreCase = true)) continue
            val ext = f.extension.lowercase()
            val valid = (ext in REMOTE_EXTENSIONS && f.length() > 0L) ||
                (ext == "wav" && f.length() > WAV_HEADER_BYTES)
            if (valid) {
                val baseId = f.nameWithoutExtension
                if (baseId.isNotBlank() && baseId !in result) {
                    result[baseId] = ext.uppercase()
                }
            }
        }
        return result
    }

    fun createTempStemFile(trackId: String, ext: String): File {
        val safe = sanitizeTrackId(trackId)
        val cleanExt = ext.lowercase().ifBlank { "flac" }
        return File(stemsDir, "$safe.$cleanExt.tmp").apply { if (exists()) delete() }
    }

    fun commitTempStem(trackId: String, tempFile: File, ext: String): File {
        val safe = sanitizeTrackId(trackId)
        val cleanExt = ext.lowercase().ifBlank { "flac" }
        for (other in REMOTE_EXTENSIONS) {
            if (other != cleanExt) runCatching { File(stemsDir, "$safe.$other").delete() }
        }
        val target = File(stemsDir, "$safe.$cleanExt")
        if (target.exists()) target.delete()
        if (!tempFile.renameTo(target)) {
            tempFile.copyTo(target, overwrite = true)
            tempFile.delete()
        }
        return target
    }

    suspend fun openStemWriter(
        trackId: String,
        sampleRate: Int = 44_100,
        channels: Int = 2
    ): StemWavWriter = withContext(Dispatchers.IO) {
        val target = File(stemsDir, "${sanitizeTrackId(trackId)}.wav")
        val temp = File(stemsDir, "${sanitizeTrackId(trackId)}.wav.tmp")
        if (temp.exists()) temp.delete()
        StemWavWriter(temp, target, sampleRate, channels)
    }

    suspend fun deleteStem(trackId: String) = withContext(Dispatchers.IO) {
        val safe = sanitizeTrackId(trackId)
        for (ext in REMOTE_EXTENSIONS) {
            runCatching { File(stemsDir, "$safe.$ext").delete() }
        }
        runCatching { File(stemsDir, "$safe.wav").delete() }
        Unit
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        stemsDir.listFiles()?.forEach { runCatching { it.delete() } }
        Unit
    }

    private fun sanitizeTrackId(trackId: String): String =
        trackId.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "track" }

    class StemWavWriter(
        private val tempFile: File,
        private val targetFile: File,
        private val sampleRate: Int,
        private val channels: Int
    ) {
        private val raf = RandomAccessFile(tempFile, "rw")
        private var dataBytesWritten: Long = 0L

        init {
            raf.seek(WAV_HEADER_BYTES.toLong())
        }

        fun appendStereoFloatChunk(stereoPcm: FloatArray) {
            if (stereoPcm.isEmpty()) return
            val byteBuf = ByteBuffer.allocate(stereoPcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in stereoPcm) {
                val clamped = sample.coerceIn(-1.0f, 1.0f)
                byteBuf.putShort((clamped * 32767.0f).toInt().toShort())
            }
            val bytes = byteBuf.array()
            raf.write(bytes)
            dataBytesWritten += bytes.size
        }

        fun finish(): File {
            writeWavHeader()
            raf.close()
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            return targetFile
        }

        fun abort() {
            runCatching { raf.close() }
            runCatching { tempFile.delete() }
        }

        private fun writeWavHeader() {
            val bitsPerSample = 16
            val byteRate = sampleRate * channels * bitsPerSample / 8
            val blockAlign = channels * bitsPerSample / 8
            val totalDataLen = dataBytesWritten.coerceAtMost(Int.MAX_VALUE.toLong() - 36L).toInt()
            val header = ByteBuffer.allocate(WAV_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(36 + totalDataLen)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1.toShort())
            header.putShort(channels.toShort())
            header.putInt(sampleRate)
            header.putInt(byteRate)
            header.putShort(blockAlign.toShort())
            header.putShort(bitsPerSample.toShort())
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(totalDataLen)
            raf.seek(0L)
            raf.write(header.array())
        }
    }

    companion object {
        private const val WAV_HEADER_BYTES = 44
        private val REMOTE_EXTENSIONS = listOf("flac", "m4a", "mp3")
    }
}
