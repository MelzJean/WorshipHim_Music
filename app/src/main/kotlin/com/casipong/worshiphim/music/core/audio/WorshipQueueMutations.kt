package com.casipong.worshiphim.music.core.audio

import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

/**
 * Pure queue-mutation helpers for inserting "Play Next" or appending "Add to Queue" tracks.
 */
internal object WorshipQueueMutations {

    fun insertPlayNext(
        currentQueue: List<WorshipTrack>,
        currentTrack: WorshipTrack?,
        track: WorshipTrack
    ): List<WorshipTrack> {
        if (currentQueue.isEmpty()) {
            return listOfNotNull(currentTrack, track).distinctBy { it.id }
        }
        val activeIndex = currentTrack?.let { active ->
            currentQueue.indexOfFirst { it.id == active.id }
        }?.takeIf { it >= 0 } ?: 0

        val filtered = currentQueue.filterIndexed { index, item ->
            index == activeIndex || item.id != track.id
        }
        val adjustedActiveIndex = currentTrack?.let { active ->
            filtered.indexOfFirst { it.id == active.id }
        }?.takeIf { it >= 0 } ?: 0

        val insertAt = (adjustedActiveIndex + 1).coerceAtMost(filtered.size)
        return buildList(filtered.size + 1) {
            addAll(filtered.subList(0, insertAt))
            if (filtered.getOrNull(adjustedActiveIndex)?.id != track.id) {
                add(track)
            }
            addAll(filtered.subList(insertAt, filtered.size))
        }
    }

    fun appendToQueue(
        currentQueue: List<WorshipTrack>,
        currentTrack: WorshipTrack?,
        track: WorshipTrack
    ): List<WorshipTrack> {
        if (currentQueue.isEmpty()) {
            return listOfNotNull(currentTrack, track).distinctBy { it.id }
        }
        if (currentQueue.any { it.id == track.id }) {
            return currentQueue
        }
        return currentQueue + track
    }

    fun withReorderedUpcoming(
        currentTrack: WorshipTrack?,
        reorderedUpcoming: List<WorshipTrack>
    ): List<WorshipTrack> {
        val active = currentTrack
        val upcoming = if (active == null) reorderedUpcoming else reorderedUpcoming.filter { it.id != active.id }
        return listOfNotNull(active) + upcoming
    }

    fun buildContinuedSetQueue(
        setTracks: List<WorshipTrack>,
        fallbackPool: List<WorshipTrack>,
        offlineTracks: List<WorshipTrack>,
        isOffline: Boolean,
        isOfflinePlayable: (WorshipTrack) -> Boolean
    ): List<WorshipTrack> {
        if (setTracks.isEmpty()) return emptyList()
        val setIds = setTracks.map { it.id }.toSet()
        val rawPool = if (isOffline) (fallbackPool + offlineTracks).filter(isOfflinePlayable) else fallbackPool
        val pool = rawPool.filter { it.id !in setIds }
        val initialTail = if (pool.isEmpty()) emptyList() else {
            SmartQueueBuilder.buildUpNextQueue(setTracks.last(), pool, emptyList(), setIds)
        }
        return (setTracks + initialTail).distinctBy { it.id }
    }

    fun resolveSteppedTrack(
        list: List<WorshipTrack>,
        currentIndex: Int,
        delta: Int,
        shuffleEnabled: Boolean,
        playedIds: Set<String>,
        isOffline: Boolean,
        isOfflinePlayable: (WorshipTrack) -> Boolean
    ): WorshipTrack {
        val currentId = list.getOrNull(currentIndex)?.id
        if (delta > 0 && shuffleEnabled && list.size > 1) {
            val basePool = if (isOffline) list.filter(isOfflinePlayable).ifEmpty { list } else list
            val candidates = basePool.filter { it.id != currentId }
            val unplayed = candidates.filter { it.id !in playedIds }
            val picked = (unplayed.ifEmpty { candidates }).randomOrNull()
            if (picked != null) return picked
        }
        return if (isOffline) {
            (1..list.size)
                .map { step -> list[(currentIndex + delta * step + list.size * 2) % list.size] }
                .firstOrNull(isOfflinePlayable)
                ?: list[(currentIndex + delta + list.size) % list.size]
        } else {
            list[(currentIndex + delta + list.size) % list.size]
        }
    }
}
