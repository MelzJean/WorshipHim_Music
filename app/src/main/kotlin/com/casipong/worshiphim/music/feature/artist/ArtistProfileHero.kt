package com.casipong.worshiphim.music.feature.artist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.ArtistProfileData
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.DarkBackground
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSecondary
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSurface
import com.casipong.worshiphim.music.core.ui.theme.DarkOnSurfaceVariant
import com.casipong.worshiphim.music.core.ui.theme.DarkSecondary
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.MoreDotsIcon

@Composable
fun ArtistProfileHero(
    profile: ArtistProfileData,
    onBackClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLiquidGlassColors.current.isDark
    val colorScheme = MaterialTheme.colorScheme
    val scrimColor = if (isDark) DarkBackground else Color(0xFF0F172A)
    val btnBg = if (isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    }
    val btnBorder = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.60f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(288.dp)
    ) {
        WorshipArtwork(
            artworkUrl = profile.heroImageUrl,
            contentDescription = "${profile.name} live on stage",
            accentColor = AccentViolet,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to scrimColor.copy(alpha = 0.30f),
                        0.45f to scrimColor.copy(alpha = 0.45f),
                        1.0f to if (isDark) DarkBackground else scrimColor.copy(alpha = 0.92f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, btnBorder, CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                ArrowBackIcon(tint = colorScheme.onSurface)
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, btnBorder, CircleShape)
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                MoreDotsIcon(tint = colorScheme.onSurface)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VerifiedBadgeIcon(
                    tint = if (isDark) DarkSecondary else AccentGold,
                    checkTint = DarkOnSecondary,
                    size = 16.dp
                )
                Text(
                    text = "VERIFIED WORSHIP MINISTRY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) DarkSecondary else AccentGold
                )
            }

            Text(
                text = profile.name,
                style = MaterialTheme.typography.displayLarge,
                color = DarkOnSurface
            )

            Text(
                text = profile.monthlyListeners,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) DarkOnSurfaceVariant else DarkOnSurface.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
internal fun AllUploadsHeaderRow(
    count: Int,
    selectedSort: ArtistSongSort,
    onSortChange: (ArtistSongSort) -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("All Uploaded Songs", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.secondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ArtistSongSort.entries.forEach { option ->
                val selected = option == selectedSort
                val bg = if (selected) colorScheme.primaryContainer.copy(alpha = 0.25f)
                else colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.90f)
                val border = if (selected) colorScheme.primary.copy(alpha = 0.45f)
                else colorScheme.outlineVariant.copy(alpha = 0.45f)
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .border(1.dp, border, CircleShape)
                        .clickable { onSortChange(option) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
