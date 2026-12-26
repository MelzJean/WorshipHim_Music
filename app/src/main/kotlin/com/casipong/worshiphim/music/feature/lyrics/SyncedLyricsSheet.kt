package com.casipong.worshiphim.music.feature.lyrics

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.ChevronDownIcon

@Composable
internal fun PlainLyricsPill(accentColor: Color, modifier: Modifier = Modifier) {
    Text(
        text = "Plain lyrics • timestamps not available",
        style = MaterialTheme.typography.labelSmall,
        color = accentColor,
        modifier = modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

@Composable
internal fun LyricsEmptyState(
    message: String = SyncedLyricsViewModel.EMPTY_LYRICS_MESSAGE,
    onAddClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (onAddClick != null) {
            OutlinedButton(onClick = onAddClick, shape = CircleShape) { Text("Add / Paste Lyrics") }
        }
    }
}

@Composable
internal fun EditPencilIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.82f); lineTo(w * 0.24f, h * 0.60f)
            lineTo(w * 0.68f, h * 0.16f); lineTo(w * 0.84f, h * 0.32f)
            lineTo(w * 0.40f, h * 0.76f); close()
        }
        drawPath(path, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.58f, h * 0.26f), Offset(w * 0.74f, h * 0.42f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
internal fun LyricsTopHeader(
    track: WorshipTrack,
    karaokeLabel: String,
    isKaraokeActive: Boolean,
    canToggleKaraoke: Boolean,
    onToggleKaraoke: () -> Unit,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.40f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.65f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val btnBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val pillBg = if (isKaraokeActive) colorScheme.secondary.copy(alpha = 0.20f) else btnBg
    val pillBorder = if (isKaraokeActive) colorScheme.secondary.copy(alpha = 0.65f) else btnBorder
    val pillText = when {
        !canToggleKaraoke -> colorScheme.onSurfaceVariant
        isKaraokeActive -> colorScheme.secondary
        else -> colorScheme.onSurface
    }

    Column(modifier = Modifier.fillMaxWidth().background(headerBg).statusBarsPadding().padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, btnBorder, CircleShape).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) { ChevronDownIcon(tint = colorScheme.onSurface, size = 18.dp) }

            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = track.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = track.artist, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, btnBorder, CircleShape).clickable(onClick = onEditClick),
                contentAlignment = Alignment.Center
            ) { EditPencilIcon(tint = colorScheme.onSurface, size = 18.dp) }
        }
        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = karaokeLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = pillText,
                modifier = Modifier.alpha(if (canToggleKaraoke) 1f else 0.38f).clip(CircleShape).background(pillBg)
                    .border(1.dp, pillBorder, CircleShape).clickable(enabled = canToggleKaraoke, onClick = onToggleKaraoke)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f))
    }
}
