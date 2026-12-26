package com.casipong.worshiphim.music.feature.minusone

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.audio.MinusOneReadyEntry
import com.casipong.worshiphim.music.core.domain.model.ExploreCategoryIcon
import com.casipong.worshiphim.music.core.ui.WorshipArtworkImage
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.explore.ExploreCategoryGlyph

enum class MinusOneReadyFilter(val label: String) {
    ALL("All Ready"),
    ON_DEVICE("On Device"),
    SHARED_CLOUD("Shared Cloud")
}

@Composable
internal fun MinusOneSearchAndFilters(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFilter: MinusOneReadyFilter,
    onFilterSelected: (MinusOneReadyFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val fieldBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.65f)
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fieldBg)
                .border(1.dp, border, shape)
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Search separated songs or ministries...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MinusOneReadyFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                val pillBg = if (selected) colorScheme.secondary.copy(alpha = 0.20f) else fieldBg
                val pillBorder = if (selected) colorScheme.secondary.copy(alpha = 0.65f) else border
                val textColor = if (selected) colorScheme.secondary else colorScheme.onSurfaceVariant
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, pillBorder, CircleShape)
                        .clickable { onFilterSelected(filter) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
internal fun MinusOneTrackRow(
    entry: MinusOneReadyEntry,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = when {
        isActive -> colorScheme.secondary.copy(alpha = if (glass.isDark) 0.18f else 0.14f)
        glass.isDark -> colorScheme.surfaceContainer.copy(alpha = 0.62f)
        else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = if (isActive) {
        colorScheme.secondary.copy(alpha = 0.65f)
    } else {
        colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.38f else 0.58f)
    }
    val shape = RoundedCornerShape(18.dp)
    val badgeText = if (entry.isOnDevice) {
        "On Device • ${entry.formatBadge}"
    } else {
        "Instant Cloud • ${entry.formatBadge} • 0 Quota"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtworkImage(
            artworkUrl = entry.track.artworkUrl,
            contentDescription = entry.track.title,
            accentColor = colorScheme.primary,
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = entry.track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) colorScheme.secondary else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.isOnDevice) colorScheme.secondary else colorScheme.primary,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colorScheme.secondary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            ExploreCategoryGlyph(
                icon = ExploreCategoryIcon.MUSIC_NOTE,
                tint = colorScheme.secondary,
                size = 16.dp
            )
        }
    }
}

@Composable
internal fun RefreshArcIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = this.size.minDimension * 0.11f
        drawArc(
            color = tint,
            startAngle = 35f,
            sweepAngle = 285f,
            useCenter = false,
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}
