package com.casipong.worshiphim.music.feature.playlist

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.PlaylistDetailData
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.library.DownloadDoneIcon
import com.casipong.worshiphim.music.feature.player.MoreDotsIcon
import com.casipong.worshiphim.music.feature.player.ShuffleIcon

@Composable
fun PlaylistStickyTopBar(
    onBackClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.55f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }
    val btnBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                ArrowBackIcon(tint = colorScheme.onSurface)
            }

            Text(
                text = "Curated Worship Playlist",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                MoreDotsIcon(tint = colorScheme.onSurface)
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
fun PlaylistHeroHeader(
    detail: PlaylistDetailData,
    isSavedOffline: Boolean,
    onToggleSaved: () -> Unit,
    onOpenQueue: () -> Unit,
    onShuffleClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WorshipArtwork(
            artworkUrl = detail.coverUrl,
            contentDescription = "${detail.title} cover",
            accentColor = Color(detail.accentHue),
            modifier = Modifier
                .size(208.dp)
                .shadow(if (glass.isDark) 20.dp else 10.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, border, RoundedCornerShape(28.dp))
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = detail.title,
                style = MaterialTheme.typography.headlineLarge,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = detail.metaLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, border, CircleShape)
                        .clickable(onClick = onToggleSaved)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DownloadDoneIcon(
                        tint = if (isSavedOffline) colorScheme.secondary else colorScheme.onSurfaceVariant,
                        size = 16.dp
                    )
                    Text(
                        text = if (isSavedOffline) "Saved" else "Save",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSavedOffline) colorScheme.secondary else colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, border, CircleShape)
                        .clickable(onClick = onOpenQueue),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Q",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, border, CircleShape)
                        .clickable(onClick = onShuffleClick),
                    contentAlignment = Alignment.Center
                ) {
                    ShuffleIcon(tint = colorScheme.onSurface)
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(colorScheme.primary)
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center
                ) {
                    PlayPauseGlyph(isPlaying = false, tint = colorScheme.onPrimary, size = 22.dp)
                }
            }
        }
    }
}
