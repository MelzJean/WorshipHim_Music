package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.AccentGold
import com.casipong.worshiphim.music.core.ui.theme.AccentViolet
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun NowPlayingTopBar(
    onDismiss: () -> Unit,
    onEqClick: () -> Unit,
    onCreditsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val buttonBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.60f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(buttonBg)
                .border(1.dp, border, CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            ChevronDownIcon(tint = colorScheme.onSurface)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "WORSHIPHIM AUDIO",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f)
                        else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
                    )
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .clickable(onClick = onEqClick)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GraphicEqIcon(tint = colorScheme.secondary)
                Text(
                    text = "Lossless • EQ",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.secondary
                )
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(buttonBg)
                .border(1.dp, border, CircleShape)
                .clickable(onClick = onCreditsClick),
            contentAlignment = Alignment.Center
        ) {
            MoreDotsIcon(tint = colorScheme.onSurface)
        }
    }
}

@Composable
fun DynamicMeshBackdrop(
    track: WorshipTrack,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalLiquidGlassColors.current.isDark

    Box(modifier = modifier) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = "",
            accentColor = Color(track.accentHue),
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isDark) 0.42f else 0.22f)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AccentViolet.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.10f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.15f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AccentGold.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.75f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.75f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to colorScheme.surface.copy(alpha = if (isDark) 0.60f else 0.75f),
                        0.5f to colorScheme.surface.copy(alpha = if (isDark) 0.50f else 0.70f),
                        1.0f to colorScheme.surface.copy(alpha = 0.96f)
                    )
                )
        )
    }
}
