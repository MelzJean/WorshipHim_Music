package com.casipong.worshiphim.music.core.data.download

import androidx.media3.common.MimeTypes
import com.casipong.worshiphim.music.core.network.MultiSourceStreamExtractor
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

internal data class AudioContainerSpec(val extension: String, val mimeType: String)

internal object FastStreamDownloader {
    private const val CHUNK_SIZE_BYTES = 1_572_864L // 1.5 MB chunks bypass YouTube CDN throttling
    private const val MIN_PARALLEL_BYTES = 524_288L // 512 KB
    private const val PARALLEL_CONNECTIONS = 4
    private const val IO_BUFFER_BYTES = 64 * 1024
    private const val PROGRESS_THROTTLE_MS = 75L
    private val CLEN_REGEX = Regex("""[?&]clen=(\d+)""")
    private val CONTENT_RANGE_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

    fun resolveContainerSpec(url: String, cachedMime: String?, preferFlac: Boolean): AudioContainerSpec {
        val inferred = cachedMime?.takeIf { it.isNotBlank() } ?: MultiSourceStreamExtractor.inferAudioMimeType(url).orEmpty()
        val lower = inferred.lowercase()
        return when {
            preferFlac && ("flac" in lower || url.contains("flac", ignoreCase = true)) -> AudioContainerSpec("flac", "audio/flac")
            MimeTypes.AUDIO_WEBM in lower || "webm" in lower || "opus" in lower -> AudioContainerSpec("webm", "audio/webm")
            MimeTypes.AUDIO_MP4 in lower || MimeTypes.VIDEO_MP4 in lower || "mp4" in lower || "m4a" in lower || "aac" in lower ->
                AudioContainerSpec("m4a", "audio/mp4")
            MimeTypes.AUDIO_OGG in lower || "ogg" in lower -> AudioContainerSpec("ogg", "audio/ogg")
            else -> AudioContainerSpec("mp3", "audio/mpeg")
        }
    }

    suspend fun downloadToTempFile(
        url: String,
        tempFile: File,
        onProgress: (Float) -> Unit
    ): Long {
        val client = NewPipeDownloader.playbackOkHttpClient()
        val clenBytes = CLEN_REGEX.find(url)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
        val totalLength = clenBytes ?: probeRangeTotalLength(client, url)

        if (totalLength != null && totalLength >= MIN_PARALLEL_BYTES) {
            val parallelResult = runCatching {
                downloadParallelRanges(client, url, tempFile, totalLength, onProgress)
            }.onFailure { if (it is CancellationException) throw it }
            val written = parallelResult.getOrNull()
            if (written != null && written == totalLength) return written
        }
        return downloadSingleStream(client, url, tempFile, totalLength ?: 0L, onProgress)
    }

    private suspend fun probeRangeTotalLength(client: OkHttpClient, url: String): Long? =
        runInterruptible(Dispatchers.IO) {
            runCatching {
                val req = buildStreamRequest(url, "bytes=0-0")
                client.newCall(req).execute().use { resp ->
                    if (resp.code != 206) return@use null
                    val cr = resp.header("Content-Range").orEmpty()
                    CONTENT_RANGE_REGEX.find(cr)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
                }
            }.getOrNull()
        }

