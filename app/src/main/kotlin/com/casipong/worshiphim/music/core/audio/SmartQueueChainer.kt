package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

internal object SmartQueueChainer {

    fun chain(
        seedTrack: WorshipTrack,
        scored: List<Pair<WorshipTrack, Int>>,
        maxSize: Int,
        normalizeArtist: (String) -> String,
        vibeScore: (WorshipTrack, WorshipTrack) -> Int
    ): List<WorshipTrack> {
        if (scored.size <= 1) return scored.map { it.first }
        val remaining = scored.toMutableList()
        val result = ArrayList<WorshipTrack>(minOf(scored.size, maxSize))
        var prevTrack = seedTrack
        val recentArtists = ArrayDeque<String>(4)
        normalizeArtist(seedTrack.artist).takeIf { it.isNotBlank() }?.let { recentArtists.addLast(it) }

        while (remaining.isNotEmpty() && result.size < maxSize) {
            val prevAnalysis = AudioBpmAnalyzer.getCachedAnalysis(prevTrack.id)
            var bestIdx = 0
            var bestTotal = Int.MIN_VALUE
            for (i in remaining.indices) {
                val (cand, baseScore) = remaining[i]
                val candArtist = normalizeArtist(cand.artist)
                var total = baseScore
                total += AudioKeyDetector.harmonicAndTempoBonus(prevAnalysis, AudioBpmAnalyzer.getCachedAnalysis(cand.id)) / 2
                total += vibeScore(prevTrack, cand)
                if (candArtist.isNotBlank()) {
                    if (candArtist == recentArtists.lastOrNull()) total -= 200
                    else if (candArtist in recentArtists) total -= 35
                }
                if (total > bestTotal) {
                    bestTotal = total
                    bestIdx = i
                }
            }
            val picked = remaining.removeAt(bestIdx).first
            result += picked
            prevTrack = picked
            val pickedArtist = normalizeArtist(picked.artist)
            if (pickedArtist.isNotBlank()) {
                if (recentArtists.size >= 3) recentArtists.removeFirst()
                recentArtists.addLast(pickedArtist)
            }
        }
        return result
    }
}
