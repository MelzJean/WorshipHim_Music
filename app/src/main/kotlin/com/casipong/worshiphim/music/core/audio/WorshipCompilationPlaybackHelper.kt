package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipCompilationSplitter
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun CoroutineScope.launchSmartQueueExpansion(
    track: WorshipTrack,
    poolQueue: List<WorshipTrack>,
    streamDataSource: WorshipStreamDataSource,
    currentTrackProvider: () -> WorshipTrack?,
    currentQueueProvider: () -> List<WorshipTrack>,
    onExpanded: (List<WorshipTrack>) -> Unit
): Job = launch {
    val refined = expandSmartQueueAction(track, poolQueue, streamDataSource)
    val active = currentTrackProvider()
    if (active != null && active.id == track.id && refined.size > 1) {
        val baseList = currentQueueProvider().ifEmpty { listOf(active) }.take(1)
        val merged = (baseList + refined.drop(1)).distinctBy { it.id }
        onExpanded(merged)
    }
}

internal fun CoroutineScope.launchCompilationSplitAction(
    track: WorshipTrack,
    streamDataSource: WorshipStreamDataSource,
    currentTrackProvider: () -> WorshipTrack?,
    currentQueueProvider: () -> List<WorshipTrack>,
    onSplitReady: (List<WorshipTrack>) -> Unit
): Job? {
    if (track.isLocal || track.isLiveRadio || track.isClippedSegment ||
        !WorshipCompilationSplitter.isLikelyCompilation(track)
    ) {
        return null
    }
    return launch(Dispatchers.IO) {
        val info = streamDataSource.getCachedStreamInfo(track.streamUrl) ?: return@launch
        val subTracks = WorshipCompilationSplitter.extractSubTracksWithFallbacks(info, track, streamDataSource)
        if (subTracks.size < 2) return@launch
        withContext(Dispatchers.Main.immediate) {
            val active = currentTrackProvider()
            if (active?.id != track.id) return@withContext
            val existing = currentQueueProvider()
            val idx = existing.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            val prefix = existing.take(idx + 1)
            val suffix = existing.drop(idx + 1)
            val updated = (prefix + subTracks + suffix).distinctBy { it.id }
            onSplitReady(updated)
        }
    }
}

internal fun CoroutineScope.launchPostStartBackgroundWork(
    track: WorshipTrack,
    poolQueue: List<WorshipTrack>,
    streamDataSource: WorshipStreamDataSource,
    currentTrackProvider: () -> WorshipTrack?,
    currentQueueProvider: () -> List<WorshipTrack>,
    onQueueUpdated: (List<WorshipTrack>) -> Unit
): Pair<Job?, Job> {
    val splitJob = launchCompilationSplitAction(track, streamDataSource, currentTrackProvider, currentQueueProvider, onQueueUpdated)
    val expandJob = launchSmartQueueExpansion(track, poolQueue, streamDataSource, currentTrackProvider, currentQueueProvider, onQueueUpdated)
    return splitJob to expandJob
}

internal fun CoroutineScope.launchSetContinuationExpansion(
    seedTrack: WorshipTrack,
    preservedSetIds: Set<String>,
    poolQueue: List<WorshipTrack>,
    streamDataSource: WorshipStreamDataSource,
    currentQueueProvider: () -> List<WorshipTrack>,
    onExpanded: (List<WorshipTrack>) -> Unit
): Job = launch {
    val refined = expandSmartQueueAction(seedTrack, poolQueue, streamDataSource)
    val existing = currentQueueProvider()
    if (existing.any { it.id in preservedSetIds } && refined.size > 1) {
        val merged = (existing + refined.drop(1)).distinctBy { it.id }
        if (merged.size > existing.size) onExpanded(merged)
    }
}
