package com.casipong.worshiphim.music.feature.playlist

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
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
import kotlinx.coroutines.launch
import com.casipong.worshiphim.music.WorshipHimApplication
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.domain.model.PlaylistTrackItem
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.MoreVertDotsIcon
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.library.DownloadDoneIcon
import com.casipong.worshiphim.music.feature.player.DynamicMeshBackdrop
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

@Composable
fun PlaylistDetailScreen(
    detail: PlaylistDetailData,
    activeTrackId: String,
    onSelectTrack: (WorshipTrack) -> Unit,
    onOpenQueue: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) { (context.applicationContext as? WorshipHimApplication)?.container }
    val scope = rememberCoroutineScope()
    val offlineDownloads by appContainer?.database?.savedTrackDao()?.observeOfflineDownloads()?.collectAsState(initial = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    val downloadedIds = remember(offlineDownloads) { offlineDownloads.map { it.id }.toSet() }
    val playlistTracks = remember(detail.tracks) { detail.tracks.map { it.track } }
    val isSavedOffline = detail.tracks.isNotEmpty() && detail.tracks.all { it.track.id in downloadedIds }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val heroTrack = detail.tracks.firstOrNull()?.track
        if (heroTrack != null) {
            DynamicMeshBackdrop(track = heroTrack, modifier = Modifier.fillMaxSize())
        }

        Column(modifier = Modifier.fillMaxSize()) {
            PlaylistStickyTopBar(
                onBackClick = onDismiss,
                onMoreClick = {
                    val text = buildString {
                        appendLine(detail.title)
                        detail.tracks.forEachIndexed { idx, item -> appendLine("${idx + 1}. ${item.track.title} — ${item.track.artist}") }
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text.trim()) }
                    val chooser = Intent.createChooser(shareIntent, "Share ${detail.title}").apply {
                        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(chooser) }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 20.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "playlist-hero") {
                    PlaylistHeroHeader(
                        detail = detail,
                        isSavedOffline = isSavedOffline,
                        onToggleSaved = {
                            val dm = appContainer?.downloadManager ?: return@PlaylistHeroHeader
                            if (!isSavedOffline) {
                                val toDownload = detail.tracks.filter { it.track.id !in downloadedIds }
                                toDownload.forEach { dm.enqueueDownload(it.track) }
                                Toast.makeText(context, "Downloading ${toDownload.size} tracks for offline playback", Toast.LENGTH_SHORT).show()
                            } else {
                                scope.launch { detail.tracks.forEach { dm.deleteDownload(it.track.id) } }
                                Toast.makeText(context, "Removed playlist downloads", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenQueue = onOpenQueue,
                        onShuffleClick = {
                            val first = playlistTracks.randomOrNull() ?: return@PlaylistHeroHeader
                            val ac = appContainer?.audioController
                            if (ac != null) ac.startWorshipMix(first, playlistTracks) else onSelectTrack(first)
                            onOpenQueue()
                        },
                        onPlayClick = {
                            val first = playlistTracks.firstOrNull() ?: return@PlaylistHeroHeader
                            val ac = appContainer?.audioController
                            if (ac != null) ac.playTrack(first, playlistTracks) else onSelectTrack(first)
                            onOpenQueue()
                        }
                    )
                }

                item(key = "setlist-heading") {
                    Text(
                        text = "Setlist Tracks",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp)
                    )
                }

                if (detail.tracks.isEmpty()) {
                    item(key = "empty-setlist") {
                        Text(
                            text = "No tracks yet. Add or play songs to build this setlist.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = detail.tracks,
                        key = { idx, item -> "${idx}_${item.track.id}" }
                    ) { _, item ->
                        PlaylistTrackRow(
                            item = item.copy(isDownloaded = item.isDownloaded || item.track.id in downloadedIds),
                            isActive = item.track.id == activeTrackId,
                            onClick = {
                                val ac = appContainer?.audioController
                                if (ac != null) ac.playTrack(item.track, playlistTracks) else onSelectTrack(item.track)
                                onOpenQueue()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    item: PlaylistTrackItem,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = when {
        isActive -> colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.20f else 0.55f)
        glass.isDark -> colorScheme.surfaceContainer.copy(alpha = 0.65f)
        else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val border = when {
        isActive -> colorScheme.primary.copy(alpha = 0.40f)
        glass.isDark -> colorScheme.outlineVariant.copy(alpha = 0.40f)
        else -> colorScheme.outlineVariant.copy(alpha = 0.60f)
    }
    val shape = RoundedCornerShape(16.dp)
    val onInspectTrack = LocalInspectTrack.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .then(if (!glass.isDark && !isActive) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .combinedClickable(onClick = onClick, onLongClick = { onInspectTrack(item.track) })
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = item.track.artworkUrl,
            contentDescription = item.track.title,
            accentColor = Color(item.track.accentHue),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isActive) colorScheme.primary else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.track.artist} • ${item.durationLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (item.isDownloaded) {
            DownloadDoneIcon(tint = colorScheme.secondary, size = 18.dp)
        }
        IconButton(
            onClick = { onInspectTrack(item.track) },
            modifier = Modifier.size(32.dp)
        ) {
            MoreVertDotsIcon(tint = colorScheme.onSurfaceVariant)
        }
    }
}
