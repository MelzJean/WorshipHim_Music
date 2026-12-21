package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt

data class AudioAnalysisResult(
    val bpm: Int? = null,
    val sampleRateHz: Int? = null,
    val bitrateBps: Int? = null,
    val mimeType: String? = null,
    val bitDepthBits: Int? = null,
    val musicalKey: String? = null
)

/**
 * Estimates actual song tempo (BPM) and technical format specs from live ExoPlayer PCM
 * (when currently playing) or decoded audio PCM via [MediaExtractor] + [MediaCodec].
 */
object AudioBpmAnalyzer {

    private const val ANALYSIS_TIMEOUT_MS = 12_000L
    private const val MAX_ANALYZE_US = 24_000_000L
    private const val SKIP_INTRO_THRESHOLD_US = 60_000_000L
    private const val SKIP_INTRO_SEEK_US = 25_000_000L
    private val HTTP_HEADERS = mapOf("User-Agent" to "Mozilla/5.0 (Android) WorshipHimMusic/1.0")

    private val analysisCache = ConcurrentHashMap<String, AudioAnalysisResult>()

    fun getCachedBpm(trackId: String): Int? = analysisCache[trackId]?.bpm

    fun getCachedAnalysis(trackId: String): AudioAnalysisResult? = analysisCache[trackId]

    suspend fun detectBpm(context: Context, track: WorshipTrack, container: AppContainer?): Int? =
        analyzeTrack(context, track, container)?.bpm

    suspend fun analyzeTrack(
        context: Context,
        track: WorshipTrack,
        container: AppContainer?
    ): AudioAnalysisResult? {
        analysisCache[track.id]?.let { cached ->
            if (cached.bpm != null || track.isLiveRadio) return cached
        }

        val isCurrentlyPlaying = container?.audioController?.currentTrack?.value?.id == track.id
        if (isCurrentlyPlaying) {
            val liveFmt = LivePcmTempoTracker.currentFormat()
            val liveSnap = LivePcmTempoTracker.snapshotEnvelope()
            if (liveSnap != null) {
                val liveMono = LivePcmTempoTracker.snapshotDecimatedMono()
                val (bpm, key) = withContext(Dispatchers.Default) {
                    val b = LivePcmTempoTracker.estimateBpmFromEnvelope(liveSnap.first, liveSnap.second)
                    val k = liveMono?.let { AudioKeyDetector.detectKeyFromDecimatedMono(it.first, it.second) }
                    b to k
                }
                val result = AudioAnalysisResult(
                    bpm = bpm,
                    sampleRateHz = liveFmt.sampleRateHz,
                    bitDepthBits = liveFmt.bitDepthBits,
                    musicalKey = key
                )
                if (bpm != null || key != null) analysisCache[track.id] = result
                return result
            }
            if (track.isLiveRadio) {
                return AudioAnalysisResult(
                    bpm = null,
                    sampleRateHz = liveFmt.sampleRateHz,
                    bitDepthBits = liveFmt.bitDepthBits
                )
            }
        }
        if (track.isLiveRadio) return null

        return withContext(Dispatchers.IO) {
            val uris = if (container != null) {
                runCatching {
                    resolvePlayableUrisAction(
                        context = context,
                        track = track,
                        rawStreamUrl = track.streamUrl,
                        savedTrackDao = container.database.savedTrackDao(),
                        streamDataSource = container.worshipStreamDataSource
                    )
                }.getOrDefault(emptyList())
            } else {
                listOf(track.streamUrl).filter { isLocalPlayableUri(it) }
            }
            val uri = uris.firstOrNull { it.isNotBlank() } ?: return@withContext null

            val detected = withTimeoutOrNull(ANALYSIS_TIMEOUT_MS) {
                runInterruptible(Dispatchers.IO) { runCatching { analyzeUri(context, uri) }.getOrNull() }
            }
            if (detected != null && (detected.bpm != null || detected.sampleRateHz != null)) {
                analysisCache[track.id] = detected
            }
            detected
        }
    }

