package com.casipong.worshiphim.music.feature.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun FloatingCapsuleMiniPlayer(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val capsuleBg = if (glass.isDark) {
        Color(0xFF0E1918).copy(alpha = 0.96f)
    } else {
        colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    val border = if (glass.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        colorScheme.outlineVariant.copy(alpha = 0.60f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(capsuleBg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorshipArtwork(
                    artworkUrl = track.artworkUrl,
                    contentDescription = "${track.title} artwork",
                    accentColor = Color(track.accentHue),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedEqualizerBars(isPlaying = isPlaying)

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(colorScheme.primary)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseGlyph(
                    isPlaying = isPlaying,
                    tint = colorScheme.onPrimary,
                    size = 18.dp
                )
            }
        }

        val trackBg = if (glass.isDark) {
            colorScheme.surfaceContainerHighest
        } else {
            colorScheme.surfaceContainerHigh
        }
        val fill = colorScheme.secondary

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(fill)
            )
        }
    }
}

@Composable
fun AnimatedEqualizerBars(isPlaying: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val barColorPrimary = colorScheme.primary
    val barColorAccent = colorScheme.secondary

    val transition = rememberInfiniteTransition(label = "eqPulse")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 450),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 325, delayMillis = 150),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 400, delayMillis = 300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar3"
    )

    val heights = listOf(
        (if (isPlaying) bar1 else 0.35f) to barColorAccent,
        (if (isPlaying) bar2 else 0.55f) to barColorPrimary,
        (if (isPlaying) bar3 else 0.35f) to barColorAccent
    )

    Row(
        modifier = Modifier
            .height(14.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        heights.forEach { (heightFraction, color) ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight(heightFraction)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
