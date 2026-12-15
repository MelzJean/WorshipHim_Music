package com.casipong.worshiphim.music.feature.updates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.ReleaseHighlightItem
import com.casipong.worshiphim.music.core.domain.model.WhatsNewCatalog
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon

@Composable
fun UpdateReleaseHeroCard(
    isInstalling: Boolean,
    isInstalled: Boolean,
    progressPct: Int,
    onInstallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val animatedProgress by animateFloatAsState(targetValue = (progressPct / 100f).coerceIn(0f, 1f), label = "updateProgress")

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
                    .clip(RoundedCornerShape(16.dp))
                    .background(colorScheme.primaryContainer.copy(alpha = 0.25f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                WaveformEmblemIcon(tint = colorScheme.primary, size = 20.dp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = WhatsNewCatalog.RELEASE_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = if (isInstalled) "INSTALLED" else "NEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.secondary
                    )
                }
                Text(
                    text = if (isInstalled) WhatsNewCatalog.RELEASE_INSTALLED_META else WhatsNewCatalog.RELEASE_META,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = WhatsNewCatalog.RELEASE_SUMMARY,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )

        AnimatedVisibility(visible = isInstalling || isInstalled) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = when {
                            isInstalled -> "Update complete"
                            progressPct >= 75 -> "Verifying & installing..."
                            else -> "Downloading update..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary
                    )
                    Text(text = "$progressPct%", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                    )
                }
            }
        }

        val btnBg = if (isInstalled) colorScheme.primaryContainer.copy(alpha = 0.30f) else colorScheme.primary
        val btnTextColor = if (isInstalled) colorScheme.primary else colorScheme.onPrimary
        val btnLabel = when {
            isInstalled -> "Up to Date • v2.5.0"
            isInstalling && progressPct >= 75 -> "Installing v2.5.0..."
            isInstalling -> "Downloading Update..."
            else -> "Download & Install v2.5.0"
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(btnBg)
                .then(
                    if (isInstalled) Modifier.border(1.dp, colorScheme.primary.copy(alpha = 0.50f), CircleShape) else Modifier
                )
                .clickable(enabled = !isInstalling && !isInstalled, onClick = onInstallClick)
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = btnLabel, style = MaterialTheme.typography.labelLarge, color = btnTextColor)
        }
    }
}

@Composable
fun ReleaseHighlightCard(
    item: ReleaseHighlightItem,
    onActionClick: () -> Unit,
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
            .clickable(onClick = onActionClick)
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
            WaveformEmblemIcon(tint = accent, size = 18.dp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = item.title, style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
            Text(text = item.description, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = item.actionLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                ChevronRightIcon(tint = accent, size = 14.dp)
            }
        }
    }
}
