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
}
