package com.casipong.worshiphim.music.feature.artist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.playlist.PlaylistCatalogData
import kotlinx.coroutines.launch

@Composable
fun ArtistProfileScreen(
    ministry: WorshipMinistry,
    activeTrackId: String,
    onSelectTrack: (WorshipTrack) -> Unit,
    onAlbumClick: (PlaylistDetailData) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val artistViewModel: ArtistProfileViewModel? = if (appContainer != null) {
        viewModel(
            key = "artist-${ministry.id}-${ministry.name}",
            factory = ArtistProfileViewModel.factory(
                ministry = ministry,
                streamDataSource = appContainer.worshipStreamDataSource,
                catalogRepository = appContainer.catalogRepository
            )
        )
    } else null
    val uiState by artistViewModel?.uiState?.collectAsState()
        ?: remember { mutableStateOf(ArtistProfileUiState(ArtistCatalogData.profileForMinistry(ministry), isLoading = false)) }
    val profile = uiState.profile
    val scope = rememberCoroutineScope()
    val ministryKey = remember(ministry.id, profile.name) {
        profile.name.trim().lowercase().ifBlank { ministry.id }
    }
    val followedMinistries = appContainer?.settingsRepository?.followedMinistriesFlow
        ?.collectAsState(initial = emptySet())?.value ?: emptySet()
    val isFollowing = ministryKey in followedMinistries
    val playArtistTrack: (WorshipTrack, Boolean, Boolean) -> Unit = { selected, shuffled, toggleIfActive ->
        val controller = appContainer?.audioController
        if (controller != null) {
            if (toggleIfActive && activeTrackId == selected.id && !shuffled) controller.playPause()
            else {
                val artistQueue = artistViewModel?.buildArtistQueue(selected, shuffled) ?: listOf(selected)
                controller.loadQueue(queue = artistQueue, startTrack = selected, autoPlay = true)
            }
        } else onSelectTrack(selected)
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "artist-hero") {
                ArtistProfileHero(
                    profile = profile,
                    onBackClick = onDismiss,
                    onMoreClick = { shareMinistryProfile(context, profile.name) }
                )
            }

            item(key = "artist-actions") {
                ArtistActionRow(
                    isFollowing = isFollowing,
                    onToggleFollow = {
                        scope.launch {
                            appContainer?.settingsRepository?.toggleFollowMinistry(ministryKey)
                        }
                    },
                    onShuffleClick = {
                        uiState.allUploadedSongs.randomOrNull()?.let { playArtistTrack(it, true, false) }
                    },
                    onPlayAllClick = {
                        (profile.popularSongs.firstOrNull()?.track ?: uiState.allUploadedSongs.firstOrNull())
                            ?.let { playArtistTrack(it, false, false) }
                    }
                )
            }

            if (uiState.isLoading && uiState.allUploadedSongs.isEmpty()) {
                item(key = "artist-loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (profile.popularSongs.isNotEmpty()) {
                item(key = "popular-heading") {
                    Text(
                        text = "Popular Worship Songs",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                items(items = profile.popularSongs, key = { "pop-${it.rank}-${it.track.id}" }) { item ->
                    PopularSongRow(item = item, isActive = item.track.id == activeTrackId, onClick = { playArtistTrack(item.track, false, true) })
                }
            }

            if (profile.albums.isNotEmpty()) {
                item(key = "albums-heading") {
                    Text(
                        text = "Albums & Live Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                item(key = "albums-carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = profile.albums, key = { it.id }) { album ->
                            AlbumCarouselTile(
                                album = album,
                                onClick = {
                                    val matchingTrack = uiState.allUploadedSongs.firstOrNull {
                                        "artist-alb-${it.id}" == album.id || it.title.equals(album.title, ignoreCase = true)
                                    }
                                    val albumTracks = buildList {
                                        if (matchingTrack != null) add(matchingTrack)
                                        addAll(uiState.allUploadedSongs.filterNot { it.id == matchingTrack?.id })
                                    }
                                    onAlbumClick(PlaylistCatalogData.forAlbumTracks(album, albumTracks))
                                }
                            )
                        }
                    }
                }
            }

            if (uiState.allUploadedSongs.isNotEmpty()) {
                item(key = "all-uploads-header") {
                    AllUploadsHeaderRow(
                        count = uiState.allUploadedSongs.size,
                        selectedSort = uiState.sortOption,
                        onSortChange = { artistViewModel?.setSortOption(it) }
                    )
                }
                items(items = uiState.allUploadedSongs, key = { "all-${it.id}" }) { song ->
                    ArtistUploadedSongRow(
                        track = song,
                        isActive = song.id == activeTrackId,
                        onClick = { playArtistTrack(song, false, true) }
                    )
                }
            }
        }
    }
}
