package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun SongCreditsTopBar(
    onBackClick: () -> Unit,
    onOpenLyricsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.65f)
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
                text = "Credits & Story",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onOpenLyricsClick),
                contentAlignment = Alignment.Center
            ) {
                LyricsNoteIcon(tint = colorScheme.primary, size = 18.dp)
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreditsTrackHeader(
    track: WorshipTrack,
    onArtistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WorshipArtwork(
            artworkUrl = track.artworkUrl,
            contentDescription = track.title,
            accentColor = Color(track.accentHue),
            modifier = Modifier
                .size(80.dp)
                .shadow(if (glass.isDark) 16.dp else 6.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, border, RoundedCornerShape(16.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onArtistClick)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CreditBadgePill(
                    text = "24-bit / 192kHz",
                    textColor = colorScheme.secondary,
                    bgColor = colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.75f)
                )
                CreditBadgePill(
                    text = "74 BPM",
                    textColor = colorScheme.onSurfaceVariant,
                    bgColor = colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.70f else 0.90f)
                )
            }
        }
    }
}

@Composable
fun ScriptureStoryCard(modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val gradient = Brush.linearGradient(
        listOf(
            colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.20f else 0.45f),
            colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.75f else 0.92f)
        )
    )
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(gradient)
            .border(1.dp, border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Scripture & Worship Story",
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )
        Text(
            text = "“Because of the Lord’s great love we are not consumed, for his compassions never fail. They are new every morning; great is your faithfulness.”",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )
        Text(
            text = "Lamentations 3:22–23",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = colorScheme.secondary
        )
    }
}

@Composable
private fun CreditBadgePill(text: String, textColor: Color, bgColor: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = textColor
        )
    }
}

@Composable
private fun LyricsNoteIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        listOf(6f to 16f, 10.5f to 20f, 15f to 14f).forEach { (y, endX) ->
            drawLine(tint, androidx.compose.ui.geometry.Offset(4f * u, y * u), androidx.compose.ui.geometry.Offset(endX * u, y * u), stroke, StrokeCap.Round)
        }
        drawCircle(tint, radius = 2.2f * u, center = androidx.compose.ui.geometry.Offset(17.5f * u, 17.5f * u))
    }
}
