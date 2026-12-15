package com.casipong.worshiphim.music.feature.library

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.LocalAudioFilter
import com.casipong.worshiphim.music.core.domain.model.LocalAudioTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.launch

@Composable
fun LocalAudioScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val scope = rememberCoroutineScope()
    val requiredPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var selectedFilter by rememberSaveable { mutableStateOf(LocalAudioFilter.ALL) }
    var isScanning by remember { mutableStateOf(false) }

    val scannedTracks by appContainer?.musicRepository?.localTracks?.collectAsState()
        ?: remember { mutableStateOf(emptyList()) }

    fun triggerScan() {
        if (appContainer == null || isScanning) return
        scope.launch {
            isScanning = true
            runCatching { appContainer.musicRepository.scanLocalAudio() }
            isScanning = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) triggerScan()
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(hasPermission) {
        if (hasPermission && scannedTracks.isEmpty()) {
            triggerScan()
        } else if (!hasPermission) {
            permissionLauncher.launch(requiredPermission)
        }
    }

    val allItems = remember(scannedTracks) {
        if (scannedTracks.isEmpty()) {
            LocalAudioCatalogData.tracks
        } else {
            scannedTracks.map { track ->
                LocalAudioTrackItem(
                    id = track.id,
                    title = track.title,
                    subtitle = track.subtitle,
                    formatBadge = if (track.bitrateKbps >= 500) "FLAC" else "LOCAL",
                    isLossless = track.bitrateKbps >= 500,
                    hasSyncedLyrics = false,
                    track = track
                )
            }
        }
    }

    val filteredTracks = remember(selectedFilter, allItems) {
        when (selectedFilter) {
            LocalAudioFilter.ALL -> allItems
            LocalAudioFilter.LOSSLESS_FLAC -> allItems.filter { it.isLossless }
            LocalAudioFilter.LOCAL_MP3 -> allItems.filter { !it.isLossless }
            LocalAudioFilter.SYNCED_LRC -> allItems.filter { it.hasSyncedLyrics }
        }
    }

    val bannerStatus = when {
        isScanning -> "Scanning device audio..."
        !hasPermission -> "Permission required to scan"
        scannedTracks.isNotEmpty() -> "${scannedTracks.size} device tracks found"
        else -> "No local files found • Tap rescan"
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
                onRescanClick = {
                    if (hasPermission) triggerScan()
                    else permissionLauncher.launch(requiredPermission)
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "storage-banner") {
                    LocalStorageBannerCard(
                        statusText = bannerStatus,
                        folderPath = "/storage/emulated/0/Music",
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                item(key = "files-heading") {
                    Text(
                        text = if (scannedTracks.isNotEmpty()) "Device Audio Library" else "Cached & Device Tracks",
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
