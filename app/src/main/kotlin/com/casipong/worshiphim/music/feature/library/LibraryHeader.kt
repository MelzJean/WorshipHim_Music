package com.casipong.worshiphim.music.feature.library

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.LibraryFilter
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.ThemeModeIcon
import com.casipong.worshiphim.music.core.ui.components.rememberHasAppUpdate
import com.casipong.worshiphim.music.feature.settings.SettingsGearIcon

@Composable
internal fun LibraryHeader(
    selectedFilter: LibraryFilter,
    onFilterSelected: (LibraryFilter) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddPlaylistClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineLarge,
                color = colorScheme.onSurface
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.70f else 0.90f))
                        .border(
                            1.dp,
                            colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f),
                            CircleShape
                        )
                        .clickable(onClick = onToggleTheme),
                    contentAlignment = Alignment.Center
                ) {
                    ThemeModeIcon(
                        isDark = glass.isDark,
                        tint = colorScheme.secondary,
                        size = 18.dp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.70f else 0.90f))
                        .border(
                            1.dp,
                            colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f),
                            CircleShape
                        )
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    SettingsGearIcon(
                        tint = colorScheme.onSurface,
                        size = 18.dp,
                        hasUpdate = rememberHasAppUpdate()
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.70f else 0.90f))
                        .border(
                            1.dp,
                            colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f),
                            CircleShape
                        )
                        .clickable(onClick = onAddPlaylistClick),
                    contentAlignment = Alignment.Center
                ) {
                    PlusIcon(tint = colorScheme.onSurface, size = 18.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = LibraryFilter.entries,
                key = { it.name }
            ) { filter ->
                LibraryFilterChip(
                    label = filter.label,
                    selected = filter == selectedFilter,
                    onClick = { onFilterSelected(filter) }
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
