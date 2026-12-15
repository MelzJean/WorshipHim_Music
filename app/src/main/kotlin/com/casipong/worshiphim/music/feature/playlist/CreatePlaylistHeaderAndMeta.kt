package com.casipong.worshiphim.music.feature.playlist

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.PlaylistVisibility
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WorshipArtwork

@Composable
fun PlaylistMetadataSection(
    coverUrl: String,
    accentHue: Long,
    title: String,
    notes: String,
    visibility: PlaylistVisibility,
    onCycleCover: () -> Unit,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onVisibilityChange: (PlaylistVisibility) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .shadow(if (glass.isDark) 20.dp else 10.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, border, RoundedCornerShape(20.dp))
                .clickable(onClick = onCycleCover)
        ) {
            WorshipArtwork(
                artworkUrl = coverUrl,
                contentDescription = "Playlist cover preview",
                accentColor = Color(accentHue),
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainer.copy(alpha = 0.85f))
                    .border(1.dp, border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                EditPencilIcon(tint = colorScheme.onSurface, size = 16.dp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!glass.isDark) Modifier.shadow(3.dp, cardShape) else Modifier)
                .clip(cardShape)
                .background(cardBg)
                .border(1.dp, border, cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SetlistTextField(
                label = "Setlist Name",
                value = title,
                placeholder = "Enter setlist title...",
                onValueChange = onTitleChange
            )

            SetlistTextField(
                label = "Notes / Worship Theme",
                value = notes,
                placeholder = "Add scripture or Sunday line-up notes...",
                onValueChange = onNotesChange
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Visibility & Team Sync",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlaylistVisibility.entries.forEach { option ->
                        val selected = option == visibility
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) colorScheme.primary
                                    else colorScheme.background.copy(alpha = if (glass.isDark) 0.60f else 0.90f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) colorScheme.primary else border,
                                    CircleShape
                                )
                                .clickable { onVisibilityChange(option) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetlistTextField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val fieldBg = if (glass.isDark) {
        colorScheme.background.copy(alpha = 0.60f)
    } else {
        colorScheme.surfaceContainerLow
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(fieldBg)
                .border(1.dp, border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EditPencilIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(4f * u, 20f * u)
            lineTo(8f * u, 19f * u)
            lineTo(19f * u, 8f * u)
            lineTo(16f * u, 5f * u)
            lineTo(5f * u, 16f * u)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