    private suspend fun downloadParallelRanges(
        client: OkHttpClient,
        url: String,
        tempFile: File,
        totalLength: Long,
        onProgress: (Float) -> Unit
    ): Long = coroutineScope {
        val ranges = ArrayList< LongRange >(((totalLength / CHUNK_SIZE_BYTES) + 2).toInt())
        var cursor = 0L
        while (cursor < totalLength) {
            val end = (cursor + CHUNK_SIZE_BYTES - 1L).coerceAtMost(totalLength - 1L)
            ranges += (cursor..end)
            cursor = end + 1L
        }

        val downloaded = AtomicLong(0L)
        val lastEmitMs = AtomicLong(0L)
        val semaphore = Semaphore(PARALLEL_CONNECTIONS)

        RandomAccessFile(tempFile, "rw").use { raf ->
            raf.setLength(totalLength)
            val fileChannel = raf.channel
            ranges.map { range ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        fetchRangeChunk(client, url, fileChannel, range, totalLength, downloaded, lastEmitMs, onProgress)
                    }
                }
            }.awaitAll()
            fileChannel.force(false)
        }
        onProgress(1f)
        downloaded.get()
    }

    private suspend fun fetchRangeChunk(
        client: OkHttpClient,
        url: String,
        fileChannel: FileChannel,
        range: LongRange,
        totalLength: Long,
        downloaded: AtomicLong,
        lastEmitMs: AtomicLong,
        onProgress: (Float) -> Unit
    ) {
        val expected = range.last - range.first + 1L
        val req = buildStreamRequest(url, "bytes=${range.first}-${range.last}")
        val call = client.newCall(req)
        val cancelHandle = coroutineContext.job.invokeOnCompletion { if (it != null) call.cancel() }
        try {
            runInterruptible {
                call.execute().use { resp ->
                    if (resp.code != 206 && !(resp.code == 200 && range.first == 0L && range.last == totalLength - 1L)) {
                        error("Range HTTP ${resp.code}")
                    }
                    val stream = resp.body?.byteStream() ?: error("Empty range body")
                    val buffer = ByteArray(IO_BUFFER_BYTES)
                    var writePos = range.first
                    var chunkRead = 0L
                    while (chunkRead < expected) {
                        if (Thread.currentThread().isInterrupted) throw CancellationException()
                        val toRead = minOf(buffer.size.toLong(), expected - chunkRead).toInt()
                        val read = stream.read(buffer, 0, toRead)
                        if (read <= 0) break
                        writeFully(fileChannel, buffer, read, writePos)
                        writePos += read
                        chunkRead += read
                        val totalDone = downloaded.addAndGet(read.toLong())
                        emitThrottledProgress(totalDone, totalLength, lastEmitMs, onProgress)
                    }
                    if (chunkRead != expected) error("Incomplete chunk ($chunkRead/$expected)")
                }
            }
        } catch (err: Throwable) {
            if (!coroutineContext.job.isActive || err is CancellationException) {
                call.cancel()
                throw CancellationException("Download chunk cancelled", err)
            }
            throw err
        } finally {
            cancelHandle.dispose()
        }
        coroutineContext.ensureActive()
    }

    private suspend fun downloadSingleStream(
        client: OkHttpClient,
        url: String,
        tempFile: File,
        knownLength: Long,
        onProgress: (Float) -> Unit
    ): Long {
        val call = client.newCall(buildStreamRequest(url, rangeHeader = null))
        val cancelHandle = coroutineContext.job.invokeOnCompletion { if (it != null) call.cancel() }
        return try {
            runInterruptible(Dispatchers.IO) {
                call.execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty audio body")
                    val total = body.contentLength().takeIf { it > 0L } ?: knownLength
                    val buffer = ByteArray(IO_BUFFER_BYTES)
                    val lastEmitMs = AtomicLong(0L)
                    var written = 0L
                    tempFile.outputStream().use { out ->
                        val ins = body.byteStream()
                        while (true) {
                            if (Thread.currentThread().isInterrupted) throw CancellationException()
                            val read = ins.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            written += read
                            emitThrottledProgress(written, total, lastEmitMs, onProgress)
                        }
                        out.flush()
                    }
                    if (written <= 0L) error("Empty audio stream")
                    onProgress(1f)
                    written
                }
            }
        } catch (err: Throwable) {
            if (!coroutineContext.job.isActive || err is CancellationException) {
                call.cancel()
                throw CancellationException("Download cancelled", err)
            }
            throw err
        } finally {
            cancelHandle.dispose()
        }
    }

    private fun buildStreamRequest(url: String, rangeHeader: String?): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", NewPipeDownloader.userAgentForStreamUrl(url))
            .header("Accept", "*/*")
            .apply { if (rangeHeader != null) header("Range", rangeHeader) }
            .build()

    private fun writeFully(channel: FileChannel, bytes: ByteArray, length: Int, position: Long) {
        val bb = ByteBuffer.wrap(bytes, 0, length)
        var pos = position
        while (bb.hasRemaining()) {
            pos += channel.write(bb, pos)
        }
    }

    private fun emitThrottledProgress(done: Long, total: Long, lastEmitMs: AtomicLong, onProgress: (Float) -> Unit) {
        val now = System.currentTimeMillis()
        val prev = lastEmitMs.get()
        if (now - prev >= PROGRESS_THROTTLE_MS && lastEmitMs.compareAndSet(prev, now)) {
            val frac = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0.01f, 0.99f) else 0.5f
            onProgress(frac)
        }
    }
}
