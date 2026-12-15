package com.casipong.worshiphim.music.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.SearchFilter
import com.casipong.worshiphim.music.core.domain.model.SearchSongMatch
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.HomeCatalogData
import com.casipong.worshiphim.music.feature.library.LibraryCatalogData

@Composable
fun SearchResultsScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onSelectMinistry: (WorshipMinistry) -> Unit,
    onSelectPlaylist: (LibraryCollectionItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("Victory Worship") }
    var selectedFilter by rememberSaveable { mutableStateOf(SearchFilter.TOP) }

    BackHandler(onBack = onDismiss)

    val allSongs = remember {
        listOf(
            SearchSongMatch(HomeCatalogData.spotlightTrack, "5:12"),
            SearchSongMatch(HomeCatalogData.quickPicks[0], "4:48"),
            SearchSongMatch(HomeCatalogData.quickPicks[2], "4:34"),
            SearchSongMatch(HomeCatalogData.trendingTracks[0], "4:18"),
            SearchSongMatch(HomeCatalogData.trendingTracks[1], "5:18"),
            SearchSongMatch(HomeCatalogData.devotionalHymns[0], "3:54")
        )
    }

    val q = query.trim()
    val matchedMinistry = remember(q) {
        if (q.isEmpty()) ExploreCatalogData.ministries.first()
        else ExploreCatalogData.ministries.firstOrNull {
            it.name.contains(q, ignoreCase = true)
        } ?: ExploreCatalogData.ministries.first()
    }
    val matchedSongs = remember(q) {
        if (q.isEmpty()) allSongs
        else allSongs.filter {
            it.track.title.contains(q, ignoreCase = true) ||
                it.track.artist.contains(q, ignoreCase = true)
        }.ifEmpty { allSongs.take(3) }
    }
    val matchedPlaylists = remember(q) {
        if (q.isEmpty()) LibraryCatalogData.savedPlaylists.take(2)
        else LibraryCatalogData.savedPlaylists.filter {
            it.title.contains(q, ignoreCase = true)
        }.ifEmpty { LibraryCatalogData.savedPlaylists.take(1) }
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
                if (selectedFilter == SearchFilter.TOP || selectedFilter == SearchFilter.MINISTRIES) {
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
                            onPlayClick = { onSelectTrack(matchedSongs.first().track) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                if (selectedFilter == SearchFilter.TOP || selectedFilter == SearchFilter.SONGS) {
                    item(key = "songs-heading") {
                        Text(
                            text = "Worship Songs",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    items(
                        items = matchedSongs,
                        key = { it.track.id }
                    ) { match ->
                        SearchSongRow(
                            match = match,
                            onClick = { onSelectTrack(match.track) }
                        )
                    }
                }

                if (selectedFilter == SearchFilter.TOP ||
                    selectedFilter == SearchFilter.PLAYLISTS ||
                    selectedFilter == SearchFilter.ALBUMS
                ) {
                    item(key = "playlists-heading") {
                        Text(
                            text = "Playlists & Albums",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        )
                    }
                    items(
                        items = matchedPlaylists,
                        key = { it.id }
                    ) { item ->
                        SearchPlaylistRow(
                            item = item,
                            onClick = { onSelectPlaylist(item) }
                        )
                    }
                }
            }
        }
    }
}
