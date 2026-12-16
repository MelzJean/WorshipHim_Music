package com.casipong.worshiphim.music.feature.lineup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.TeamLineUpSongItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.explore.ExploreCatalogData
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.delay

@Composable
fun TeamLineUpScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSyncing by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(isSyncing) {
        if (isSyncing) {
            delay(500L)
            isSyncing = false
        }
    }

    val teamMembers = remember { ExploreCatalogData.ministries.take(3) }
    val serviceSongs = remember { emptyList<TeamLineUpSongItem>() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            TeamLineUpTopBar(
                isSyncing = isSyncing,
                onBackClick = onDismiss,
                onSyncClick = { isSyncing = true }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "service-info") {
                    ServiceInfoCard(
                        teamMembers = teamMembers,
                        onRehearseClick = { onSelectTrack(serviceSongs.first().track) },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                item(key = "setlist-heading") {
                    Text(
                        text = "Service Order",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                items(
                    items = serviceSongs,
                    key = { it.orderNumber }
                ) { item ->
                    TeamLineUpSongRow(
                        item = item,
                        onClick = { onSelectTrack(item.track) }
                    )
                }
            }
        }
    }
}
