package com.casipong.worshiphim.music.feature.onboarding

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon

@Composable
fun WelcomeHeroHeader(modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val emblemBg = colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f)
    val emblemBorder = colorScheme.primary.copy(alpha = 0.40f)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .shadow(if (glass.isDark) 16.dp else 6.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(emblemBg)
                .border(1.dp, emblemBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            WaveformEmblemIcon(tint = colorScheme.primary, size = 32.dp)
        }

        Text(
            text = "Pure Gospel & CCM.",
            style = MaterialTheme.typography.displayLarge,
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Pick the worship styles that move your spirit to personalize your spatial feed.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorshipStylePickerCard(
    styles: List<String>,
    selectedStyles: Set<String>,
    onToggleStyle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!glass.isDark) Modifier.shadow(4.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Choose 3+ Worship Styles",
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            Text(
                text = "${selectedStyles.size} selected",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.secondary
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            styles.forEach { styleName ->
                val selected = styleName in selectedStyles
                val chipBg = if (selected) {
                    colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.80f)
                } else {
                    colorScheme.background.copy(alpha = if (glass.isDark) 0.60f else 0.90f)
                }
                val chipBorder = if (selected) {
                    colorScheme.primary.copy(alpha = 0.50f)
                } else {
                    colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(chipBg)
                        .border(1.dp, chipBorder, CircleShape)
                        .clickable { onToggleStyle(styleName) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = styleName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colorScheme.primary else colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun LosslessQualityQuickPickCard(modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!glass.isDark) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Hi-Res Lossless Audio",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface
            )
            Text(
                text = "24-bit / 192kHz on Wi-Fi",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
        }
        CheckCircleIcon(tint = colorScheme.secondary, size = 20.dp)
    }
}

@Composable
private fun CheckCircleIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.width / 24f
        drawCircle(color = tint, radius = 9.5f * u, center = center)
        val check = Path().apply {
            moveTo(7.5f * u, 12.5f * u)
            lineTo(10.8f * u, 15.8f * u)
            lineTo(16.8f * u, 9.2f * u)
        }
        drawPath(
            path = check,
            color = Color(0xFF0B0D12),
            style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
