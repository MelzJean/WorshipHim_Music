package com.casipong.worshiphim.music.core.data

import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.JamendoDataSource
import com.casipong.worshiphim.music.core.network.RadioBrowserDataSource
import com.casipong.worshiphim.music.feature.home.HomeCatalogData
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WorshipCatalogRepository(
    private val radioBrowser: RadioBrowserDataSource,
    private val jamendo: JamendoDataSource,
    private val localScanner: LocalAudioScanner
) {
    private val _liveRadio = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val liveRadio: StateFlow<List<WorshipTrack>> = _liveRadio.asStateFlow()

    private val _onlineTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val onlineTracks: StateFlow<List<WorshipTrack>> = _onlineTracks.asStateFlow()

    private val _localTracks = MutableStateFlow<List<WorshipTrack>>(emptyList())
    val localTracks: StateFlow<List<WorshipTrack>> = _localTracks.asStateFlow()

    suspend fun refreshCatalog() = coroutineScope {
        val radioJob = async { radioBrowser.fetchLiveStations() }
        val jamendoJob = async { jamendo.fetchChristianTracks() }
        val localJob = async { localScanner.scanDeviceAudio() }

        val radio = radioJob.await()
        val tracks = jamendoJob.await()
        val local = localJob.await()

        if (radio.isNotEmpty()) _liveRadio.value = radio
        if (tracks.isNotEmpty()) _onlineTracks.value = tracks
        if (local.isNotEmpty()) _localTracks.value = local
    }

    fun getHomeFeed(selectedGenre: HomeGenre): HomeFeedContent {
        val base = HomeCatalogData.feedForGenre(selectedGenre)
        val radio = _liveRadio.value
        val online = _onlineTracks.value
        val local = _localTracks.value

        fun playable(list: List<WorshipTrack>) = list.filter { it.streamUrl.isNotBlank() || it.isLocal }
        fun filterGenre(list: List<WorshipTrack>): List<WorshipTrack> =
            if (selectedGenre == HomeGenre.FOR_YOU) list
            else list.filter { it.genre == selectedGenre }.ifEmpty { list }

        val filteredOnline = playable(filterGenre(online))
        val filteredRadio = playable(filterGenre(radio))
        val hymnsFromOnline = playable(online + local).filter {
            it.genre == HomeGenre.HYMNS || it.genre == HomeGenre.ACOUSTIC
        }

        val spotlight = filteredOnline.firstOrNull() ?: filteredRadio.firstOrNull() ?: base.spotlight
        val quickPicks = filteredOnline.drop(1).take(4).ifEmpty { base.quickPicks.filter { it.streamUrl.isNotBlank() } }.take(4)
        val trending = filteredOnline.ifEmpty { base.trending.filter { it.streamUrl.isNotBlank() } }.distinctBy { it.id }
        val devotional = hymnsFromOnline.ifEmpty { base.devotionalHymns.filter { it.streamUrl.isNotBlank() } }.distinctBy { it.id }

        return HomeFeedContent(
            spotlight = spotlight,
            quickPicks = quickPicks,
            trending = trending,
            devotionalHymns = devotional,
            liveRadio = filteredRadio.ifEmpty { radio }
        )
    }

    suspend fun searchTracks(query: String, genre: HomeGenre? = null): List<WorshipTrack> {
        if (_liveRadio.value.isEmpty() && _onlineTracks.value.isEmpty()) {
            refreshCatalog()
        }
        val q = query.trim()
        val real = (_onlineTracks.value + _liveRadio.value + _localTracks.value)
            .filter { it.streamUrl.isNotBlank() || it.isLocal }
        val pool = (real + HomeCatalogData.allTracks).distinctBy { it.id }
        return pool.filter { track ->
            val matchesGenre = genre == null || genre == HomeGenre.FOR_YOU || track.genre == genre
            val matchesQuery = q.isBlank() ||
                track.title.contains(q, ignoreCase = true) ||
                track.artist.contains(q, ignoreCase = true) ||
                track.subtitle.contains(q, ignoreCase = true)
            matchesGenre && matchesQuery
        }
    }
}
