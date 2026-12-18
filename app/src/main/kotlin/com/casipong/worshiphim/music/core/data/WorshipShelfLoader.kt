package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

internal data class ShelfSeed(
    val id: String,
    val title: String,
    val query: String,
    val genre: HomeGenre
)

internal object WorshipShelfLoader {

    private const val MIN_TRACKS_PER_SHELF = 3
    private const val TRACKS_PER_SHELF = 12

    suspend fun buildPersonalizedSeeds(
        savedTrackDao: SavedTrackDao,
        playbackHistoryDao: PlaybackHistoryDao,
        tagalogOnly: Boolean = true
    ): List<ShelfSeed> {
        val recent = runCatching { savedTrackDao.getRecentlyPlayed(5) }.getOrDefault(emptyList())
        val history = runCatching { playbackHistoryDao.getRecentHistory(5) }.getOrDefault(emptyList())
        val liked = runCatching { savedTrackDao.getFavoriteTracks(3) }.getOrDefault(emptyList())

        val seeds = linkedMapOf<String, ShelfSeed>()
        fun addArtistSeed(titlePrefix: String, artist: String, genre: HomeGenre) {
            val clean = artist.trim()
            if (clean.isBlank() || clean.equals("Worship Artist", ignoreCase = true)) return
            if (tagalogOnly && !WorshipPreferenceStore.isTagalogText(clean)) return
            val key = clean.lowercase()
            if (!seeds.containsKey(key)) {
                val query = if (tagalogOnly) "$clean Tagalog worship" else "$clean worship"
                seeds[key] = ShelfSeed(
                    id = "personal-${key.hashCode()}",
                    title = "$titlePrefix $clean",
                    query = query,
                    genre = genre
                )
            }
        }

        recent.firstOrNull()?.let { t ->
            val g = runCatching { HomeGenre.valueOf(t.genreName) }.getOrDefault(HomeGenre.FOR_YOU)
            addArtistSeed("More from", t.artist, g)
        }
        history.firstOrNull()?.let { h ->
            addArtistSeed("Inspired by", h.artist, HomeGenre.FOR_YOU)
        }
        liked.firstOrNull()?.let { f ->
            addArtistSeed("Because you liked", f.artist, HomeGenre.FOR_YOU)
        }
        return seeds.values.toList()
    }

    suspend fun loadMinimumShelves(
        streamDataSource: WorshipStreamDataSource,
        personalizedSeeds: List<ShelfSeed>,
        templates: List<WorshipShelfTemplate>,
        initialCursor: Int,
        existingIds: MutableSet<String>,
        sessionSeed: Long,
        minShelves: Int = 6,
        onBatchLoaded: (List<WorshipShelf>) -> Unit
    ): Int {
        if (templates.isEmpty()) return initialCursor
        var cursor = initialCursor
        var templatesChecked = 0
        val collected = mutableListOf<WorshipShelf>()
        val usedTitles = mutableSetOf<String>()

        // First parallel wave: personalized seeds + enough templates to reach >= 6 queries
        val firstBatch = mutableListOf<ShelfSeed>()
        personalizedSeeds.take(2).forEach { seed ->
            if (usedTitles.add(seed.title.lowercase())) firstBatch += seed
        }
        while (firstBatch.size < minShelves && templatesChecked < templates.size) {
            val template = templates[cursor % templates.size]
            cursor++
            templatesChecked++
            if (usedTitles.add(template.title.lowercase())) {
                firstBatch += ShelfSeed("shelf-${template.id}-$sessionSeed-$cursor", template.title, template.query, template.genre)
            }
        }

        val initialResults = fetchShelfBatch(streamDataSource, firstBatch, existingIds, loadMore = false) { shelf ->
            onBatchLoaded(listOf(shelf))
        }
        if (initialResults.isNotEmpty()) {
            collected += initialResults
        }

        // Top up from remaining templates if any shelf had < 3 tracks
        while (collected.size < minShelves && templatesChecked < templates.size) {
            val needed = (minShelves - collected.size).coerceIn(1, 4)
            val nextBatch = mutableListOf<ShelfSeed>()
            while (nextBatch.size < needed && templatesChecked < templates.size) {
                val template = templates[cursor % templates.size]
                cursor++
                templatesChecked++
                if (usedTitles.add(template.title.lowercase())) {
                    nextBatch += ShelfSeed("shelf-${template.id}-$sessionSeed-$cursor", template.title, template.query, template.genre)
                }
            }
            if (nextBatch.isEmpty()) break
            val extra = fetchShelfBatch(streamDataSource, nextBatch, existingIds, loadMore = false) { shelf ->
                onBatchLoaded(listOf(shelf))
            }
            if (extra.isNotEmpty()) {
                collected += extra
            }
        }

        return cursor
    }

    suspend fun fetchTemplateBatch(
        streamDataSource: WorshipStreamDataSource,
        templates: List<WorshipShelfTemplate>,
        startCursor: Int,
        batchSize: Int,
        existingIds: MutableSet<String>,
        sessionSeed: Long,
        onShelfReady: (suspend (WorshipShelf) -> Unit)? = null
    ): Pair<List<WorshipShelf>, Int> {
        if (templates.isEmpty()) return emptyList<WorshipShelf>() to startCursor
        var cursor = startCursor
        val loopCount = cursor / templates.size
        val paginate = loopCount > 0 || Random(sessionSeed + cursor).nextBoolean()
        val suffixes = listOf("live" to "Live", "acoustic" to "Acoustic", "session" to "Sessions", "chords" to "Praise")
        val batch = (0 until batchSize).map {
            val template = templates[cursor % templates.size]
            val cycle = cursor / templates.size
            cursor++
            if (cycle > 0) {
                val suffix = suffixes[(cycle - 1) % suffixes.size]
                ShelfSeed("shelf-${template.id}-$sessionSeed-$cursor", "${template.title} • ${suffix.second}", "${template.query} ${suffix.first}", template.genre)
            } else {
                ShelfSeed("shelf-${template.id}-$sessionSeed-$cursor", template.title, template.query, template.genre)
            }
        }
        val shelves = fetchShelfBatch(streamDataSource, batch, existingIds, loadMore = paginate, onShelfReady = onShelfReady)
        return shelves to cursor
    }

    private suspend fun fetchShelfBatch(
        streamDataSource: WorshipStreamDataSource,
        seeds: List<ShelfSeed>,
        existingIds: MutableSet<String>,
        loadMore: Boolean,
        onShelfReady: (suspend (WorshipShelf) -> Unit)? = null
    ): List<WorshipShelf> {
        val mutex = Mutex()
        val results = mutableListOf<WorshipShelf>()
        coroutineScope {
            seeds.forEach { seed ->
                launch {
                    val tracks = runCatching {
                        streamDataSource.searchWorshipTracks(seed.query, seed.genre, TRACKS_PER_SHELF, loadMore = loadMore)
                    }.getOrDefault(emptyList())
                    val shelf = mutex.withLock {
                        val unique = tracks.filter { existingIds.add(it.id) }.take(TRACKS_PER_SHELF)
                        if (unique.size < MIN_TRACKS_PER_SHELF) null
                        else WorshipShelf(seed.id, seed.title, seed.genre, unique).also { results += it }
                    }
                    if (shelf != null) onShelfReady?.invoke(shelf)
                }
            }
        }
        return results.toList()
    }
}
