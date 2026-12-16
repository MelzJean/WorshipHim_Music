package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.TagalogWorshipClassifier
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

data class UserWorshipProfile(
    val tagalogPlayWeight: Float,
    val foreignPlayWeight: Float,
    val foreignAffinityRatio: Float,
    val topTagalogArtists: List<String>,
    val topForeignArtists: List<String>,
    val recentSearchTerms: List<String>
)

internal class ForYouRecommendationEngine(
    private val streamDataSource: WorshipStreamDataSource,
    private val savedTrackDao: SavedTrackDao,
    private val playbackHistoryDao: PlaybackHistoryDao,
    private val preferenceStore: WorshipPreferenceStore
) {

    suspend fun buildUserProfile(): UserWorshipProfile {
        val recent = runCatching { savedTrackDao.getRecentlyPlayed(30) }.getOrDefault(emptyList())
        val favorites = runCatching { savedTrackDao.getFavoriteTracks(20) }.getOrDefault(emptyList())
        val history = runCatching { playbackHistoryDao.getRecentHistory(50) }.getOrDefault(emptyList())
        val searches = preferenceStore.recentSearchQueries(10)

        var tagalogWeight = 0f
        var foreignWeight = 0f
        val tagalogArtists = linkedMapOf<String, Float>()
        val foreignArtists = linkedMapOf<String, Float>()

        fun addSignal(title: String, artist: String, weight: Float) {
            val isTagalog = TagalogWorshipClassifier.isStrictTagalogWorship(title, artist)
            if (isTagalog) tagalogWeight += weight else foreignWeight += weight
            val cleanArtist = artist.trim()
            if (cleanArtist.isBlank() || cleanArtist.equals("Worship Artist", ignoreCase = true)) return
            val map = if (isTagalog) tagalogArtists else foreignArtists
            map[cleanArtist] = (map[cleanArtist] ?: 0f) + weight
        }

        history.forEach { entry ->
            val weight = (entry.playCount.coerceAtLeast(1) * 2f) + (entry.totalListenedMs / 60_000f)
            addSignal(entry.title, entry.artist, weight)
        }
        recent.forEach { saved ->
            val weight = 1.5f + if (saved.isFavorite) 3f else 0f
            addSignal(saved.title, saved.artist, weight)
        }
        favorites.forEach { fav ->
            if (recent.none { it.id == fav.id }) {
                addSignal(fav.title, fav.artist, 3f)
            }
        }
        searches.forEach { query ->
            if (TagalogWorshipClassifier.isStrictTagalogWorship(query, "")) tagalogWeight += 1.5f
            else foreignWeight += 1.5f
        }

        val total = (tagalogWeight + foreignWeight).coerceAtLeast(1f)
        val ratio = (foreignWeight / total).coerceIn(0f, 1f)
        return UserWorshipProfile(
            tagalogPlayWeight = tagalogWeight,
            foreignPlayWeight = foreignWeight,
            foreignAffinityRatio = ratio,
            topTagalogArtists = tagalogArtists.entries.sortedByDescending { it.value }.take(3).map { it.key },
            topForeignArtists = foreignArtists.entries.sortedByDescending { it.value }.take(3).map { it.key },
            recentSearchTerms = searches
        )
    }

    fun buildTier1Queries(profile: UserWorshipProfile, daySeed: Long): List<Pair<String, HomeGenre>> {
        val base = listOf(
            "Tagalog Christian worship 2025 2026" to HomeGenre.CONTEMPORARY,
            "Bagong Tagalog praise and worship 2026" to HomeGenre.ANTHEMS,
            "Victory Worship Tagalog songs" to HomeGenre.CONTEMPORARY,
            "Musikatha Malayang Pilipino worship" to HomeGenre.CONTEMPORARY,
            "OPM Tagalog worship 2024 2025" to HomeGenre.CONTEMPORARY
        ).shuffled(Random(daySeed)).toMutableList()

        profile.topTagalogArtists.take(2).reversed().forEach { artist ->
            base.add(0, "$artist Tagalog worship" to HomeGenre.CONTEMPORARY)
        }
        return base.distinctBy { it.first.lowercase() }.take(8)
    }

    suspend fun fetchProgressiveShelves(
        startShelfIndex: Int,
        count: Int,
        existingIds: MutableSet<String>,
        sessionSeed: Long,
        loadMore: Boolean,
        onShelfReady: (suspend (WorshipShelf) -> Unit)? = null
    ): List<WorshipShelf> {
        val profile = buildUserProfile()
        val plan = buildShelfPlan(profile, startShelfIndex, count + 2, sessionSeed)
        val mutex = Mutex()
        val results = mutableListOf<WorshipShelf>()
        coroutineScope {
            plan.forEach { seed ->
                launch {
                    val tracks = runCatching {
                        streamDataSource.searchWorshipTracks(seed.query, seed.genre, TRACKS_PER_SHELF, loadMore)
                    }.getOrDefault(emptyList())
                    val isForeign = seed.id.startsWith(FOREIGN_PREFIX)
                    val shelf = mutex.withLock {
                        if (results.size >= count) return@withLock null
                        val filtered = tracks.filter { track ->
                            val validTier = if (isForeign) {
                                TagalogWorshipClassifier.isModernRelease(track, MIN_MODERN_YEAR)
                            } else {
                                TagalogWorshipClassifier.isModernStrictTagalog(track, MIN_MODERN_YEAR)
                            }
                            validTier && existingIds.add(track.id)
                        }.take(TRACKS_PER_SHELF)
                        if (filtered.size < MIN_TRACKS_PER_SHELF) null
                        else WorshipShelf(seed.id, seed.title, seed.genre, filtered).also { results += it }
                    }
                    if (shelf != null) onShelfReady?.invoke(shelf)
                }
            }
        }
        return results.toList()
    }

    internal fun buildShelfPlan(
        profile: UserWorshipProfile,
        startIndex: Int,
        count: Int,
        sessionSeed: Long
    ): List<ShelfSeed> {
        val tagalogPool = buildTagalogShelfSeeds(profile, sessionSeed)
        val foreignPool = buildForeignShelfSeeds(profile, sessionSeed)
        var tCursor = startIndex
        var fCursor = 0
        val usedTitles = mutableSetOf<String>()

        return (0 until count).map { offset ->
            val shelfIndex = startIndex + offset
            val useForeign = shouldUseForeignShelf(shelfIndex, profile.foreignAffinityRatio)
            val pool = if (useForeign) foreignPool else tagalogPool
            var picked = pool[(if (useForeign) fCursor++ else tCursor++) % pool.size]
            var guard = 0
            while (!usedTitles.add(picked.title.lowercase()) && guard < pool.size) {
                picked = pool[(if (useForeign) fCursor++ else tCursor++) % pool.size]
                guard++
            }
            picked.copy(id = "${picked.id}-$sessionSeed-$shelfIndex")
        }
    }

    private fun shouldUseForeignShelf(shelfIndex: Int, ratio: Float): Boolean {
        if (shelfIndex < 2) return false // Tier 1: Shelves 1 & 2 strictly modern Tagalog
        val tier2Offset = shelfIndex - 2
        return when {
            ratio < 0.15f -> tier2Offset >= 2 && (tier2Offset - 2) % 3 == 0 // Shelf 5+
            ratio <= 0.45f -> tier2Offset % 3 == 2 // Alternate 2 Tagalog : 1 Foreign
            else -> tier2Offset % 2 == 1 // Alternate 1 Tagalog : 1 Foreign
        }
    }

    private fun buildTagalogShelfSeeds(profile: UserWorshipProfile, seed: Long): List<ShelfSeed> {
        val personal = profile.topTagalogArtists.mapIndexed { idx, artist ->
            ShelfSeed("tagalog-artist-$idx", "More from $artist", "$artist Tagalog worship", HomeGenre.CONTEMPORARY)
        }
        val defaults = listOf(
            ShelfSeed("tagalog-modern", "Modern Tagalog Worship", "Tagalog Christian worship 2025 2026", HomeGenre.CONTEMPORARY),
            ShelfSeed("tagalog-bagong", "Bagong Papuri & Pagsamba", "Bagong Tagalog praise and worship 2026", HomeGenre.ANTHEMS),
            ShelfSeed("tagalog-victory", "Victory Worship Tagalog", "Victory Worship Tagalog songs", HomeGenre.CONTEMPORARY),
            ShelfSeed("tagalog-musikatha", "Musikatha & Malayang Pilipino", "Musikatha Malayang Pilipino worship", HomeGenre.CONTEMPORARY),
            ShelfSeed("tagalog-faithmusic", "Faithmusic Manila", "Faithmusic Manila Tagalog worship", HomeGenre.CONTEMPORARY),
            ShelfSeed("tagalog-acoustic", "Tagalog Acoustic Worship", "Tagalog acoustic worship 2024 2025", HomeGenre.ACOUSTIC),
            ShelfSeed("tagalog-overflow", "Overflow TV & His Life", "Overflow TV His Life Tagalog worship", HomeGenre.CONTEMPORARY)
        ).shuffled(Random(seed))
        return (personal + defaults).distinctBy { it.title.lowercase() }
    }

    private fun buildForeignShelfSeeds(profile: UserWorshipProfile, seed: Long): List<ShelfSeed> {
        val personal = profile.topForeignArtists.mapIndexed { idx, artist ->
            ShelfSeed("${FOREIGN_PREFIX}artist-$idx", "Inspired by $artist", "$artist worship 2025 2026", HomeGenre.CONTEMPORARY)
        }
        val searchSeeds = profile.recentSearchTerms
            .filter { !TagalogWorshipClassifier.isStrictTagalogWorship(it, "") }
            .take(2)
            .mapIndexed { idx, term ->
                ShelfSeed("${FOREIGN_PREFIX}search-$idx", "Because you searched $term", "$term worship 2025 2026", HomeGenre.CONTEMPORARY)
            }
        val defaults = listOf(
            ShelfSeed("${FOREIGN_PREFIX}new", "New International Worship", "New Christian worship songs 2025 2026", HomeGenre.CONTEMPORARY),
            ShelfSeed("${FOREIGN_PREFIX}global", "Global Praise Anthems", "Modern Christian praise worship 2025 2026", HomeGenre.ANTHEMS),
            ShelfSeed("${FOREIGN_PREFIX}acoustic", "International Acoustic Worship", "Modern acoustic worship 2025 2026", HomeGenre.ACOUSTIC)
        ).shuffled(Random(seed))
        return (personal + searchSeeds + defaults).distinctBy { it.title.lowercase() }
    }

    companion object {
        internal const val FOREIGN_PREFIX = "foreign-"
        private const val MIN_MODERN_YEAR = 2024
        private const val MIN_TRACKS_PER_SHELF = 3
        private const val TRACKS_PER_SHELF = 12
    }
}
