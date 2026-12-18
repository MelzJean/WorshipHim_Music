package com.casipong.worshiphim.music.feature.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AnimatedEqualizerBars
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun LyricsFloatingPill(
    track: WorshipTrack,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onPillClick: () -> Unit,
    modifier: Modifier = Modifier,
    opaqueSurface: Boolean = false
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = when {
        opaqueSurface && glass.isDark -> colorScheme.surfaceContainerHigh.copy(alpha = 0.98f)
        opaqueSurface -> colorScheme.surfaceContainerLowest.copy(alpha = 0.98f)
        glass.isDark -> colorScheme.surfaceContainer.copy(alpha = 0.80f)
        else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val pillBorder = when {
        opaqueSurface && glass.isDark -> Color.White.copy(alpha = 0.12f)
        else -> colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.60f)
    }
    val totalSeconds = 292
    val currentSeconds = (progress.coerceIn(0f, 1f) * totalSeconds).toInt()
    val timeText = "%02d:%02d / %02d:%02d".format(
        currentSeconds / 60,
        currentSeconds % 60,
        totalSeconds / 60,
        totalSeconds % 60
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .shadow(if (glass.isDark) 16.dp else 8.dp, CircleShape)
            .clip(CircleShape)
            .background(pillBg)
            .border(
                1.dp,
                pillBorder,
                CircleShape
            )
            .clickable(onClick = onPillClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurfaceVariant
            )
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
}
