package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun LibraryQuickAccessRow(
    recapSubtitle: String,
    onRecapClick: () -> Unit,
    onTeamLineUpClick: () -> Unit,
    onMinusOneReadyClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessPillCard(
                title = "Worship Recap",
                subtitle = recapSubtitle,
                onClick = onRecapClick,
                modifier = Modifier.weight(1f)
            )
            QuickAccessPillCard(
                title = "Team Line-Up",
                subtitle = "Sunday 9:00 AM",
                onClick = onTeamLineUpClick,
                modifier = Modifier.weight(1f)
            )
        }
        QuickAccessPillCard(
            title = "Minus-One Ready",
            subtitle = "Vocal-removed karaoke songs • Instant play (0 GPU quota)",
            onClick = onMinusOneReadyClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun QuickAccessPillCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .then(if (!glass.isDark) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        ChevronRightIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp)
    }
}
