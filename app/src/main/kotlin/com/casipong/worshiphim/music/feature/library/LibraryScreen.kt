package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.LibraryFilter
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import java.util.Calendar
import java.util.Locale

@Composable
fun LibraryScreen(
    onOpenPlaylist: (LibraryCollectionItem) -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocalAudio: () -> Unit,
    onOpenRecap: () -> Unit,
    onOpenTeamLineUp: () -> Unit,
    onOpenMinusOneReady: () -> Unit = {},
    onOpenRecentlyPlayed: () -> Unit = {},
    onOpenLiked: (List<com.casipong.worshiphim.music.core.domain.model.WorshipTrack>) -> Unit = {},
    onOpenNowPlaying: () -> Unit = {},
    onToggleTheme: () -> Unit,
    hasMiniPlayer: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val libraryViewModel: LibraryViewModel? = if (appContainer != null) {
        viewModel(
            factory = LibraryViewModel.factory(
                savedTrackDao = appContainer.database.savedTrackDao(),
                playlistDao = appContainer.database.playlistDao(),
                playbackHistoryDao = appContainer.database.playbackHistoryDao(),
                downloadManager = appContainer.downloadManager,
                audioController = appContainer.audioController,
                musicRepository = appContainer.musicRepository,
                appContext = appContainer.appContext
            )
        )
    } else null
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
        when (selectedFilter) {
            LibraryFilter.ALL -> customPlaylistItems
            LibraryFilter.DOWNLOADED -> customPlaylistItems.filter { it.isDownloaded }
            else -> customPlaylistItems.filter { it.filterCategory == selectedFilter }
        }
    }

    if (showNewPlaylistDialog) {
        NewPlaylistDialog(onDismiss = { showNewPlaylistDialog = false }, onCreate = { name, desc -> libraryViewModel?.createPlaylist(name, desc) })
    }

    Column(modifier = modifier.fillMaxSize()) {
        LibraryHeader(
            selectedFilter = selectedFilter,
            onFilterSelected = { selectedFilter = it },
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            onAddPlaylistClick = onCreatePlaylist
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = if (hasMiniPlayer) 180.dp else 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "library-summary") {
                LibrarySummaryRow(
                    likedCount = libraryState.likedTracks.size,
                    offlineCount = libraryState.offlineDownloads.size,
                    offlineBytes = libraryState.totalDownloadedBytes,
                    onLikedClick = { onOpenLiked(libraryState.likedTracks) },
                    onOfflineClick = onOpenLocalAudio
                )
                Spacer(modifier = Modifier.height(10.dp))
                LibraryQuickAccessRow(
                    recapSubtitle = formatRecapSummary(libraryState.monthlyListenedMs),
                    onRecapClick = onOpenRecap,
                    onTeamLineUpClick = onOpenTeamLineUp,
                    onMinusOneReadyClick = onOpenMinusOneReady
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
            libraryPlaylistsSection(
                selectedFilter = selectedFilter,
                filteredPlaylists = filteredPlaylists,
                customPlaylists = libraryState.customPlaylists,
                onOpenPlaylist = onOpenPlaylist,
                likedTracks = libraryState.likedTracks,
                offlineDownloads = libraryState.offlineDownloads,
                recentlyPlayed = libraryState.recentlyPlayed,
                onPlayLiked = { libraryViewModel?.playTrack(it, libraryState.likedTracks); onOpenNowPlaying() },
                onPlayOffline = { libraryViewModel?.playTrack(it, libraryState.offlineDownloads); onOpenNowPlaying() },
                onPlayRecent = { libraryViewModel?.playTrack(it, libraryState.recentlyPlayed); onOpenNowPlaying() },
                onDeleteDownload = { libraryViewModel?.deleteDownload(it) },
                onRemoveTrackFromPlaylist = { pid, tid -> libraryViewModel?.removeTrackFromPlaylist(pid, tid) },
                onDeletePlaylist = { libraryViewModel?.deletePlaylist(it) },
                onUnlike = { libraryViewModel?.toggleFavorite(it) },
                onOpenRecentlyPlayed = onOpenRecentlyPlayed
            )
        }
    }
}

private fun formatRecapSummary(monthlyListenedMs: Long): String {
    val cal = Calendar.getInstance()
    val month = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()) ?: ""
    if (monthlyListenedMs <= 0L) return "No listening yet • $month"
    val totalMin = (monthlyListenedMs / 60_000L).coerceAtLeast(1L)
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "${h}h ${m}m • $month" else "${m}m • $month"
}
