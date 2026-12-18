package com.casipong.worshiphim.music.feature.player

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SongInspectorScreen(
    track: WorshipTrack,
    onDismiss: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenTeamSync: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val container = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container
    }
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme

    val settings by container?.settingsRepository?.settingsFlow
        ?.collectAsState(initial = UserSettings()) ?: remember { mutableStateOf(UserSettings()) }
    val savedRecord by container?.database?.savedTrackDao()?.observeById(track.id)
        ?.collectAsState(initial = null) ?: remember { mutableStateOf(null) }
    val downloadMap by container?.downloadManager?.downloadStates
        ?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }
    val queue by container?.audioController?.queue
        ?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
    val qualityLabel by container?.audioController?.uiState
        ?.collectAsState() ?: remember { mutableStateOf(null) }
    val playlists by container?.database?.playlistDao()?.observePlaylistsWithTracks()
        ?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }

    val downloadStatus = downloadMap[track.id]
    val isDownloaded = !savedRecord?.localUri.isNullOrBlank() || downloadStatus is DownloadStatus.Completed
    val isLiked = savedRecord?.isFavorite == true
    val localFileBytes = remember(savedRecord?.localUri) {
        savedRecord?.localUri?.takeIf { it.startsWith("/") || it.startsWith("file://") }?.let { uri ->
            runCatching { File(uri.removePrefix("file://")).takeIf { it.exists() }?.length() }.getOrNull()
        }
    }
    val (analysis, isAnalyzing) = rememberTrackAnalysisState(track)
    val specs = remember(track, settings, localFileBytes, qualityLabel?.qualityLabel, analysis, isAnalyzing) {
        SongInspectorCatalog.inspect(track, settings, localFileBytes, qualityLabel?.qualityLabel.orEmpty(), analysis, isAnalyzing)
    }

    var detailsExpanded by rememberSaveable { mutableStateOf(true) }
    var showAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var copiedRecently by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) { if (toastMessage != null) { delay(2400L); toastMessage = null } }
    LaunchedEffect(copiedRecently) { if (copiedRecently) { delay(1800L); copiedRecently = false } }

    BackHandler(enabled = backHandlerEnabled && !showAddToPlaylist, onBack = onDismiss)

    val sheetBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.88f)
    else colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
    val sheetBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)

    Box(modifier = modifier.fillMaxSize().background(colorScheme.background)) {
        DynamicMeshBackdrop(track = track, modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            SongInspectorTopBar(onDismiss = onDismiss, onOpenCredits = onOpenCredits)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(sheetBg)
                    .border(1.dp, sheetBorder, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colorScheme.outlineVariant.copy(alpha = 0.80f))
                        .align(Alignment.CenterHorizontally)
                )

                SongInspectorIdentityHeader(
                    track = track,
                    languageTag = SongInspectorCatalog.languageBadgeFor(track),
                    albumLabel = SongInspectorCatalog.albumLabelFor(track),
                    onAlbumClick = onOpenAlbum,
                    isLiked = isLiked,
                    onToggleLike = {
                        val dao = container?.database?.savedTrackDao() ?: return@SongInspectorIdentityHeader
                        val nextLiked = !isLiked
                        scope.launch {
                            if (dao.getById(track.id) == null) dao.upsert(SavedTrackEntity.fromDomain(track, isFavorite = nextLiked))
                            else dao.setFavorite(track.id, nextLiked)
                        }
                        Toast.makeText(context, if (nextLiked) "Added to Liked Worship Songs" else "Removed from Liked Songs", Toast.LENGTH_SHORT).show()
                    }
                )

                SongInspectorPrimaryCta(onClick = {
                    container?.audioController?.startWorshipMix(track)
                    Toast.makeText(context, "Starting ${track.genre.label} Worship Mix...", Toast.LENGTH_SHORT).show()
                    onDismiss()
                })

                SongInspectorActionsSection(
                    track = track,
                    sleepTimerSubtitle = SongInspectorCatalog.sleepTimerLabel(settings.sleepTimerIndex),
                    queueCount = queue.size,
                    isDownloaded = isDownloaded,
                    downloadStatus = downloadStatus,
                    onTeamSync = onOpenTeamSync,
                    onPlayNext = {
                        container?.audioController?.playNext(track)
                        Toast.makeText(context, "Added to Play Next", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    onAddToList = { showAddToPlaylist = true },
                    onSleepTimer = onOpenSleepTimer,
                    onAddToQueue = {
                        container?.audioController?.addToQueue(track)
                        Toast.makeText(context, "Queued at end of Up Next", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    onToggleDownload = {
                        val dm = container?.downloadManager ?: return@SongInspectorActionsSection
                        if (isDownloaded) {
                            scope.launch { dm.deleteDownload(track.id) }
                            Toast.makeText(context, "Removed offline download", Toast.LENGTH_SHORT).show()
                        } else {
                            dm.enqueueDownload(track)
                            Toast.makeText(context, "Saving for offline worship", Toast.LENGTH_SHORT).show()
                        }
                        onDismiss()
                    },
                    onOpenArtist = onOpenArtist,
                    onOpenAlbum = onOpenAlbum,
                    onOpenLyrics = onOpenLyrics,
                    onShareSong = { shareWorshipTrack(context, track, specs.summaryLine); onDismiss() }
                )

                AudioDetailsAccordion(
                    specs = specs,
                    expanded = detailsExpanded,
                    copiedRecently = copiedRecently,
                    onToggleExpand = { detailsExpanded = !detailsExpanded },
                    onOpenEqualizer = onOpenEqualizer,
                    onCopySpecs = {
                        copySpecsToClipboard(context, specs.clipboardText)
                        Toast.makeText(context, "Audio specs copied", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )

                AnimatedVisibility(visible = toastMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer.copy(alpha = 0.30f))
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CheckCircleIcon(tint = colorScheme.primary, size = 16.dp)
                        Text(
                            text = toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            trackTitle = track.title,
            playlists = playlists,
            onSelectPlaylist = { item ->
                scope.launch { addTrackToExistingPlaylist(container, item.playlist.id, track) }
                showAddToPlaylist = false
                Toast.makeText(context, "Added to ${item.playlist.name}", Toast.LENGTH_SHORT).show()
                onDismiss()
            },
            onCreateAndAdd = { name ->
                scope.launch { container?.musicRepository?.createPlaylist(name, "Worship playlist", listOf(track)) }
                showAddToPlaylist = false
                Toast.makeText(context, "Created \"$name\" with ${track.title}", Toast.LENGTH_SHORT).show()
                onDismiss()
            },
            onDismiss = { showAddToPlaylist = false }
        )
    }
}
