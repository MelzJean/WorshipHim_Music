package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

class AudioPcmDecoder(private val context: Context) {

    suspend fun decodeChunks(
        sourceUri: String,
        chunkSizeFrames: Int,
        onChunk: suspend (chunk: FloatArray, progress: Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            configureExtractor(extractor, sourceUri)
            val trackIndex = findAudioTrackIndex(extractor)
            require(trackIndex >= 0) { "No audio track found in source" }
            extractor.selectTrack(trackIndex)

            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing audio MIME type")
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else {
                0L
            }

            var srcSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var srcChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val info = MediaCodec.BufferInfo()
            val staging = FloatArrayList(chunkSizeFrames * 2 + 4096)
            var inputDone = false
            var outputDone = false
            var lastPtsUs = 0L

            while (!outputDone) {
                coroutineContext.ensureActive()
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            lastPtsUs = extractor.sampleTime.coerceAtLeast(lastPtsUs)
                            codec.queueInputBuffer(inIdx, 0, sampleSize, lastPtsUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val stereo = toStereo44k(outBuf, pcmEncoding, srcChannels, srcSampleRate)
                            staging.addAll(stereo)

                            val progress = if (durationUs > 0L) {
                                (info.presentationTimeUs.toFloat() / durationUs).coerceIn(0f, 0.99f)
                            } else {
                                0.5f
                            }
                            while (staging.size >= chunkSizeFrames * 2) {
                                coroutineContext.ensureActive()
                                val chunk = staging.popFront(chunkSizeFrames * 2)
                                onChunk(chunk, progress)
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            if (staging.size > 0) {
                coroutineContext.ensureActive()
                val tail = staging.popFront(staging.size)
                val padded = FloatArray(chunkSizeFrames * 2)
                tail.copyInto(padded)
                onChunk(padded, 1.0f)
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun configureExtractor(extractor: MediaExtractor, sourceUri: String) {
        val uri = Uri.parse(sourceUri)
        when (uri.scheme?.lowercase()) {
            "http", "https" -> extractor.setDataSource(
                sourceUri,
                mapOf("User-Agent" to NewPipeDownloader.BROWSER_USER_AGENT)
            )
            "content" -> extractor.setDataSource(context, uri, null)
            "file" -> extractor.setDataSource(uri.path ?: sourceUri)
            else -> extractor.setDataSource(sourceUri)
        }
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) return i
        }
        return -1
    }

    private fun toStereo44k(
        buffer: java.nio.ByteBuffer,
        pcmEncoding: Int,
        srcChannels: Int,
        srcSampleRate: Int
    ): FloatArray {
        val ordered = buffer.order(ByteOrder.LITTLE_ENDIAN)
        val rawFloats = if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
            val fb = ordered.asFloatBuffer()
            FloatArray(fb.remaining()).also { fb.get(it) }
        } else {
            val sb = ordered.asShortBuffer()
            FloatArray(sb.remaining()) { (sb.get() / 32768.0f).coerceIn(-1.0f, 1.0f) }
        }

        val srcFrames = rawFloats.size / srcChannels
        if (srcFrames == 0) return FloatArray(0)

        val stereo = FloatArray(srcFrames * 2)
        if (srcChannels == 1) {
            for (i in 0 until srcFrames) {
                val s = rawFloats[i]
                stereo[i * 2] = s
                stereo[i * 2 + 1] = s
            }
        } else {
            for (i in 0 until srcFrames) {
                stereo[i * 2] = rawFloats[i * srcChannels]
                stereo[i * 2 + 1] = rawFloats[i * srcChannels + 1]
            }
        }

        if (srcSampleRate == TARGET_SAMPLE_RATE || srcSampleRate <= 0) return stereo

        val ratio = srcSampleRate.toDouble() / TARGET_SAMPLE_RATE
        val outFrames = ((srcFrames / ratio).toInt()).coerceAtLeast(1)
        val resampled = FloatArray(outFrames * 2)
        for (i in 0 until outFrames) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, srcFrames - 1)
            val idx1 = (idx0 + 1).coerceIn(0, srcFrames - 1)
            val frac = (srcPos - idx0).toFloat()
            val l0 = stereo[idx0 * 2]
            val l1 = stereo[idx1 * 2]
            val r0 = stereo[idx0 * 2 + 1]
            val r1 = stereo[idx1 * 2 + 1]
            resampled[i * 2] = l0 + (l1 - l0) * frac
            resampled[i * 2 + 1] = r0 + (r1 - r0) * frac
        }
        return resampled
    }

    private class FloatArrayList(initialCapacity: Int) {
        private var data = FloatArray(initialCapacity)
        var size: Int = 0
            private set

        fun addAll(items: FloatArray) {
            if (items.isEmpty()) return
            if (size + items.size > data.size) {
                data = data.copyOf(maxOf(data.size * 2, size + items.size))
            }
            items.copyInto(data, destinationOffset = size)
            size += items.size
        }

        fun popFront(count: Int): FloatArray {
            val n = minOf(count, size)
            val out = data.copyOfRange(0, n)
            val remaining = size - n
            if (remaining > 0) data.copyInto(data, destinationOffset = 0, startIndex = n, endIndex = size)
            size = remaining
            return out
        }
    }

    companion object {
        private const val TIMEOUT_US = 10_000L
        private const val TARGET_SAMPLE_RATE = 44_100
    }
}
