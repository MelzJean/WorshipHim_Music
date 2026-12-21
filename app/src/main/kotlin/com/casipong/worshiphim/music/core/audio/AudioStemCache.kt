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

    fun getCachedStemFile(trackId: String): File =
        File(stemsDir, "${sanitizeTrackId(trackId)}.wav")

    fun hasCachedStem(trackId: String): Boolean {
        val file = getCachedStemFile(trackId)
        return file.isFile && file.length() > WAV_HEADER_BYTES
    }

    suspend fun openStemWriter(
        trackId: String,
        sampleRate: Int = 44_100,
        channels: Int = 2
    ): StemWavWriter = withContext(Dispatchers.IO) {
        val target = getCachedStemFile(trackId)
        val temp = File(stemsDir, "${sanitizeTrackId(trackId)}.wav.tmp")
        if (temp.exists()) temp.delete()
        StemWavWriter(temp, target, sampleRate, channels)
    }

    suspend fun deleteStem(trackId: String) = withContext(Dispatchers.IO) {
        runCatching { getCachedStemFile(trackId).delete() }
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
    }
}
