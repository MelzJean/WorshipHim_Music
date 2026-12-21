package com.casipong.worshiphim.music.feature.player

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.lyrics.SyncedLyricsScreen
import kotlinx.coroutines.launch
import java.io.File

val LocalOpenTrackMenu = staticCompositionLocalOf<(WorshipTrack) -> Unit> { {} }

@Composable
fun TrackActionMenuSheet(
    track: WorshipTrack,
    onPlayNow: (WorshipTrack) -> Unit,
    onOpenDetails: (WorshipTrack) -> Unit,
    onOpenMinistry: (WorshipTrack) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetModifier: Modifier = Modifier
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
    val playbackState by container?.audioController?.uiState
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
    val specs = remember(track, settings, localFileBytes, playbackState?.qualityLabel, analysis, isAnalyzing) {
        SongInspectorCatalog.inspect(track, settings, localFileBytes, playbackState?.qualityLabel.orEmpty(), analysis, isAnalyzing)
    }

    var showAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    var showLyrics by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = !showAddToPlaylist && !showLyrics, onBack = onDismiss)

    val sheetBrush = if (glass.isDark) {
        Brush.verticalGradient(listOf(colorScheme.surfaceContainerHigh.copy(alpha = 0.96f), colorScheme.surfaceContainerLow.copy(alpha = 0.98f)))
    } else {
        Brush.verticalGradient(listOf(colorScheme.surfaceContainerLowest.copy(alpha = 0.97f), colorScheme.surfaceContainerLow.copy(alpha = 0.98f)))
    }
    val sheetBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.55f else 0.65f)
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.scrim.copy(alpha = 0.60f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = sheetModifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(sheetBrush)
                .border(1.dp, sheetBorder, sheetShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(colorScheme.outlineVariant.copy(alpha = 0.80f))
                    .align(Alignment.CenterHorizontally)
            )

            TrackActionMenuHeader(
                track = track,
                specs = specs,
                isLiked = isLiked,
                onToggleLike = {
                    val dao = container?.database?.savedTrackDao() ?: return@TrackActionMenuHeader
                    val nextLiked = !isLiked
                    scope.launch {
                        val existing = dao.getById(track.id)
                        if (existing == null) dao.upsert(SavedTrackEntity.fromDomain(track, isFavorite = nextLiked))
                        else dao.setFavorite(track.id, nextLiked)
                    }
                    Toast.makeText(
                        context,
                        if (nextLiked) "Added to Liked Worship Songs" else "Removed from Liked Songs",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f), thickness = 1.dp)

            TrackActionQuickGrid(
                isDownloaded = isDownloaded,
                downloadStatus = downloadStatus,
                onPlayNow = { onPlayNow(track); onDismiss() },
                onPlayNext = {
                    container?.audioController?.playNext(track)
                    Toast.makeText(context, "Queued to Play Next", Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                onPlaylist = { showAddToPlaylist = true },
                onDownload = {
                    val dm = container?.downloadManager ?: return@TrackActionQuickGrid
                    when {
                        isDownloaded -> { scope.launch { dm.deleteDownload(track.id) }; Toast.makeText(context, "Removed offline download", Toast.LENGTH_SHORT).show() }
                        downloadStatus is DownloadStatus.Downloading || downloadStatus is DownloadStatus.Queued -> Toast.makeText(context, "Already saving offline...", Toast.LENGTH_SHORT).show()
                        else -> { dm.enqueueDownload(track); Toast.makeText(context, "Saving for offline worship", Toast.LENGTH_SHORT).show() }
                    }
                    onDismiss()
                }
            )

            TrackActionMenuList(
                artistName = track.artist,
                languageTag = SongInspectorCatalog.languageBadgeFor(track),
                keyBadge = specs.musicalKey ?: "WorshipHim",
                onDetails = { onDismiss(); onOpenDetails(track) },
                onChords = { launchWorshipHimChords(context, track.title); onDismiss() },
                onLyrics = { showLyrics = true },
                onMinistry = { onDismiss(); onOpenMinistry(track) },
                onShare = { shareWorshipTrack(context, track, specs.summaryLine); onDismiss() }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh.copy(alpha = if (glass.isDark) 0.65f else 0.90f))
                    .border(1.dp, sheetBorder, CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Close", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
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

    if (showLyrics) {
        val dur = playbackState?.durationMs ?: 0L
        val pos = playbackState?.positionMs ?: 0L
        val progress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
        SyncedLyricsScreen(
            track = track,
            isPlaying = playbackState?.isPlaying == true,
            progress = progress,
            onProgressChange = { frac -> if (dur > 0L) container?.audioController?.seekTo((frac * dur).toLong()) },
            onTogglePlay = { container?.audioController?.playPause() },
            onDismiss = { showLyrics = false },
            backHandlerEnabled = true
        )
    }
}
