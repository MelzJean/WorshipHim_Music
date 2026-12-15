package com.casipong.worshiphim.music.feature.explore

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.SearchGlyphIcon
import com.casipong.worshiphim.music.feature.home.ThemeModeIcon
import com.casipong.worshiphim.music.feature.home.WorshipCarouselSection

@Composable
fun ExploreScreen(
    onCategoryClick: (HomeGenre) -> Unit,
    onMinistryClick: (WorshipMinistry) -> Unit,
    onSearchSubmit: () -> Unit,
    onToggleTheme: () -> Unit,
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
                audioController = appContainer.audioController
            )
        )
    } else {
        null
    }
    val exploreState = exploreViewModel?.uiState?.collectAsState()?.value ?: ExploreUiState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    val normalizedQuery = searchQuery.trim()

    val filteredCategories = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            ExploreCatalogData.categories
        } else {
            ExploreCatalogData.categories.filter {
                it.title.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    val filteredMinistries = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            ExploreCatalogData.ministries
        } else {
            ExploreCatalogData.ministries.filter {
                it.name.contains(normalizedQuery, ignoreCase = true)
            }
        }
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            if (normalizedQuery.isNotEmpty() && exploreState.searchResults.isNotEmpty()) {
                item(key = "live-search-results") {
                    WorshipCarouselSection(
                        title = "Matching Tracks & Radio",
                        tracks = exploreState.searchResults,
                        onSeeAllClick = onSearchSubmit,
                        onTrackClick = { track -> exploreViewModel?.playTrack(track) }
                    )
                }
            }

            if (filteredCategories.isNotEmpty()) {
                item(key = "browse-categories") {
                    BrowseCategoriesSection(
                        categories = filteredCategories,
                        onCategoryClick = onCategoryClick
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

            if (exploreState.liveStations.isNotEmpty()) {
                item(key = "explore-live-radio") {
                    WorshipCarouselSection(
                        title = "24/7 Live Christian Radio",
                        tracks = exploreState.liveStations,
                        onSeeAllClick = { exploreViewModel?.refreshStations() },
                        onTrackClick = { track -> exploreViewModel?.playTrack(track) }
                    )
                }
            }

            if (exploreState.errorMessage != null && exploreState.liveStations.isEmpty()) {
                item(key = "explore-retry") {
                    Text(
                        text = "${exploreState.errorMessage} • Tap to retry",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { exploreViewModel?.refreshStations() }
                    )
                }
            }

            if (filteredCategories.isEmpty() && filteredMinistries.isEmpty() && exploreState.searchResults.isEmpty()) {
                item(key = "empty-search") {
                    Text(
                        text = "No matching gospel styles or ministries found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

