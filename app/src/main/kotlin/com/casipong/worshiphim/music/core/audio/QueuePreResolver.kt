package com.casipong.worshiphim.music.core.audio

import android.content.Context
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.StreamUrlCache
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun CoroutineScope.preResolveNeighborsAction(
    context: Context,
    queue: List<WorshipTrack>,
    currentIndex: Int,
    settings: UserSettings,
    qualityResolver: NetworkQualityResolver,
    savedTrackDao: SavedTrackDao,
    streamDataSource: WorshipStreamDataSource,
    previousJob: Job?
): Job? {
    if (queue.size <= 1 || qualityResolver.isOffline()) return previousJob
    val nextIdx = (currentIndex + 1).takeIf { it in queue.indices }
    val targets = listOfNotNull(nextIdx, (currentIndex + 2).takeIf { it in queue.indices }, (currentIndex - 1).takeIf { it in queue.indices })
        .filter { it != currentIndex }
        .distinct()
        .map { queue[it] }
    if (targets.isEmpty()) return previousJob
    previousJob?.cancel()
    return launch(Dispatchers.IO) {
        targets.map { neighbor ->
            async {
                val resolved = qualityResolver.resolveStream(neighbor, settings)
                resolvePlayableUrisAction(context, neighbor, resolved.url, savedTrackDao, streamDataSource)
            }
        }.awaitAll()
    }
}

internal fun CoroutineScope.replenishQueueAction(
    currentTrack: WorshipTrack,
    currentQueue: List<WorshipTrack>,
    streamDataSource: WorshipStreamDataSource,
    onAppended: (List<WorshipTrack>) -> Unit
): Job = launch(Dispatchers.IO) {
    val existingIds = currentQueue.map { it.id }.toSet()
    val existingTitles = currentQueue.map { SmartQueueBuilder.cleanBaseTitleKey(it.title) }.filter { it.isNotBlank() }.toSet()
    val lookupUrl = currentTrack.streamUrl.ifBlank { StreamUrlCache.watchUrlFromTrackId(currentTrack.id) }
    val related = if (lookupUrl.isBlank()) emptyList() else runCatching {
        streamDataSource.getRelatedWorshipTracks(lookupUrl, currentTrack.genre)
    }.getOrDefault(emptyList())
    val artistMore = if (related.size < 15 && currentTrack.artist.isNotBlank()) {
        runCatching {
            streamDataSource.searchWorshipTracks("${currentTrack.artist} worship", currentTrack.genre, limit = 15)
        }.getOrDefault(emptyList())
    } else emptyList()
    val additions = SmartQueueBuilder.buildUpNextQueue(
        seedTrack = currentTrack,
        poolTracks = artistMore,
        relatedTracks = related,
        recentlyPlayedIds = existingIds
    )
        .filter { !it.isLocal && !it.isLiveRadio && it.id !in existingIds }
        .filter { SmartQueueBuilder.cleanBaseTitleKey(it.title) !in existingTitles }
        .take(15)
    if (additions.isNotEmpty()) {
        withContext(Dispatchers.Main.immediate) { onAppended(additions) }
    }
}
