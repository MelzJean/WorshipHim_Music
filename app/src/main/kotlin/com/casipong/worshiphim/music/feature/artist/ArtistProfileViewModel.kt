package com.casipong.worshiphim.music.feature.artist

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.domain.model.ArtistAlbumItem
import com.casipong.worshiphim.music.core.domain.model.ArtistProfileData
import com.casipong.worshiphim.music.core.domain.model.ArtistSongItem
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ArtistSongSort(val label: String) {
    LATEST("Latest"),
    A_Z("A–Z")
}

@Immutable
data class ArtistProfileUiState(
    val profile: ArtistProfileData,
    val allUploadedSongs: List<WorshipTrack> = emptyList(),
    val sortOption: ArtistSongSort = ArtistSongSort.LATEST,
    val isLoading: Boolean = true
)

class ArtistProfileViewModel(
    private val ministry: WorshipMinistry,
    private val streamDataSource: WorshipStreamDataSource,
    private val catalogRepository: WorshipCatalogRepository
) : ViewModel() {

    private val baseProfile = ArtistCatalogData.profileForMinistry(ministry)
    private val _uiState = MutableStateFlow(
        ArtistProfileUiState(profile = baseProfile, isLoading = true)
    )
    val uiState: StateFlow<ArtistProfileUiState> = _uiState.asStateFlow()

    private var rawUploadedSongs: List<WorshipTrack> = emptyList()

    init {
        loadArtistCatalog()
    }

    fun setSortOption(option: ArtistSongSort) {
        _uiState.update { state ->
            state.copy(
                sortOption = option,
                allUploadedSongs = sortSongs(rawUploadedSongs, option)
            )
        }
    }

    private fun loadArtistCatalog() {
        val localMatches = (catalogRepository.onlineTracks.value + catalogRepository.localTracks.value)
            .filter { !it.isLiveRadio && matchesArtist(it, ministry.name) }
            .distinctBy { it.id }
        if (localMatches.isNotEmpty()) {
            applyTracks(localMatches, stillLoading = true)
        }

        viewModelScope.launch {
            val remote = withContext(Dispatchers.IO) {
                val cleanName = ministry.name.trim()
                if (cleanName.isBlank()) return@withContext emptyList()
                runCatching {
                    streamDataSource.searchWorshipTracks(
                        query = cleanName,
                        genre = HomeGenre.FOR_YOU,
                        limit = 25
                    )
                }.getOrDefault(emptyList())
            }.filter { !it.isLiveRadio }

            val combined = (remote + localMatches).distinctBy { it.id }
            val matched = combined.filter { matchesArtist(it, ministry.name) }
            val merged = matched.ifEmpty { combined }

            applyTracks(merged, stillLoading = false)
        }
    }

    private fun applyTracks(tracks: List<WorshipTrack>, stillLoading: Boolean) {
        rawUploadedSongs = tracks
        val popular = tracks.take(4).mapIndexed { idx, track ->
            val dur = formatTrackDuration(track.durationMs)
            ArtistSongItem(
                rank = idx + 1,
                track = track,
                streamsLabel = "${track.genre.label} • $dur"
            )
        }
        val albums = tracks.drop(4).take(6).map { track ->
            ArtistAlbumItem(
                id = "artist-alb-${track.id}",
                title = track.title,
                yearAndType = "${track.releaseYear ?: 2025} • ${track.genre.label}",
                artworkUrl = track.artworkUrl,
                accentHue = track.accentHue
            )
        }
        val resolvedHero = baseProfile.heroImageUrl.ifBlank {
            tracks.firstOrNull { it.artworkUrl.isNotBlank() }?.artworkUrl.orEmpty()
        }
        val updatedProfile = baseProfile.copy(
            monthlyListeners = if (tracks.isNotEmpty()) {
                "${tracks.size} uploaded songs • Worship Ministry"
            } else {
                "Worship Ministry"
            },
            heroImageUrl = resolvedHero,
            popularSongs = popular,
            albums = albums
        )
        _uiState.update { state ->
            state.copy(
                profile = updatedProfile,
                allUploadedSongs = sortSongs(tracks, state.sortOption),
                isLoading = stillLoading
            )
        }
    }

    fun buildArtistQueue(selected: WorshipTrack, shuffled: Boolean = false): List<WorshipTrack> {
        val state = _uiState.value
        val allSongs = (state.profile.popularSongs.map { it.track } + state.allUploadedSongs)
            .distinctBy { it.id }
            .ifEmpty { listOf(selected) }
        return if (shuffled) {
            listOf(selected) + allSongs.filterNot { it.id == selected.id }.shuffled()
        } else {
            allSongs
        }
    }

    private fun sortSongs(tracks: List<WorshipTrack>, option: ArtistSongSort): List<WorshipTrack> =
        when (option) {
            ArtistSongSort.LATEST -> tracks.sortedByDescending { it.releaseYear ?: 0 }
            ArtistSongSort.A_Z -> tracks.sortedBy { it.title.lowercase() }
        }

    private fun matchesArtist(track: WorshipTrack, artistName: String): Boolean {
        val target = artistName.trim().lowercase()
        if (target.isBlank()) return false
        val hay = "${track.artist} ${track.title}".lowercase()
        return target in hay || track.artist.trim().lowercase() in target
    }

    private fun formatTrackDuration(ms: Long): String {
        if (ms <= 0L) return "Worship"
        val sec = ms / 1000L
        return "%d:%02d".format(sec / 60L, sec % 60L)
    }

    companion object {
        fun factory(
            ministry: WorshipMinistry,
            streamDataSource: WorshipStreamDataSource,
            catalogRepository: WorshipCatalogRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ArtistProfileViewModel(ministry, streamDataSource, catalogRepository) as T
        }
    }
}
