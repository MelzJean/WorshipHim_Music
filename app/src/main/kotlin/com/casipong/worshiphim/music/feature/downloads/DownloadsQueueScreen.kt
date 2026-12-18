package com.casipong.worshiphim.music.feature.downloads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.domain.model.SettingsCatalog
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun DownloadsQueueScreen(
    onSelectTrack: (WorshipTrack) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocalFiles: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val dm = container?.downloadManager
    val downloadStates by dm?.downloadStates?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }
    val queuedTracks by dm?.queuedTracks?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }
    val settings by container?.settingsRepository?.settingsFlow?.collectAsState(initial = UserSettings()) ?: remember { mutableStateOf(UserSettings()) }
    val offlineEntities by container?.database?.savedTrackDao()?.observeOfflineDownloads()?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    var clearedIds by remember { mutableStateOf(emptySet<String>()) }

    val activeItems = remember(downloadStates, queuedTracks) {
        downloadStates.entries
            .filter { it.value !is DownloadStatus.Completed }
            .mapNotNull { (id, status) -> queuedTracks[id]?.let { it to status } }
    }
    val completedTracks = remember(offlineEntities, clearedIds) {
        offlineEntities.map { it.toDomain() }.filter { it.id !in clearedIds }.take(15)
    }
    val activeCount = activeItems.count { it.second is DownloadStatus.Downloading || it.second is DownloadStatus.Queued }
    val anyPaused = activeItems.isNotEmpty() && activeItems.all { it.second is DownloadStatus.Paused || it.second is DownloadStatus.Failed }
    val overallProgress = if (activeItems.isEmpty()) 0f else {
        activeItems.sumOf { (_, st) ->
            when (st) {
                is DownloadStatus.Downloading -> st.progress.toDouble()
                is DownloadStatus.Paused -> st.progress.toDouble()
                else -> 0.0
            }
        }.toFloat() / activeItems.size.toFloat()
    }
    val dlQuality = SettingsCatalog.downloadQualities.getOrElse(settings.downloadQualityIndex) { "High (320k)" }
    val netLabel = if (settings.downloadWifiOnly) "Wi-Fi Only" else "Any Network"

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            DownloadsQueueTopBar(onBackClick = onDismiss, onSettingsClick = onOpenSettings)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "overall-summary") {
                    DownloadsOverallSummaryCard(
                        activeCount = activeCount,
                        totalCount = activeItems.size,
                        overallProgress = overallProgress,
                        qualityLabel = "$dlQuality • $netLabel",
                        anyPaused = anyPaused,
                        onTogglePauseAll = { if (anyPaused) dm?.resumeAll() else dm?.pauseAll() },
                        onClearDone = {
                            dm?.clearCompletedStates()
                            clearedIds = clearedIds + completedTracks.map { it.id }
                        }
                    )
                }

                item(key = "active-header") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("In Progress & Queued", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${activeItems.size} ${if (activeItems.size == 1) "Item" else "Items"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (activeItems.isEmpty()) {
                    item(key = "empty-active") {
                        Text("No active or queued downloads.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(items = activeItems, key = { "dl-q-${it.first.id}" }) { (track, status) ->
                        ActiveDownloadItemCard(
                            track = track,
                            status = status,
                            onTogglePause = {
                                if (status is DownloadStatus.Paused || status is DownloadStatus.Failed) dm?.resumeDownload(track.id)
                                else dm?.pauseDownload(track.id)
                            },
                            onCancel = { dm?.cancelDownload(track.id) }
                        )
                    }
                }

                if (completedTracks.isNotEmpty()) {
                    item(key = "completed-header") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Completed Offline", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Open Files", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onOpenLocalFiles))
                        }
                    }
                    item(key = "completed-list") {
                        CompletedDownloadsCard(tracks = completedTracks, onSelectTrack = onSelectTrack)
                    }
                }
            }
        }
    }
}
