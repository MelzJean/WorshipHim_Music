package com.casipong.worshiphim.music.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.settings.SettingsGearIcon

@Composable
fun HomeHeader(
    selectedGenre: HomeGenre,
    onGenreSelected: (HomeGenre) -> Unit,
    onToggleTheme: () -> Unit,
    onSearchClick: () -> Unit,
    onUpdatesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    hasUnreadUpdates: Boolean = false,
    hasAppUpdate: Boolean = false,
    hideEmblemForSplash: Boolean = false,
    onEmblemPositioned: (Offset, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.72f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val emblemBg = if (glass.isDark) {
                    colorScheme.primaryContainer.copy(alpha = 0.25f)
                } else {
                    colorScheme.primary.copy(alpha = 0.10f)
                }
                val emblemBorder = colorScheme.primary.copy(alpha = if (glass.isDark) 0.30f else 0.20f)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .onGloballyPositioned { coords ->
                            onEmblemPositioned(coords.positionInRoot(), coords.size.width.toFloat())
                        }
                        .graphicsLayer { alpha = if (hideEmblemForSplash) 0f else 1f }
                        .clip(RoundedCornerShape(12.dp))
                        .background(emblemBg)
                        .border(1.dp, emblemBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    WaveformEmblemIcon(tint = colorScheme.primary, size = 20.dp)
                }

                Text(
                    text = "WorshipHim Music",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleIconButton(
                    onClick = onToggleTheme
                ) {
                    ThemeModeIcon(
                        isDark = glass.isDark,
                        tint = colorScheme.secondary,
                        size = 18.dp
                    )
                }

                GlassCircleIconButton(
                    onClick = onSearchClick
                ) {
                    SearchGlyphIcon(
                        tint = colorScheme.onSurface,
                        size = 18.dp
                    )
                }

                GlassCircleIconButton(
                    onClick = onUpdatesClick
                ) {
                    NotificationBellIcon(
                        tint = colorScheme.onSurface,
                        size = 18.dp,
                        hasUnread = hasUnreadUpdates,
                        unreadColor = colorScheme.primary
                    )
                }

                GlassCircleIconButton(
                    onClick = onSettingsClick
                ) {
                    SettingsGearIcon(
                        tint = colorScheme.onSurface,
                        size = 18.dp,
                        hasUpdate = hasAppUpdate
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = HomeGenre.entries,
                key = { it.name }
            ) { genre ->
                GenrePillChip(
                    label = genre.label,
                    selected = genre == selectedGenre,
                    onClick = { onGenreSelected(genre) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
private fun GlassCircleIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GenrePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme

    val bg = when {
        selected -> colorScheme.primary
        glass.isDark -> colorScheme.surfaceContainer.copy(alpha = 0.65f)
        else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val textColor = if (selected) colorScheme.onPrimary else colorScheme.onSurface
    val borderColor = if (selected) colorScheme.primary
    else colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)

    Box(
        modifier = Modifier
            .then(if (selected) Modifier.shadow(2.dp, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1
        )
    }
}
