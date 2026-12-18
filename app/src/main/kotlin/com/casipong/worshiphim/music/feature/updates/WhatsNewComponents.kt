package com.casipong.worshiphim.music.feature.updates

import androidx.compose.foundation.Image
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.DynamicReleaseHighlight
import com.casipong.worshiphim.music.core.domain.model.DynamicReleaseNotes
import com.casipong.worshiphim.music.core.domain.model.ReleaseHighlightIcon
import com.casipong.worshiphim.music.core.domain.model.WhatsNewCatalog
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.InAppUpdateDownloader
import com.casipong.worshiphim.music.core.network.InAppUpdateState
import com.casipong.worshiphim.music.core.ui.components.formatApkMb
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
fun UpdateReleaseHeroCard(
    remoteUpdate: AppUpdateCheckResult.UpdateAvailable?,
    releaseNotes: DynamicReleaseNotes,
    isChecking: Boolean,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
    downloadState: InAppUpdateState = InAppUpdateState.Idle
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val appIconBitmap = remember(context) {
        runCatching { context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap() }.getOrNull()
    }
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val isUpToDate = remoteUpdate == null && !isChecking
    val installedVersion = BuildConfig.VERSION_NAME.substringBefore("-")
    val installedMeta = "Installed • Version $installedVersion (Build ${BuildConfig.VERSION_CODE})"
    val heroIcon = when {
        remoteUpdate != null -> ReleaseHighlightIcon.DOWNLOAD
        isChecking -> ReleaseHighlightIcon.NEW_RELEASES
        else -> ReleaseHighlightIcon.SPARKLE
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorScheme.primaryContainer.copy(alpha = 0.25f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (remoteUpdate == null && !isChecking && appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = "WorshipHim Music",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    DynamicReleaseIcon(icon = heroIcon, tint = colorScheme.primary, size = 20.dp)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = remoteUpdate?.releaseTitle ?: WhatsNewCatalog.RELEASE_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            remoteUpdate != null -> "UPDATE"
                            isChecking -> "CHECKING"
                            else -> "INSTALLED"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.secondary
                    )
                }
                Text(
                    text = if (remoteUpdate != null) "v${remoteUpdate.latestVersion} available on GitHub" else installedMeta,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = releaseNotes.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )

        val versionTag = "v$installedVersion"
        val activeDl = (downloadState as? InAppUpdateState.Downloading)?.takeIf { it.version == remoteUpdate?.latestVersion }
        val activeReady = (downloadState as? InAppUpdateState.ReadyToInstall)?.takeIf { it.version == remoteUpdate?.latestVersion }
        val activeError = (downloadState as? InAppUpdateState.Error)?.takeIf { it.version == remoteUpdate?.latestVersion }

        if (activeDl != null) {
            val total = activeDl.totalBytes?.takeIf { it > 0L }
            val progress = total?.let { (activeDl.bytesDownloaded.toFloat() / it).coerceIn(0f, 1f) }
            val barMod = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
            if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = barMod)
            else LinearProgressIndicator(modifier = barMod)
        } else if (activeError != null) {
            Text(
                text = activeError.message,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.error
            )
        }

        val btnBg = if (isUpToDate) colorScheme.primaryContainer.copy(alpha = 0.30f) else colorScheme.primary
        val btnTextColor = if (isUpToDate) colorScheme.primary else colorScheme.onPrimary
        val btnLabel = when {
            isChecking -> "Checking GitHub Releases..."
            activeDl != null -> {
                val total = activeDl.totalBytes?.takeIf { it > 0L }
                if (total != null) {
                    val pct = ((activeDl.bytesDownloaded.toFloat() / total) * 100).toInt().coerceIn(0, 100)
                    "Downloading $pct% (${formatApkMb(activeDl.bytesDownloaded)} / ${formatApkMb(total)})"
                } else {
                    "Downloading ${formatApkMb(activeDl.bytesDownloaded)}..."
                }
            }
            activeReady != null -> {
                if (InAppUpdateDownloader.canInstallPackages(context)) "Install Update v${activeReady.version}"
                else "Allow & Install v${activeReady.version}"
            }
            activeError != null -> "Retry Download v${activeError.version}"
            remoteUpdate != null -> "Download Update v${remoteUpdate.latestVersion}"
            else -> "Up to Date • $versionTag"
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(btnBg)
                .then(
                    if (isUpToDate) Modifier.border(1.dp, colorScheme.primary.copy(alpha = 0.50f), CircleShape) else Modifier
                )
                .clickable(enabled = remoteUpdate != null, onClick = onDownloadClick)
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = btnLabel, style = MaterialTheme.typography.labelLarge, color = btnTextColor)
        }
    }
}

@Composable
fun ReleaseHighlightCard(
    item: DynamicReleaseHighlight,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val accent = if (item.useSecondaryAccent) colorScheme.secondary else colorScheme.primary
    val accentContainer = if (item.useSecondaryAccent) colorScheme.secondaryContainer else colorScheme.primaryContainer

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .then(if (onActionClick != null) Modifier.clickable(onClick = onActionClick) else Modifier)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentContainer.copy(alpha = 0.25f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            DynamicReleaseIcon(icon = item.icon, tint = accent, size = 20.dp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = item.title, style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
            Text(text = item.description, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
            if (actionLabel != null && onActionClick != null) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                    ChevronRightIcon(tint = accent, size = 14.dp)
                }
            }
        }
    }
}
