package com.casipong.worshiphim.music.feature.library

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LocalAudioFilter
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.delay

@Composable
fun LocalAudioScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(LocalAudioFilter.ALL) }
    var isScanning by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(isScanning) {
        if (isScanning) {
            delay(500L)
            isScanning = false
        }
    }

    val filteredTracks = remember(selectedFilter) {
        when (selectedFilter) {
            LocalAudioFilter.ALL -> LocalAudioCatalogData.tracks
            LocalAudioFilter.LOSSLESS_FLAC -> LocalAudioCatalogData.tracks.filter { it.isLossless }
            LocalAudioFilter.LOCAL_MP3 -> LocalAudioCatalogData.tracks.filter { !it.isLossless }
            LocalAudioFilter.SYNCED_LRC -> LocalAudioCatalogData.tracks.filter { it.hasSyncedLyrics }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            LocalAudioHeader(
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it },
                onBackClick = onDismiss,
                onRescanClick = { isScanning = true }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "storage-banner") {
                    LocalStorageBannerCard(
                        statusText = if (isScanning) "Scanning..." else "1.4 GB • 16 files",
                        folderPath = "/storage/emulated/0/Music/WorshipHim",
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                item(key = "files-heading") {
                    Text(
                        text = "Cached & Device Tracks",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                items(
                    items = filteredTracks,
                    key = { it.id }
                ) { item ->
                    LocalAudioTrackRow(
                        item = item,
                        onClick = { onSelectTrack(item.track) }
                    )
                }
            }
        }
    }
}
