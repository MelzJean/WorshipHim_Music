package com.casipong.worshiphim.music.feature.player

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

internal object SongCreditsCatalog {

    fun badgeLabelsFor(track: WorshipTrack): List<String> = buildList {
        add(
            when {
                track.isLiveRadio -> "Live Stream"
                track.isLocal -> "Local File"
                track.bitrateKbps > 0 -> "${track.bitrateKbps} kbps"
                else -> "WorshipHim Music"
            }
        )
        add(track.renditionTag?.takeIf { it.isNotBlank() } ?: track.genre.label)
        track.releaseYear?.let { add(it.toString()) }
    }

    fun creditRowsFor(
        track: WorshipTrack,
        detectedBpm: Int? = null,
        isAnalyzingBpm: Boolean = false
    ): List<Pair<String, String>> = buildList {
        add("Performed By" to track.artist.ifBlank { "Worship Ministry" })
        add("Genre" to track.genre.label)
        add("Rendition" to (track.renditionTag?.takeIf { it.isNotBlank() } ?: if (track.isLiveRadio) "Live Broadcast" else "Full Track"))
        val dur = formatDuration(track.durationMs, track.isLiveRadio)
        if (dur != null) add("Duration" to dur)
        val tempoLabel = when {
            track.isLiveRadio -> "Live Stream"
            detectedBpm != null -> "$detectedBpm BPM"
            isAnalyzingBpm -> "Analyzing..."
            else -> null
        }
        if (tempoLabel != null) add("Tempo" to tempoLabel)
        track.releaseYear?.let { add("Release Year" to it.toString()) }
        add("Source" to if (track.isLocal) "On-Device Audio" else "WorshipHim Music")
    }

    private fun formatDuration(durationMs: Long, isLive: Boolean): String? {
        if (isLive) return "Live"
        if (durationMs <= 0L) return null
        val totalSec = durationMs / 1000L
        return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
    }
}
