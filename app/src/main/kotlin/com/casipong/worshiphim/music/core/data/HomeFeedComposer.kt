package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.data.local.PlaybackHistoryDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipShelf
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.TagalogWorshipClassifier
import com.casipong.worshiphim.music.core.network.WorshipSearchFilter
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Pure feed-assembly helper shared by live UI state and silent background cache refreshes. */
internal object HomeFeedComposer {

    fun compose(
        selectedGenre: HomeGenre,
        online: List<WorshipTrack>,
        local: List<WorshipTrack>,
        genreShelves: List<WorshipShelf>,
        fallback: HomeFeedContent,
        hasCachedFallback: Boolean,
        sessionSeed: Long,
        rerollCount: Long,
        pinnedSpotlightId: String?,
        avoidSpotlightId: String?,
        preferenceStore: WorshipPreferenceStore
    ): Pair<HomeFeedContent, String?> {
        if (online.isEmpty() && genreShelves.isEmpty() && (local.isEmpty() || hasCachedFallback)) {
            val cleanFallback = HomeFeedContent(
                spotlight = fallback.spotlight?.takeIf { it.hasCoverPhoto },
                quickPicks = fallback.quickPicks.filter { it.hasCoverPhoto },
                trending = fallback.trending.filter { it.hasCoverPhoto },
                devotionalHymns = fallback.devotionalHymns.filter { it.hasCoverPhoto },
                extraShelves = fallback.extraShelves.mapNotNull { s ->
                    val t = s.tracks.filter { it.hasCoverPhoto }
                    if (t.size < 3) null else s.copy(tracks = t)
                }
            )
            return cleanFallback to (pinnedSpotlightId ?: cleanFallback.spotlight?.id)
        }
        fun playable(list: List<WorshipTrack>) = list.filter {
            it.hasCoverPhoto &&
                (it.streamUrl.isNotBlank() || it.isLocal) &&
                !WorshipSearchFilter.isChristmasTrack(it.title, it.artist)
        }
        fun filterGenre(list: List<WorshipTrack>): List<WorshipTrack> =
            if (selectedGenre == HomeGenre.FOR_YOU) {
                val tagalog = list.filter { TagalogWorshipClassifier.isStrictTagalogWorship(it.title, it.artist) }
                (if (tagalog.size >= 12) tagalog else list)
                    .sortedByDescending { preferenceStore.scoreTrack(it) }
            } else {
                list.filter { it.genre == selectedGenre }.ifEmpty { list }
            }

        val filteredOnline = playable(filterGenre(online))
        val filteredLocal = playable(local)
        val combined = (filteredOnline + filteredLocal).distinctBy { it.id }
        val usedIds = mutableSetOf<String>()
        val rng = Random(sessionSeed + rerollCount + selectedGenre.ordinal)
        val rankedPool = (filteredOnline.take(16) + filteredLocal.take(6)).distinctBy { it.id }
            .sortedByDescending { preferenceStore.scoreTrack(it) }
            .take(10)
        val pinned = pinnedSpotlightId?.let { id -> rankedPool.firstOrNull { it.id == id } }
        val spotlightPool = rankedPool.filter { it.id != avoidSpotlightId }.ifEmpty { rankedPool }
        var nextSpotlightId = pinnedSpotlightId
        val spotlight = (pinned ?: spotlightPool.shuffled(rng).firstOrNull())?.also {
            usedIds.add(it.id)
            nextSpotlightId = it.id
        }
        val quickPicks = combined.filter { it.id !in usedIds }.shuffled(rng)
            .filter { usedIds.add(it.id) }.take(8)
        val trending = filteredOnline.filter { usedIds.add(it.id) }
            .ifEmpty { combined.filter { usedIds.add(it.id) } }.take(16)
        val devotional = playable(online + local).filter {
            (it.genre == HomeGenre.HYMNS || it.genre == HomeGenre.ACOUSTIC) &&
                usedIds.add(it.id)
        }.ifEmpty { filteredLocal.filter { usedIds.add(it.id) } }.take(16)
        val shelves = genreShelves.mapNotNull { shelf ->
            val uniqueTracks = shelf.tracks.filter { track ->
                track.hasCoverPhoto &&
                    !WorshipSearchFilter.isChristmasTrack(track.title, track.artist) &&
                    usedIds.add(track.id)
            }.take(16)
            if (uniqueTracks.size < 3) null else shelf.copy(tracks = uniqueTracks)
        }
        val feed = HomeFeedContent(
            spotlight = spotlight ?: fallback.spotlight?.takeIf { it.hasCoverPhoto },
            quickPicks = quickPicks.ifEmpty { fallback.quickPicks.filter { it.hasCoverPhoto } },
            trending = trending.ifEmpty { fallback.trending.filter { it.hasCoverPhoto } },
            devotionalHymns = devotional.ifEmpty { fallback.devotionalHymns.filter { it.hasCoverPhoto } },
            extraShelves = shelves.ifEmpty { fallback.extraShelves }
        )
        return feed to nextSpotlightId
    }

