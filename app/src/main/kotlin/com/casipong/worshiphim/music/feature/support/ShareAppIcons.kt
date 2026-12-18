package com.casipong.worshiphim.music.feature.support

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon

@Composable
internal fun ShareAppTopBar(
    versionTag: String,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) colorScheme.surface.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
    val btnBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(modifier = Modifier.fillMaxWidth().background(headerBg).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) { ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp) }

            Text("Share This App", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.85f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(versionTag, style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            }
        }
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.30f))
    }
}

@Composable
internal fun SmsBubbleIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(4f * u, 5f * u)
            lineTo(20f * u, 5f * u)
            lineTo(20f * u, 16f * u)
            lineTo(8f * u, 16f * u)
            lineTo(4f * u, 20f * u)
            close()
        }
        drawPath(path, color = tint, style = stroke)
        drawLine(tint, Offset(8f * u, 9.5f * u), Offset(16f * u, 9.5f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(8f * u, 12.5f * u), Offset(13f * u, 12.5f * u), stroke.width, StrokeCap.Round)
    }
}

@Composable
internal fun ChatDotsIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, Offset(3.5f * u, 4.5f * u), Size(17f * u, 12.5f * u), CornerRadius(3f * u), style = stroke)
        drawLine(tint, Offset(7f * u, 17f * u), Offset(5f * u, 20.5f * u), stroke.width, StrokeCap.Round)
        drawCircle(tint, radius = 1.1f * u, center = Offset(8.5f * u, 10.8f * u))
        drawCircle(tint, radius = 1.1f * u, center = Offset(12f * u, 10.8f * u))
        drawCircle(tint, radius = 1.1f * u, center = Offset(15.5f * u, 10.8f * u))
    }
}

@Composable
internal fun MailEnvelopeIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, Offset(3.5f * u, 5.5f * u), Size(17f * u, 13f * u), CornerRadius(2.5f * u), style = stroke)
        val flap = Path().apply {
            moveTo(4.2f * u, 6.5f * u)
            lineTo(12f * u, 12.5f * u)
            lineTo(19.8f * u, 6.5f * u)
        }
        drawPath(flap, color = tint, style = stroke)
    }
}

@Composable
internal fun EditNoteIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(4f * u, 7f * u), Offset(13f * u, 7f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(4f * u, 11.5f * u), Offset(11f * u, 11.5f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(4f * u, 16f * u), Offset(9f * u, 16f * u), stroke.width, StrokeCap.Round)
        val pen = Path().apply {
            moveTo(13.5f * u, 17.5f * u)
            lineTo(19.5f * u, 11.5f * u)
            lineTo(21f * u, 13f * u)
            lineTo(15f * u, 19f * u)
            lineTo(13f * u, 19.5f * u)
            close()
        }
        drawPath(pen, color = tint, style = stroke)
    }
}

@Composable
internal fun CheckCircleIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = stroke)
        val check = Path().apply {
            moveTo(8.5f * u, 12.2f * u)
            lineTo(11f * u, 14.8f * u)
            lineTo(15.8f * u, 9.5f * u)
        }
        drawPath(check, color = tint, style = stroke)
    }
}

internal fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}
