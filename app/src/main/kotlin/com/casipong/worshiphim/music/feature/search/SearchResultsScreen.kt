package com.casipong.worshiphim.music.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.SearchFilter
import com.casipong.worshiphim.music.core.domain.model.SearchSongMatch
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.library.LibraryCatalogData
import kotlinx.coroutines.delay

@Composable
fun SearchResultsScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onSelectMinistry: (WorshipMinistry) -> Unit,
    onSelectPlaylist: (LibraryCollectionItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SearchFilter.TOP) }
    var matchedSongs by remember { mutableStateOf<List<SearchSongMatch>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val q = query.trim()

    LaunchedEffect(q) {
        if (q.isBlank()) {
            matchedSongs = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(350L)
        val results = appContainer?.catalogRepository?.searchTracks(q).orEmpty()
        matchedSongs = results.map { track ->
            SearchSongMatch(
                track = track,
                durationLabel = if (track.isLiveRadio) "LIVE" else formatSearchDuration(track.durationMs)
            )
        }
        isSearching = false
    }

    val matchedMinistry = remember(q) {
        if (q.isBlank()) null
        else ExploreCatalogData.ministries.firstOrNull { it.name.contains(q, ignoreCase = true) }
    }
    val matchedPlaylists = remember(q) {
        if (q.isBlank()) emptyList()
        else LibraryCatalogData.savedPlaylists.filter { it.title.contains(q, ignoreCase = true) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            SearchResultsHeader(
                query = query,
                selectedFilter = selectedFilter,
                onQueryChange = { query = it },
                onFilterSelected = { selectedFilter = it },
                onBackClick = onDismiss
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (q.isBlank()) {
                    item(key = "search-prompt") {
                        SearchEmptyState(text = "Search worship songs, Tagalog praise, artists, or live radio.")
                    }
                } else if (isSearching) {
                    item(key = "search-loading") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Searching \"$q\"...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    if (matchedMinistry != null &&
                        (selectedFilter == SearchFilter.TOP || selectedFilter == SearchFilter.MINISTRIES)
                    ) {
                        item(key = "top-result-heading") {
                            Text(
                                text = "Top Result",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        item(key = "top-result-card") {
                            TopResultCard(
                                ministry = matchedMinistry,
                                onMinistryClick = { onSelectMinistry(matchedMinistry) },
                                onPlayClick = {
                                    matchedSongs.firstOrNull()?.let { onSelectTrack(it.track) }
                                        ?: onSelectMinistry(matchedMinistry)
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
                            SearchSongRow(match = match, onClick = { onSelectTrack(match.track) })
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

private fun formatSearchDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSec = ms / 1000L
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
