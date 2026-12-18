package com.casipong.worshiphim.music.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
internal fun AudioDetailsAccordion(
    specs: AudioTechnicalSpecs,
    expanded: Boolean,
    copiedRecently: Boolean,
    onToggleExpand: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onCopySpecs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val bg = if (glass.isDark) colorScheme.background.copy(alpha = 0.60f)
    else colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val chevronRotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "detailsChevron")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer.copy(alpha = 0.25f))
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    InfoCircleIcon(tint = colorScheme.primary, size = 18.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Audio Details",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = specs.summaryLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(modifier = Modifier.rotate(chevronRotation)) {
                ChevronDownIcon(tint = colorScheme.onSurfaceVariant, size = 18.dp)
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpecCell("Codec & Container", specs.codecContainer, Modifier.weight(1f))
                        SpecCell("Sample Rate", specs.sampleRate, Modifier.weight(1f), colorScheme.secondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpecCell("Bitrate & Depth", specs.bitrateDepth, Modifier.weight(1f))
                        SpecCell("Duration & Era", specs.durationAndEra, Modifier.weight(1f), colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpecCell("File Size", specs.fileSize, Modifier.weight(1f))
                        SpecCell("ReplayGain", specs.replayGain, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpecCell("Tempo (BPM)", specs.tempoBpm, Modifier.weight(1f), colorScheme.primary)
                        SpecCell("Summary", specs.summaryLine, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenEqualizer)
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GraphicEqIcon(tint = colorScheme.primary, size = 15.dp)
                            Text(
                                text = "Open 15-Band EQ",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorScheme.surfaceContainerHigh)
                                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.50f), CircleShape)
                                .clickable(onClick = onCopySpecs)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CopySpecsIcon(tint = colorScheme.onSurface, size = 14.dp)
                            Text(
                                text = if (copiedRecently) "Copied" else "Copy Specs",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colorScheme.surfaceContainer.copy(alpha = 0.65f))
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