    /** Fetches a fresh feed snapshot off-thread without mutating live repository StateFlows. */
    suspend fun fetchSilentSnapshot(
        genre: HomeGenre,
        dailySeed: Long,
        sessionSeed: Long,
        rerollCount: Long,
        lastSpotlightId: String?,
        cachedFallback: HomeFeedContent?,
        streamDataSource: WorshipStreamDataSource,
        localScanner: LocalAudioScanner,
        forYouEngine: ForYouRecommendationEngine,
        savedTrackDao: SavedTrackDao,
        playbackHistoryDao: PlaybackHistoryDao,
        preferenceStore: WorshipPreferenceStore
    ): HomeFeedContent? {
        var fetchedOnline: List<WorshipTrack> = emptyList()
        var fetchedLocal: List<WorshipTrack> = emptyList()
        val fetchedShelves = mutableListOf<WorshipShelf>()
        coroutineScope {
            launch { fetchedLocal = runCatching { localScanner.scanDeviceAudio() }.getOrDefault(emptyList()) }
            launch {
                val customQueries = if (genre == HomeGenre.FOR_YOU) {
                    forYouEngine.buildTier1Queries(forYouEngine.buildUserProfile(), dailySeed)
                } else null
                val tracks = runCatching { streamDataSource.getFeaturedWorshipTracks(genre, customQueries) }.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) {
                    fetchedOnline = tracks.shuffled(Random(dailySeed + genre.ordinal)).distinctBy { it.id }
                }
            }
            launch {
                val existingIds = mutableSetOf<String>()
                if (genre == HomeGenre.FOR_YOU) {
                    forYouEngine.fetchProgressiveShelves(0, 6, existingIds, dailySeed, loadMore = false) { shelf ->
                        fetchedShelves.add(shelf)
                    }
                } else {
                    val seeds = WorshipShelfLoader.buildPersonalizedSeeds(savedTrackDao, playbackHistoryDao, tagalogOnly = false)
                    val templates = WorshipShelfTemplates.shuffled(dailySeed + genre.ordinal)
                    WorshipShelfLoader.loadMinimumShelves(streamDataSource, seeds, templates, 0, existingIds, dailySeed, 6) { batch ->
                        fetchedShelves.addAll(batch)
                    }
                }
            }
        }
        if (fetchedOnline.isEmpty() && fetchedShelves.isEmpty()) return null
        val fallback = cachedFallback ?: BundledWorshipSeed.feedForGenre(genre, sessionSeed)
        return compose(
            selectedGenre = genre,
            online = fetchedOnline,
            local = fetchedLocal,
            genreShelves = fetchedShelves.distinctBy { it.title },
            fallback = fallback,
            hasCachedFallback = cachedFallback != null,
            sessionSeed = sessionSeed,
            rerollCount = rerollCount,
            pinnedSpotlightId = null,
            avoidSpotlightId = lastSpotlightId,
            preferenceStore = preferenceStore
        ).first
    }
}
