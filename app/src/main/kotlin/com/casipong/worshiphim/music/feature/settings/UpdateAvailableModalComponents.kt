package com.casipong.worshiphim.music.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.R
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.InAppUpdateState
import com.casipong.worshiphim.music.core.ui.components.formatApkMb

@Composable
internal fun UpdateModalHeader(result: AppUpdateCheckResult.UpdateAvailable) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colorScheme.secondaryContainer.copy(alpha = 0.45f))
                .border(1.dp, colorScheme.secondary.copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DownloadArrowGlyph(tint = colorScheme.secondary, modifier = Modifier.size(14.dp))
            Text(
                text = "UPDATE AVAILABLE",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                color = colorScheme.secondary
            )
        }
        result.apkSizeBytes?.takeIf { it > 0L }?.let { bytes ->
            Text(
                text = formatApkMb(bytes),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun UpdateVersionRow(currentVersion: String, latestVersion: String) {
    val colorScheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Image(
            painter = painterResource(R.drawable.ic_worshiphim_icon),
            contentDescription = "WorshipHim Music Icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("WorshipHim v$latestVersion", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("v$currentVersion", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.primary)
                Text("→", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                Text("v$latestVersion", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
            }
        }
    }
}

@Composable
internal fun UpdateHighlightsCard(highlights: List<String>, onOpenReleaseNotes: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val markers = listOf("✦", "♥", "⚡")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WHAT'S IN THIS UPDATE", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(
                text = "Release Notes",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.primary,
                modifier = Modifier.clickable(onClick = onOpenReleaseNotes)
            )
        }
        highlights.forEachIndexed { index, item ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Text(
                    text = markers[index % markers.size],
                    style = MaterialTheme.typography.labelMedium,
                    color = if (index == 0) colorScheme.secondary else colorScheme.primary,
                    modifier = Modifier.padding(top = 1.dp)
                )
                Text(item, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun UpdateProgressSection(
    downloadState: InAppUpdateState,
    latestVersion: String,
    hasInstallPermission: Boolean,
    permissionDeniedHint: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colorScheme.surfaceContainerLowest.copy(alpha = 0.7f))
            .border(1.dp, colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (downloadState) {
            is InAppUpdateState.Downloading -> {
                val total = downloadState.totalBytes?.takeIf { it > 0L }
                val progress = total?.let { (downloadState.bytesDownloaded.toFloat() / it).coerceIn(0f, 1f) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Downloading update...", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                    Text(
                        text = progress?.let { "${(it * 100).toInt()}%" } ?: formatApkMb(downloadState.bytesDownloaded),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = colorScheme.secondary
                    )
                }
                val barModifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = barModifier)
                else LinearProgressIndicator(modifier = barModifier)
            }
            is InAppUpdateState.ReadyToInstall -> {
                val msg = when {
                    hasInstallPermission -> "Ready to install v$latestVersion"
                    permissionDeniedHint -> "Enable \"Allow from this source\" in Settings to install."
                    else -> "Downloaded! Tap Allow & Install to continue."
                }
                Text(msg, style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
                LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape))
            }
            is InAppUpdateState.Error -> {
                Text(downloadState.message, style = MaterialTheme.typography.labelSmall, color = colorScheme.error)
            }
            else -> Unit
        }
    }
}

@Composable
internal fun UpdateActionButtons(
    isDownloading: Boolean,
    isReady: Boolean,
    isError: Boolean,
    hasApkUrl: Boolean,
    hasInstallPermission: Boolean,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val primaryLabel = when {
        isDownloading -> "Downloading..."
        isReady && hasInstallPermission -> "Install Now"
        isReady -> "Allow & Install"
        isError -> "Retry Download"
        hasApkUrl -> "Download & Update"
        else -> "View Release"
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onPrimaryClick,
            enabled = !isDownloading,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary, contentColor = colorScheme.onPrimary),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            DownloadArrowGlyph(tint = colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(CircleShape)
                .background(colorScheme.surfaceBright.copy(alpha = 0.55f))
                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), CircleShape)
                .clickable(onClick = onSecondaryClick),
            contentAlignment = Alignment.Center
        ) {
            Text(if (isDownloading) "Cancel" else "Skip", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
        }
    }
}
