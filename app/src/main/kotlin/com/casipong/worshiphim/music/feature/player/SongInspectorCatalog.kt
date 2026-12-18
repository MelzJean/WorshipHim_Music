package com.casipong.worshiphim.music.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.audio.AudioAnalysisResult
import com.casipong.worshiphim.music.core.audio.AudioBpmAnalyzer
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

internal data class AudioTechnicalSpecs(
    val summaryLine: String,
    val codecContainer: String,
    val sampleRate: String,
    val bitrateDepth: String,
    val durationAndEra: String,
    val fileSize: String,
    val replayGain: String,
    val tempoBpm: String,
    val musicalKey: String? = null,
    val clipboardText: String
)

internal object SongInspectorCatalog {

    private val TAGALOG_MARKERS = listOf(
        "tapat", "ikaw", "panginoon", "diyos", "hesus", "pagsamba", "papuri",
        "salamat", "dakila", "luwalhati", "walang", "hanggang", "kanlungan",
        "tagalog", "musikatha", "malayang pilipino", "victory worship", "faithmusic"
    )
    private val BISAYA_MARKERS = listOf(
        "gugma", "ginhawa", "kinabuhi", "bisaya", "cebuano", "pagdayeg", "balaan"
    )

    fun languageBadgeFor(track: WorshipTrack): String {
        val text = "${track.title} ${track.artist} ${track.subtitle}".lowercase()
        return when {
            BISAYA_MARKERS.any { it in text } -> "CEB"
            track.genre == HomeGenre.GOSPEL_CHOIR || TAGALOG_MARKERS.any { it in text } -> "TL"
            else -> "EN"
        }
    }

    fun albumLabelFor(track: WorshipTrack): String =
        track.subtitle.takeIf { it.isNotBlank() }
            ?: track.renditionTag?.takeIf { it.isNotBlank() }
            ?: track.genre.label

    fun sleepTimerLabel(sleepTimerIndex: Int): String = when (sleepTimerIndex) {
        1 -> "Soaking • 15m"
        2 -> "Soaking • 30m"
        3 -> "Soaking • End Track"
        else -> "Soaking • Off"
    }

    fun inspect(
        track: WorshipTrack,
        settings: UserSettings,
        localFileBytes: Long? = null,
        qualityLabel: String = "",
        analysis: AudioAnalysisResult? = null,
        isAnalyzing: Boolean = false
    ): AudioTechnicalSpecs {
        val urlLower = track.streamUrl.lowercase()
        val mimeLower = analysis?.mimeType?.lowercase().orEmpty()
        val kbps = (analysis?.bitrateBps?.div(1000))?.takeIf { it > 0 }
            ?: track.bitrateKbps.takeIf { it > 0 }
            ?: 192
        val isFlac = "flac" in mimeLower || kbps >= 500 || urlLower.endsWith(".flac")
        val isMp3 = "mpeg" in mimeLower || urlLower.endsWith(".mp3")
        val isOpus = "opus" in mimeLower || "opus" in urlLower || "webm" in urlLower
        val isVorbis = "vorbis" in mimeLower || urlLower.endsWith(".ogg")

        val codec = when {
            isFlac -> "FLAC (Hi-Res)"
            isMp3 -> "MP3 (MPEG-1)"
            isOpus -> "Opus (WebM)"
            isVorbis -> "Vorbis (OGG)"
            track.isLiveRadio -> "AAC / MP3 Stream"
            else -> "AAC-LC (M4A)"
        }
        val sampleRate = analysis?.sampleRateHz?.takeIf { it > 0 }?.let { "%,d Hz".format(it) }
            ?: when {
                isFlac -> "96,000 Hz"
                isOpus -> "48,000 Hz"
                else -> "44,100 Hz"
            }
        val bitDepth = analysis?.bitDepthBits?.let { "$it-bit" }
            ?: if (isFlac) "24-bit" else "16-bit"
        val bitrateDepth = if (track.isLiveRadio) {
            "$kbps kbps • Live"
        } else {
            "%,d kbps • %s".format(kbps, bitDepth)
        }

        val durationLabel = when {
            track.isLiveRadio -> "Live Broadcast"
            track.durationMs > 0L -> {
                val sec = track.durationMs / 1000L
                "%d:%02d".format(sec / 60L, sec % 60L)
            }
            else -> "Full Track"
        }
        val eraPart = track.releaseYear?.toString() ?: track.genre.label
        val durationAndEra = "$durationLabel • $eraPart"

        val fileSize = when {
            localFileBytes != null && localFileBytes > 0L -> formatBytes(localFileBytes)
            track.isLiveRadio -> "Live Stream"
            track.durationMs > 0L -> {
                val estBytes = (kbps * 1000L / 8L) * (track.durationMs / 1000L)
                "~${formatBytes(estBytes)}"
            }
            else -> qualityLabel.ifBlank { track.sourceBadge }
        }

        val replayGain = if (settings.loudnessNormalization) "-14 LUFS (Active)" else "Off (0.0 dB)"
        val detectedBpm = analysis?.bpm
        val detectedKey = analysis?.musicalKey?.let { "Key $it" }
        val tempoBpm = when {
            track.isLiveRadio -> "Live Stream"
            detectedBpm != null -> "$detectedBpm BPM"
            isAnalyzing -> "Analyzing..."
            else -> "—"
        }
        val summaryLine = if (isFlac) {
            "$bitDepth / ${sampleRate.replace(",000 Hz", "kHz")} • FLAC Lossless"
        } else {
            "$kbps kbps • $codec"
        }

        val clipboardText = buildString {
            append("${track.title} — ${track.artist}")
            append(" | $codec $bitDepth / $sampleRate ($kbps kbps)")
            append(" | $durationAndEra")
            if (detectedKey != null) append(" | $detectedKey")
            if (detectedBpm != null) append(" | $detectedBpm BPM")
        }

        return AudioTechnicalSpecs(
            summaryLine = summaryLine,
            codecContainer = codec,
            sampleRate = sampleRate,
            bitrateDepth = bitrateDepth,
            durationAndEra = durationAndEra,
            fileSize = fileSize,
            replayGain = replayGain,
            tempoBpm = tempoBpm,
            musicalKey = detectedKey,
            clipboardText = clipboardText
        )
    }

    private fun formatBytes(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    }
}

@Composable
internal fun rememberTrackAnalysisState(track: WorshipTrack): Pair<AudioAnalysisResult?, Boolean> {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    var analysis by remember(track.id) { mutableStateOf(AudioBpmAnalyzer.getCachedAnalysis(track.id)) }
    var isAnalyzing by remember(track.id) {
        mutableStateOf(analysis?.bpm == null && !track.isLiveRadio)
    }
    LaunchedEffect(track.id) {
        if (analysis?.bpm == null && !track.isLiveRadio) {
            isAnalyzing = true
            analysis = AudioBpmAnalyzer.analyzeTrack(context, track, container)
            isAnalyzing = false
        }
    }
    return analysis to isAnalyzing
}
