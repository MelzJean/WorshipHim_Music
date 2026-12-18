package com.casipong.worshiphim.music.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.LibraryFilter
import com.casipong.worshiphim.music.core.domain.model.SearchFilter
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.library.LibraryCatalogData
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun SearchResultsScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onOpenNowPlaying: () -> Unit = {},
    onSelectMinistry: (WorshipMinistry) -> Unit,
    onSelectPlaylist: (LibraryCollectionItem) -> Unit,
    onDismiss: () -> Unit,
    hasMiniPlayer: Boolean = false,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }

    val searchViewModel: SearchViewModel? = if (appContainer != null) {
        viewModel(
            factory = SearchViewModel.factory(
                streamDataSource = appContainer.worshipStreamDataSource,
                catalogRepository = appContainer.catalogRepository,
                preferenceStore = appContainer.preferenceStore,
                networkQualityResolver = appContainer.networkQualityResolver,
                savedTrackDao = appContainer.database.savedTrackDao()
            )
        )
    } else null
    val uiState by searchViewModel?.uiState?.collectAsState() ?: remember { androidx.compose.runtime.mutableStateOf(SearchUiState()) }
    val listState = rememberLazyListState()

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val query = uiState.query
    val selectedFilter = uiState.selectedFilter
    val matchedSongs = uiState.matchedSongs
    val isSearching = uiState.isSearching
    val q = query.trim()

    LaunchedEffect(listState, matchedSongs.size, uiState.hasMoreResults, uiState.isLoadingMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { lastVisible ->
                val totalItems = listState.layoutInfo.totalItemsCount
                if (lastVisible != null && totalItems > 0 && lastVisible >= totalItems - 4) {
                    searchViewModel?.loadMoreResults()
                }
            }
    }

    val matchedMinistry = remember(q) {
        if (q.isBlank()) null
        else ExploreCatalogData.ministries.firstOrNull { it.name.contains(q, ignoreCase = true) }
    }
    val customPlaylists by appContainer?.database?.playlistDao()?.observePlaylistsWithTracks()?.collectAsState(initial = emptyList()) ?: remember { androidx.compose.runtime.mutableStateOf(emptyList()) }
    val matchedPlaylists = remember(q, customPlaylists) {
        if (q.isBlank()) emptyList() else {
            val userPls = customPlaylists.map { e ->
                LibraryCollectionItem(e.playlist.id, e.playlist.name, "${e.tracks.size} tracks • ${e.playlist.description.ifBlank { "Custom Playlist" }}", e.tracks.firstOrNull()?.artworkUrl.orEmpty(), e.tracks.any { it.localUri.isNotBlank() }, LibraryFilter.PLAYLISTS, e.tracks.firstOrNull()?.accentHue ?: 0xFF7C5CFF)
            }
            (userPls + LibraryCatalogData.savedPlaylists).distinctBy { it.id }.filter { it.title.contains(q, ignoreCase = true) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            SearchResultsHeader(
                query = query,
                selectedFilter = selectedFilter,
                onQueryChange = { searchViewModel?.onQueryChange(it) },
                onFilterSelected = { searchViewModel?.onFilterSelected(it) },
                onBackClick = onDismiss
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = if (hasMiniPlayer) 180.dp else 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (q.isBlank()) {
                    if (uiState.recentSearches.isNotEmpty()) {
                        item(key = "recent-searches") {
                            RecentSearchesSection(
                                searches = uiState.recentSearches,
                                onSelectQuery = { searchViewModel?.onQueryChange(it) },
                                onRemoveQuery = { searchViewModel?.removeSearchHistory(it) },
                                onClearAll = { searchViewModel?.clearSearchHistory() }
                            )
                        }
                    } else item(key = "search-prompt") { SearchEmptyState(text = "Search worship songs, Tagalog praise, artists, or live radio.") }
                } else if (isSearching && matchedSongs.isEmpty() && matchedMinistry == null && matchedPlaylists.isEmpty()) {
                    item(key = "search-loading") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text("Searching \"$q\"...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    if (matchedMinistry != null && (selectedFilter == SearchFilter.TOP || selectedFilter == SearchFilter.MINISTRIES)) {
                        item(key = "top-result-heading") {
                            Text("Top Result", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        item(key = "top-result-card") {
                            TopResultCard(
                                ministry = matchedMinistry,
                                onMinistryClick = { onSelectMinistry(matchedMinistry) },
                                onPlayClick = {
                                    val firstTrack = matchedSongs.firstOrNull()?.track
                                    if (firstTrack != null) {
                                        onSelectTrack(firstTrack)
                                        onOpenNowPlaying()
                                    } else {
                                        onSelectMinistry(matchedMinistry)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    if (matchedSongs.isNotEmpty() &&
                        (selectedFilter == SearchFilter.TOP || selectedFilter == SearchFilter.SONGS)
                    ) {
                        item(key = "songs-heading") {
                            Text(
                                text = "Worship Songs",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        items(items = matchedSongs, key = { it.track.id }) { match ->
                            SearchSongRow(
                                match = match,
                                onClick = {
                                    onSelectTrack(match.track)
                                    onOpenNowPlaying()
                                }
                            )
                        }
                    }

                    if (matchedPlaylists.isNotEmpty() && (
                            selectedFilter == SearchFilter.TOP ||
                                selectedFilter == SearchFilter.PLAYLISTS ||
                                selectedFilter == SearchFilter.ALBUMS
                            )
                    ) {
                        item(key = "playlists-heading") {
                            Text(
                                text = "Playlists & Albums",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                            )
                        }
                        items(items = matchedPlaylists, key = { it.id }) { item ->
                            SearchPlaylistRow(item = item, onClick = { onSelectPlaylist(item) })
                        }
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "search-loading-more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    if (matchedMinistry == null && matchedSongs.isEmpty() && matchedPlaylists.isEmpty()) {
                        item(key = "search-empty") {
                            SearchEmptyState(text = "No Christian or worship songs found for \"$q\".")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyState(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)
    )
}