    private fun analyzeUri(context: Context, uri: String): AudioAnalysisResult? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (isLocalPlayableUri(uri)) {
                extractor.setDataSource(context, normalizePlayableUri(uri), null)
            } else {
                extractor.setDataSource(uri, HTTP_HEADERS)
            }
            val trackIndex = (0 until extractor.trackCount).firstOrNull { idx ->
                extractor.getTrackFormat(idx).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null

            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getIntOrNull(MediaFormat.KEY_SAMPLE_RATE) ?: 44_100
            var channelCount = (format.getIntOrNull(MediaFormat.KEY_CHANNEL_COUNT) ?: 2).coerceAtLeast(1)
            val bitrateBps = format.getIntOrNull(MediaFormat.KEY_BIT_RATE)?.takeIf { it > 0 }
            var bitDepthBits = if (mime.equals("audio/flac", ignoreCase = true)) 24 else 16
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            extractor.selectTrack(trackIndex)
            val startUs = if (durationUs > SKIP_INTRO_THRESHOLD_US) SKIP_INTRO_SEEK_US else 0L
            if (startUs > 0L) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            var hopSamples = (sampleRate / 86).coerceAtLeast(128)
            var pcmEncoding = format.getIntOrNull(MediaFormat.KEY_PCM_ENCODING) ?: AudioFormat.ENCODING_PCM_16BIT
            val energies = ArrayList<Float>(2_200)
            var chromaAccum = AudioKeyDetector.ChromaAccumulator(sampleRate)
            var sumSq = 0.0; var sampleAccum = 0; var inputDone = false; var outputDone = false
            val info = MediaCodec.BufferInfo()

            while (!outputDone && !Thread.currentThread().isInterrupted) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val read = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        val pts = extractor.sampleTime
                        if (read < 0 || (pts > 0L && pts - startUs > MAX_ANALYZE_US)) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, read, pts, 0); extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        sampleRate = outFmt.getIntOrNull(MediaFormat.KEY_SAMPLE_RATE) ?: sampleRate
                        channelCount = (outFmt.getIntOrNull(MediaFormat.KEY_CHANNEL_COUNT) ?: channelCount).coerceAtLeast(1)
                        outFmt.getIntOrNull(MediaFormat.KEY_PCM_ENCODING)?.let { enc ->
                            pcmEncoding = enc
                            bitDepthBits = when (enc) { AudioFormat.ENCODING_PCM_FLOAT -> 32; AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24; else -> bitDepthBits }
                        }
                        hopSamples = (sampleRate / 86).coerceAtLeast(128)
                        chromaAccum = AudioKeyDetector.ChromaAccumulator(sampleRate)
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        val safeLimit = if (outBuf != null) (info.offset + info.size).coerceAtMost(outBuf.capacity()) else 0
                        if (outBuf != null && info.size > 0 && info.offset in 0 until safeLimit) {
                            outBuf.clear(); outBuf.position(info.offset); outBuf.limit(safeLimit)
                            consumePcmBuffer(outBuf, pcmEncoding, channelCount) { mono ->
                                chromaAccum.feed(mono); sumSq += mono * mono; sampleAccum++
                                if (sampleAccum >= hopSamples) { energies.add(sqrt(sumSq / sampleAccum).toFloat()); sumSq = 0.0; sampleAccum = 0 }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
            }
            if (Thread.currentThread().isInterrupted) return null

            val bpm = if (energies.size >= 256) {
                LivePcmTempoTracker.estimateBpmFromEnvelope(energies.toFloatArray(), sampleRate.toFloat() / hopSamples.toFloat())
            } else null
            val musicalKey = chromaAccum.detectKey()
            return AudioAnalysisResult(bpm, sampleRate, bitrateBps, mime, bitDepthBits, musicalKey)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private inline fun consumePcmBuffer(buf: ByteBuffer, encoding: Int, ch: Int, onMono: (Float) -> Unit) {
        val le = buf.order(ByteOrder.LITTLE_ENDIAN)
        when (encoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val fb = le.asFloatBuffer(); val n = fb.remaining(); var i = 0
                while (i + ch <= n) { var m = 0f; for (c in 0 until ch) m += fb.get(i + c); onMono((m / ch).coerceIn(-1f, 1f)); i += ch }
            }
            AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                val frameBytes = ch * 3
                while (le.remaining() >= frameBytes) {
                    var m = 0f
                    for (c in 0 until ch) {
                        val b0 = le.get().toInt() and 0xFF; val b1 = le.get().toInt() and 0xFF; val b2 = le.get().toInt()
                        m += ((b2 shl 16) or (b1 shl 8) or b0) / 8_388_608f
                    }
                    onMono(m / ch)
                }
            }
            else -> {
                val sb = le.asShortBuffer(); val n = sb.remaining(); var i = 0
                while (i + ch <= n) { var m = 0f; for (c in 0 until ch) m += sb.get(i + c) / 32768f; onMono(m / ch); i += ch }
            }
        }
    }

    private fun MediaFormat.getIntOrNull(key: String): Int? =
        if (containsKey(key)) getInteger(key) else null
}
