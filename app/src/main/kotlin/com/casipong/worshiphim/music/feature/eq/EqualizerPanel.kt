package com.casipong.worshiphim.music.feature.eq

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.EqFrequencies
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun FrequencyCurvePanel(
    bands: List<Int>,
    isEqEnabled: Boolean,
    readoutText: String,
    onBandChange: (index: Int, value: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val panelBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = modifier.fillMaxWidth().shadow(if (glass.isDark) 16.dp else 6.dp, shape)
            .clip(shape).background(panelBg)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Frequency Curve", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            Text(readoutText, style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(220.dp).alpha(if (isEqEnabled) 1f else 0.45f),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom
        ) {
            bands.forEachIndexed { index, value ->
                val fillColor = if (index in 7..11) colorScheme.secondary else colorScheme.primary
                EqVerticalBar(value = value, fillColor = fillColor, onValueChange = { onBandChange(index, it) }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = 0.30f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(0, 4, 8, 11, 14).forEach { idx ->
                    Text(EqFrequencies.labels[idx], style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("-12dB", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text("0", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text("+12dB", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EqVerticalBar(value: Int, fillColor: Color, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val fraction = ((value.coerceIn(-12, 12) + 12) / 24f)
    val animatedFraction by animateFloatAsState(targetValue = fraction, label = "eqBand")
    Box(
        modifier = modifier.clip(CircleShape).background(colorScheme.surfaceContainerHighest.copy(alpha = 0.60f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.height > 0) onValueChange(yToDb(offset.y, size.height.toFloat()))
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    if (size.height > 0) onValueChange(yToDb(change.position.y, size.height.toFloat()))
                }
            }
            .padding(2.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(animatedFraction.coerceIn(0.02f, 1f)).clip(CircleShape).background(fillColor))
    }
}

private fun yToDb(y: Float, height: Float): Int {
    val ratio = (1f - (y / height)).coerceIn(0f, 1f)
    return (-12 + (ratio * 24f)).toInt().coerceIn(-12, 12)
}
