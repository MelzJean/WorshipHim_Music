package com.casipong.worshiphim.music.feature.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateDestination
import com.casipong.worshiphim.music.core.domain.model.WorshipUpdateFilter
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun WorshipUpdatesScreen(
    onNavigate: (WorshipUpdateDestination) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as WorshipHimApplication).container
    }
    val updatesViewModel: WorshipUpdatesViewModel = viewModel(
        factory = WorshipUpdatesViewModel.factory(
            updatesStore = appContainer.worshipUpdatesStore,
            catalogRepository = appContainer.catalogRepository,
            savedTrackDao = appContainer.database.savedTrackDao(),
            playlistDao = appContainer.database.playlistDao()
        )
    )
    val uiState by updatesViewModel.uiState.collectAsState()
    var selectedFilter by rememberSaveable { mutableStateOf(WorshipUpdateFilter.ALL) }

    val filteredUpdates = remember(uiState.items, selectedFilter) {
        if (selectedFilter == WorshipUpdateFilter.ALL) uiState.items
        else uiState.items.filter { it.filter == selectedFilter }
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            WorshipUpdatesHeader(
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it },
                onBackClick = onDismiss,
                onMarkReadClick = { updatesViewModel.markAllRead() }
            )

            if (filteredUpdates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = when (selectedFilter) {
                            WorshipUpdateFilter.TEAM_SYNC ->
                                "No offline downloads or saved playlists yet. Save songs or create a playlist to see sync updates here."
                            WorshipUpdateFilter.NEW_RELEASES ->
                                "No new worship releases cached yet. Connect to the internet to discover new songs."
                            else -> "You're all caught up. New worship releases and app updates will appear here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = filteredUpdates,
                        key = { it.id }
                    ) { item ->
                        val isUnread = item.isUnreadByDefault && item.id !in uiState.readIds
                        WorshipUpdateCard(
                            item = item,
                            isUnread = isUnread,
                            onClick = {
                                updatesViewModel.markRead(item.id)
                                onNavigate(item.destination)
                            }
                        )
                    }
                }
            }
        }
    }
}
