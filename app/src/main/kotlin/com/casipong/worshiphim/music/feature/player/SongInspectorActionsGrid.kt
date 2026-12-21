package com.casipong.worshiphim.music.feature.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.data.download.DownloadStatus
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.library.DownloadDoneIcon

@Composable
internal fun SongInspectorActionsSection(
    track: WorshipTrack,
    sleepTimerSubtitle: String,
    queueCount: Int,
    isDownloaded: Boolean,
    downloadStatus: DownloadStatus?,
    onTeamSync: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToList: () -> Unit,
    onSleepTimer: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleDownload: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenLyrics: () -> Unit,
    onShareSong: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SongInspectorQuickActionCard("Team Sync", onTeamSync, Modifier.weight(1f)) {
            TeamGroupsIcon(tint = colorScheme.secondary, size = 20.dp)
        }
        SongInspectorQuickActionCard("Play Next", onPlayNext, Modifier.weight(1f)) {
            PlayNextIcon(tint = colorScheme.primary, size = 20.dp)
        }
        SongInspectorQuickActionCard("Add to List", onAddToList, Modifier.weight(1f)) {
            QueueAddListIcon(tint = colorScheme.primary, size = 20.dp)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SongInspectorGridTile(
                title = "Sleep Timer",
                subtitle = sleepTimerSubtitle,
                onClick = onSleepTimer,
                modifier = Modifier.weight(1f)
            ) { SleepMoonIcon(tint = colorScheme.onSurface, size = 18.dp) }

            SongInspectorGridTile(
                title = "Add to Queue",
                subtitle = "$queueCount tracks waiting",
                onClick = onAddToQueue,
                modifier = Modifier.weight(1f)
            ) { QueueAddListIcon(tint = colorScheme.onSurface, size = 18.dp) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val dlSubtitle = when (downloadStatus) {
                is DownloadStatus.Downloading -> "Saving ${(downloadStatus.progress * 100).toInt()}%"
                is DownloadStatus.Queued -> "Queued..."
                is DownloadStatus.Failed -> "Retry Save"
                else -> if (isDownloaded) "Saved Offline" else if (track.bitrateKbps >= 500) "Hi-Res FLAC" else "Save Offline"
            }
            SongInspectorGridTile(
                title = "Download",
                subtitle = dlSubtitle,
                iconBg = colorScheme.secondaryContainer.copy(alpha = 0.35f),
                iconBorder = colorScheme.secondary.copy(alpha = 0.40f),
                subtitleColor = colorScheme.secondary,
                useMonospaceSubtitle = true,
                onClick = onToggleDownload,
                modifier = Modifier.weight(1f)
            ) { DownloadDoneIcon(tint = colorScheme.secondary, size = 18.dp) }

            SongInspectorGridTile(
                title = "Artist",
                subtitle = track.artist.ifBlank { "Worship Ministry" },
                onClick = onOpenArtist,
                modifier = Modifier.weight(1f)
            ) { PersonArtistIcon(tint = colorScheme.onSurface, size = 18.dp) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SongInspectorGridTile(
                title = "Album",
                subtitle = SongInspectorCatalog.albumLabelFor(track),
                onClick = onOpenAlbum,
                modifier = Modifier.weight(1f)
            ) { AlbumDiscIcon(tint = colorScheme.onSurface, size = 18.dp) }

            SongInspectorGridTile(
                title = "Synced Lyrics",
                subtitle = "${SongInspectorCatalog.languageBadgeFor(track)} • LRC",
                onClick = onOpenLyrics,
                modifier = Modifier.weight(1f)
            ) { CreditsBookIcon(tint = colorScheme.onSurface, size = 18.dp) }
        }

        SongInspectorGridTile(
            title = "Share Song",
            subtitle = "Share worship link & details",
            onClick = onShareSong,
            modifier = Modifier.fillMaxWidth()
        ) { ShareGlyphIcon(tint = colorScheme.onSurface, size = 18.dp) }
    }
}

@Composable
internal fun SongInspectorGridTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconBg: Color? = null,
    iconBorder: Color? = null,
    subtitleColor: Color? = null,
    useMonospaceSubtitle: Boolean = false,
    icon: @Composable () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val tileBg = if (glass.isDark) colorScheme.background.copy(alpha = 0.55f)
    else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.35f else 0.55f)
    val resolvedIconBg = iconBg ?: colorScheme.surfaceContainerHigh

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tileBg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(resolvedIconBg)
                .then(if (iconBorder != null) Modifier.border(1.dp, iconBorder, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = if (useMonospaceSubtitle) {
                    MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = subtitleColor ?: colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun shareWorshipTrack(context: Context, track: WorshipTrack, summaryLine: String) {
    val shareText = "Listening to \"${track.title}\" by ${track.artist} on WorshipHim Music ($summaryLine)"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, track.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(intent, "Share ${track.title}").apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

internal fun copySpecsToClipboard(context: Context, clipboardText: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Audio Specs", clipboardText))
}

@Composable
internal fun SongInspectorQuickActionCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (glass.isDark) colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
    else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
