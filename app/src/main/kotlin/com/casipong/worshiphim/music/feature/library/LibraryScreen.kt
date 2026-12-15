package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.LibraryFilter
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun LibraryScreen(
    onOpenPlaylist: (LibraryCollectionItem) -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocalAudio: () -> Unit,
    onOpenRecap: () -> Unit,
    onOpenTeamLineUp: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val libraryViewModel: LibraryViewModel? = if (appContainer != null) {
        viewModel(
            factory = LibraryViewModel.factory(
                savedTrackDao = appContainer.database.savedTrackDao(),
                playlistDao = appContainer.database.playlistDao(),
                downloadManager = appContainer.downloadManager,
                audioController = appContainer.audioController
            )
        )
    } else {
        null
    }
    val libraryState = libraryViewModel?.uiState?.collectAsState()?.value ?: LibraryUiState()

    var selectedFilter by rememberSaveable { mutableStateOf(LibraryFilter.ALL) }
    var showNewPlaylistDialog by rememberSaveable { mutableStateOf(false) }

    val customPlaylistItems = remember(libraryState.customPlaylists) {
        libraryState.customPlaylists.map { entry ->
            LibraryCollectionItem(
                id = entry.playlist.id,
                title = entry.playlist.name,
                subtitle = "${entry.tracks.size} tracks • ${entry.playlist.description.ifBlank { "Custom Playlist" }}",
                artworkUrl = entry.tracks.firstOrNull()?.artworkUrl.orEmpty(),
                isDownloaded = entry.tracks.any { it.localUri.isNotBlank() },
                filterCategory = LibraryFilter.PLAYLISTS,
                accentHue = entry.tracks.firstOrNull()?.accentHue ?: 0xFF7C5CFF
            )
        }
    }
    val filteredPlaylists = remember(selectedFilter, customPlaylistItems) {
        val combined = customPlaylistItems + LibraryCatalogData.savedPlaylists
        when (selectedFilter) {
            LibraryFilter.ALL -> combined
            LibraryFilter.DOWNLOADED -> combined.filter { it.isDownloaded }
            else -> combined.filter { it.filterCategory == selectedFilter }
        }
    }

    if (showNewPlaylistDialog) {
        NewPlaylistDialog(
            onDismiss = { showNewPlaylistDialog = false },
            onCreate = { name, desc -> libraryViewModel?.createPlaylist(name, desc) }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        LibraryHeader(
            selectedFilter = selectedFilter,
            onFilterSelected = { selectedFilter = it },
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            onAddPlaylistClick = { showNewPlaylistDialog = true }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "library-summary") {
                LibrarySummaryRow(onLikedClick = onOpenRecap, onOfflineClick = onOpenLocalAudio)
                Spacer(modifier = Modifier.height(10.dp))
                LibraryQuickAccessRow(onRecapClick = onOpenRecap, onTeamLineUpClick = onOpenTeamLineUp)
                Spacer(modifier = Modifier.height(18.dp))
            }
            libraryPlaylistsSection(
                filteredPlaylists = filteredPlaylists,
                onOpenPlaylist = onOpenPlaylist,
                likedTracks = libraryState.likedTracks,
                offlineDownloads = libraryState.offlineDownloads,
                recentlyPlayed = libraryState.recentlyPlayed,
                onPlayLiked = { libraryViewModel?.playTrack(it, libraryState.likedTracks) },
                onPlayOffline = { libraryViewModel?.playTrack(it, libraryState.offlineDownloads) },
                onPlayRecent = { libraryViewModel?.playTrack(it, libraryState.recentlyPlayed) },
                onDeleteDownload = { libraryViewModel?.deleteDownload(it) }
            )
        }
    }
}

