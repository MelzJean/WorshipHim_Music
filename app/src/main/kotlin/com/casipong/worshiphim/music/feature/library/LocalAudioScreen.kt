package com.casipong.worshiphim.music.feature.library

import android.Manifest
import android.content.Intent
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
import com.casipong.worshiphim.music.core.data.LocalAudioScanner
import com.casipong.worshiphim.music.core.domain.model.LocalAudioFilter
import com.casipong.worshiphim.music.core.domain.model.LocalAudioTrackItem
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun LocalAudioScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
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
        mutableStateOf(ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED)
    }
    var selectedFilter by rememberSaveable { mutableStateOf(LocalAudioFilter.ALL) }
    var isScanning by remember { mutableStateOf(false) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    val loadedSettings by appContainer?.settingsRepository?.settingsFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf<UserSettings?>(UserSettings()) }
    val settings = loadedSettings ?: UserSettings()
    val scannedTracks by appContainer?.musicRepository?.localTracks?.collectAsState()
        ?: remember { mutableStateOf(emptyList()) }
    val offlineEntities by appContainer?.database?.savedTrackDao()?.observeOfflineDownloads()?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) }

    fun triggerScan(
        folderPath: String = settings.activeLocalFolderPath,
        folderUri: String? = settings.activeLocalFolderUri,
        hideShort: Boolean = settings.hideShortAudioUnder60s
    ) {
        if (appContainer == null) return
        scanJob?.cancel()
        scanJob = scope.launch {
            isScanning = true
            try {
                runCatching { appContainer.musicRepository.scanLocalAudio(folderPath, hideShort, folderUri) }
            } finally {
                isScanning = false
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val displayPath = LocalAudioScanner.resolveTreeDisplayPath(uri)
            scope.launch {
                appContainer?.settingsRepository?.setActiveLocalFolder(displayPath, uri.toString())
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        val s = loadedSettings
        if (granted && s != null) triggerScan(s.activeLocalFolderPath, s.activeLocalFolderUri, s.hideShortAudioUnder60s)
    }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    LaunchedEffect(hasPermission, loadedSettings?.activeLocalFolderPath, loadedSettings?.activeLocalFolderUri, loadedSettings?.hideShortAudioUnder60s) {
        val s = loadedSettings ?: return@LaunchedEffect
        if (hasPermission) {
            val alreadyScanned = appContainer?.musicRepository?.hasScannedConfig(
                s.activeLocalFolderPath,
                s.activeLocalFolderUri,
                s.hideShortAudioUnder60s
            ) == true
            if (!alreadyScanned) {
                triggerScan(s.activeLocalFolderPath, s.activeLocalFolderUri, s.hideShortAudioUnder60s)
            }
        } else {
            permissionLauncher.launch(requiredPermission)
        }
    }

    val allItems = remember(scannedTracks, offlineEntities, hasPermission) {
        val lyricsById = offlineEntities.associate { it.id to it.lyricsLrc.isNotBlank() }
        val savedOfflineItems = offlineEntities
            .filter { !it.isLocal && it.localUri.isNotBlank() }
            .map { entity ->
                val track = entity.toDomain()
                val lowerUri = entity.localUri.lowercase()
                val lossless = track.bitrateKbps >= 500 || lowerUri.endsWith(".flac") || lowerUri.endsWith(".wav")
                LocalAudioTrackItem(track.id, track.title, track.subtitle, if (lossless) "FLAC" else "OFFLINE", lossless, entity.lyricsLrc.isNotBlank(), track)
            }
        val activeLocalTracks = scannedTracks.ifEmpty {
            offlineEntities.filter { it.isLocal && it.localUri.isNotBlank() }.map { it.toDomain() }
        }
        val deviceItems = activeLocalTracks.map { track ->
            val lossless = track.bitrateKbps >= 500
            LocalAudioTrackItem(track.id, track.title, track.subtitle, if (lossless) "FLAC" else "LOCAL", lossless, lyricsById[track.id] == true, track)
        }
        val combined = (savedOfflineItems + deviceItems).distinctBy { it.id }
        if (combined.isEmpty() && !hasPermission) LocalAudioCatalogData.tracks else combined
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
        allItems.isNotEmpty() -> "${allItems.size} offline & device tracks ready"
        else -> "No local files found • Tap rescan"
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            LocalAudioHeader(
                selectedFilter = selectedFilter,
                hideShortUnder60s = settings.hideShortAudioUnder60s,
                onFilterSelected = { selectedFilter = it },
                onToggleHideShort = { scope.launch { appContainer?.settingsRepository?.setHideShortAudioUnder60s(!settings.hideShortAudioUnder60s) } },
                onBackClick = onDismiss,
                onRescanClick = { if (hasPermission) triggerScan() else permissionLauncher.launch(requiredPermission) }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "storage-banner") {
                    LocalStorageBannerCard(
                        statusText = bannerStatus,
                        folderPath = settings.activeLocalFolderPath,
                        onChangeFolderClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                item(key = "files-heading") {
                    Text(
                        text = if (scannedTracks.isNotEmpty()) "Device & Saved Offline Library" else "Cached & Device Tracks",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }
                items(items = filteredTracks, key = { it.id }) { item ->
                    LocalAudioTrackRow(item = item, onClick = { onSelectTrack(item.track) })
                }
            }
        }
    }
}
