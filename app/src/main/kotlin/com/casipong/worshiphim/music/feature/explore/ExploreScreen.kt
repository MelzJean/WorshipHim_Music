package com.casipong.worshiphim.music.feature.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.feature.home.WorshipCarouselSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onCategoryClick: (HomeGenre) -> Unit,
    onMinistryClick: (WorshipMinistry) -> Unit,
    onSearchSubmit: () -> Unit,
    onToggleTheme: () -> Unit,
    hasMiniPlayer: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val exploreViewModel: ExploreViewModel? = if (appContainer != null) {
        viewModel(
            factory = ExploreViewModel.factory(
                catalogRepository = appContainer.catalogRepository,
                audioController = appContainer.audioController,
                streamDataSource = appContainer.worshipStreamDataSource,
                exploreRemoteDataSource = appContainer.exploreRemoteDataSource
            )
        )
    } else null
    val exploreState = exploreViewModel?.uiState?.collectAsState()?.value ?: ExploreUiState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    val normalizedQuery = searchQuery.trim()

    val filteredCategories = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) ExploreCatalogData.categories
        else ExploreCatalogData.categories.filter { it.title.contains(normalizedQuery, ignoreCase = true) }
    }
    val filteredMinistries = remember(normalizedQuery, exploreState.ministries) {
        if (normalizedQuery.isEmpty()) exploreState.ministries
        else exploreState.ministries.filter { it.name.contains(normalizedQuery, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ExploreHeader(
            query = searchQuery,
            onQueryChange = {
                searchQuery = it
                exploreViewModel?.onQueryChange(it)
            },
            onSearchSubmit = onSearchSubmit,
            onToggleTheme = onToggleTheme
        )

        if (exploreState.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        PullToRefreshBox(
            isRefreshing = exploreState.isLoading,
            onRefresh = { exploreViewModel?.refreshExploreFeed() },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = if (hasMiniPlayer) 180.dp else 104.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                if (normalizedQuery.isNotEmpty() && exploreState.searchResults.isNotEmpty()) {
                    item(key = "live-search-results") {
                        WorshipCarouselSection(
                            title = "Matching Worship Tracks",
                            tracks = exploreState.searchResults,
                            onSeeAllClick = onSearchSubmit,
                            onTrackClick = { track -> exploreViewModel?.playTrack(track) }
                        )
                    }
                }

                if (normalizedQuery.isEmpty() && exploreState.newReleases.isNotEmpty()) {
                    item(key = "new-releases") {
                        NewWorshipReleasesSection(
                            tracks = exploreState.newReleases,
                            onTrackClick = { track -> exploreViewModel?.playTrack(track, exploreState.newReleases) }
                        )
                    }
                }

                if (normalizedQuery.isEmpty() && exploreState.trendingTop10.isNotEmpty()) {
                    item(key = "trending-top-10") {
                        TrendingWorshipTop10Section(
                            tracks = exploreState.trendingTop10,
                            onTrackClick = { track -> exploreViewModel?.playTrack(track, exploreState.trendingTop10) }
                        )
                    }
                }

                if (filteredMinistries.isNotEmpty()) {
                    item(key = "featured-ministries") {
                        FeaturedMinistriesSection(
                            ministries = filteredMinistries,
                            onMinistryClick = onMinistryClick
                        )
                    }
                }

                if (filteredCategories.isNotEmpty()) {
                    item(key = "browse-categories") {
                        BrowseCategoriesSection(
                            categories = filteredCategories,
                            onCategoryClick = { cat ->
                                if (exploreViewModel != null) exploreViewModel.openMoodDrawer(cat)
                                else onCategoryClick(cat.targetGenre)
                            }
                        )
                    }
                }

                exploreState.selectedMoodTitle?.let { moodTitle ->
                    item(key = "mood-playable-panel") {
                        MoodPlayableDrawer(
                            title = moodTitle,
                            tracks = exploreState.moodTracks,
                            isLoading = exploreState.isMoodLoading,
                            onPlayAll = {
                                exploreState.moodTracks.firstOrNull()?.let { first ->
                                    exploreViewModel?.playTrack(first, exploreState.moodTracks)
                                }
                            },
                            onTrackClick = { track -> exploreViewModel?.playTrack(track, exploreState.moodTracks) },
                            onClose = { exploreViewModel?.closeMoodDrawer() }
                        )
                    }
                }

                if (normalizedQuery.isEmpty() && exploreState.curatedPlaylists.isNotEmpty()) {
                    item(key = "curated-playlists") {
                        CuratedPlaylistsSection(
                            playlists = exploreState.curatedPlaylists,
                            onPlaylistClick = { playlist -> exploreViewModel?.playPlaylist(playlist) }
                        )
                    }
                }

                if (exploreState.errorMessage != null) {
                    item(key = "explore-retry") {
                        Text(
                            text = "${exploreState.errorMessage} • Tap to retry",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .clickable { exploreViewModel?.refreshExploreFeed() }
                        )
                    }
                }
            }
        }
    }
}
