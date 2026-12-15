package com.casipong.worshiphim.music.feature.playlist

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.SuggestedWorshipSong
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.library.PlusIcon

@Composable
fun QuickAddSongsSection(
    songs: List<SuggestedWorshipSong>,
    selectedSongIds: Set<String>,
    onToggleSong: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Quick-Add Worship Songs",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            songs.forEach { song ->
                SuggestedSongRow(
                    song = song,
                    isAdded = song.id in selectedSongIds,
                    onToggle = { onToggleSong(song.id) }
                )
            }
        }
    }
}

@Composable
private fun SuggestedSongRow(
    song: SuggestedWorshipSong,
    isAdded: Boolean,
    onToggle: () -> Unit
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
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!glass.isDark) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .clickable(onClick = onToggle)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorshipArtwork(
            artworkUrl = song.track.artworkUrl,
            contentDescription = song.track.title,
            accentColor = Color(song.track.accentHue),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = song.track.title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.track.artist,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val btnBg = if (isAdded) {
            colorScheme.primary
        } else {
            colorScheme.background.copy(alpha = if (glass.isDark) 0.70f else 0.90f)
        }
        val btnBorder = if (isAdded) colorScheme.primary else border

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(btnBg)
                .border(1.dp, btnBorder, CircleShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (isAdded) {
                CheckGlyphIcon(tint = colorScheme.onPrimary, size = 18.dp)
            } else {
                PlusIcon(tint = colorScheme.onSurface, size = 18.dp)
            }
        }
    }
}

@Composable
private fun CheckGlyphIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(5.5f * u, 12.5f * u)
            lineTo(10f * u, 17f * u)
            lineTo(18.5f * u, 8f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
