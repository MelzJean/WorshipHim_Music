package com.casipong.worshiphim.music.feature.recap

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

@Composable
fun WorshipRecapTopBar(
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val btnBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp)
            }

            Text(
                text = "Worship Recap",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onShareClick),
                contentAlignment = Alignment.Center
            ) {
                ShareGlyphIcon(tint = colorScheme.secondary, size = 18.dp)
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
fun MonthlyHeroStatCard(
    monthLabel: String,
    totalDuration: String,
    summaryText: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val gradient = Brush.linearGradient(
        listOf(
            colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.55f),
            colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.80f else 0.92f),
            colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.55f)
        )
    )
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (glass.isDark) 16.dp else 6.dp, shape)
            .clip(shape)
            .background(gradient)
            .border(1.dp, border, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = monthLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
            color = colorScheme.secondary
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = totalDuration,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colorScheme.onSurface
            )
            Text(
                text = "in worship",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        Text(
            text = summaryText,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant
        )
    }
}
