package com.casipong.worshiphim.music.feature.lyrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon

private val LRC_TAG_REGEX = Regex("""\[\d{1,3}:\d{2}(?:\.\d{1,3})?\]\s*""")

@Composable
internal fun LyricsEditorHeader(
    songTitle: String,
    artistName: String,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.80f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val btnBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val subtitle = if (artistName.isNotBlank()) "$songTitle • $artistName" else songTitle

    Column(modifier = Modifier.fillMaxWidth().background(headerBg).statusBarsPadding().padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, btnBorder, CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp) }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Edit Lyrics", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Box(
                modifier = Modifier.clip(CircleShape).background(colorScheme.primary).clickable(onClick = onSave).padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Save", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colorScheme.onPrimary)
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f))
    }
}

@Composable
internal fun LyricsFormatModeToggle(
    isLrcMode: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val trackBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Row(
        modifier = Modifier.fillMaxWidth().clip(CircleShape).background(trackBg).border(1.dp, border, CircleShape).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ModeSegmentChip("LRC [mm:ss.xx]", selected = isLrcMode, onClick = { onModeChange(true) }, modifier = Modifier.weight(1f))
        ModeSegmentChip("Plain Text", selected = !isLrcMode, onClick = { onModeChange(false) }, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ModeSegmentChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
internal fun LyricsToolbarRow(
    formattedTimestamp: String,
    onInsertTimestamp: () -> Unit,
    onCleanLines: () -> Unit,
    onClear: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    val pillBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colorScheme.secondaryContainer.copy(alpha = 0.30f))
                .border(1.dp, colorScheme.secondary.copy(alpha = 0.45f), CircleShape)
                .clickable(onClick = onInsertTimestamp)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClockGlyph(tint = colorScheme.secondary)
            Text(text = "+ $formattedTimestamp", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colorScheme.secondary)
        }

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .border(1.dp, pillBorder, CircleShape)
                .clickable(onClick = onCleanLines)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Clean Lines", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
        }

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .border(1.dp, pillBorder, CircleShape)
                .clickable(onClick = onClear)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Clear", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ClockGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val stroke = 1.6.dp.toPx()
        drawCircle(color = tint, radius = size.minDimension * 0.42f, style = Stroke(width = stroke))
        val c = Offset(size.width / 2f, size.height / 2f)
        drawLine(tint, c, Offset(c.x, c.y - size.height * 0.22f), stroke, StrokeCap.Round)
        drawLine(tint, c, Offset(c.x + size.width * 0.18f, c.y), stroke, StrokeCap.Round)
    }
}

internal fun formatLrcTimestamp(positionMs: Long): String {
    val safeMs = positionMs.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    val centis = (safeMs % 1000L) / 10L
    return "[%02d:%02d.%02d]".format(mins, secs, centis)
}

internal fun cleanLyricLines(raw: String, stripTimestamps: Boolean): String = raw
    .lineSequence()
    .map { line ->
        val trimmed = line.trim()
        if (stripTimestamps) trimmed.replace(LRC_TAG_REGEX, "").trim() else trimmed
    }
    .filter { it.isNotEmpty() }
    .joinToString("\n")

internal fun countLyricLines(raw: String): Int =
    raw.lineSequence().count { it.trim().isNotEmpty() }
