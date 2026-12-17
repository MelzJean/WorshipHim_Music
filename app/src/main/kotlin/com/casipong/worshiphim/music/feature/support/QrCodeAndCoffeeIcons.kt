package com.casipong.worshiphim.music.feature.support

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
import androidx.compose.runtime.remember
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
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

@Composable
fun QrCodeMatrixImage(
    payload: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 0
        )
        QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 0, 0, hints)
    }

    Canvas(modifier = modifier) {
        drawRect(color = Color.White)
        val cols = matrix.width
        val rows = matrix.height
        if (cols <= 0 || rows <= 0) return@Canvas
        val cellW = size.width / cols
        val cellH = size.height / rows
        for (y in 0 until rows) {
            for (x in 0 until cols) {
                if (matrix.get(x, y)) {
                    drawRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(x * cellW, y * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun CoffeeCupIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 8f * u),
            size = Size(12f * u, 9f * u),
            cornerRadius = CornerRadius(2.5f * u),
            style = stroke
        )
        val handle = Path().apply {
            moveTo(16f * u, 9.5f * u)
            lineTo(18.5f * u, 9.5f * u)
            cubicTo(20f * u, 9.5f * u, 20f * u, 14f * u, 18.5f * u, 14f * u)
            lineTo(16f * u, 14f * u)
        }
        drawPath(handle, color = tint, style = stroke)
        drawLine(tint, Offset(4f * u, 20f * u), Offset(18f * u, 20f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(8f * u, 4f * u), Offset(8f * u, 5.8f * u), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(12f * u, 3.5f * u), Offset(12f * u, 5.8f * u), stroke.width, StrokeCap.Round)
    }
}

@Composable
fun QrCodeBadgeIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, Offset(3.5f * u, 3.5f * u), Size(7f * u, 7f * u), CornerRadius(1.5f * u), style = stroke)
        drawRoundRect(tint, Offset(13.5f * u, 3.5f * u), Size(7f * u, 7f * u), CornerRadius(1.5f * u), style = stroke)
        drawRoundRect(tint, Offset(3.5f * u, 13.5f * u), Size(7f * u, 7f * u), CornerRadius(1.5f * u), style = stroke)
        drawRect(tint, Offset(14f * u, 14f * u), Size(2.5f * u, 2.5f * u))
        drawRect(tint, Offset(18f * u, 14f * u), Size(2.5f * u, 2.5f * u))
        drawRect(tint, Offset(14f * u, 18f * u), Size(2.5f * u, 2.5f * u))
        drawRect(tint, Offset(18f * u, 18f * u), Size(2.5f * u, 2.5f * u))
    }
}

@Composable
fun CopyGlyphIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, Offset(8f * u, 8f * u), Size(11f * u, 12f * u), CornerRadius(2f * u), style = stroke)
        val back = Path().apply {
            moveTo(6f * u, 16f * u)
            lineTo(5f * u, 16f * u)
            lineTo(5f * u, 5f * u)
            lineTo(15f * u, 5f * u)
            lineTo(15f * u, 6f * u)
        }
        drawPath(back, color = tint, style = stroke)
    }
}

@Composable
fun CheckGlyphIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(5f * u, 12.5f * u)
            lineTo(10f * u, 17.5f * u)
            lineTo(19.5f * u, 7f * u)
        }
        drawPath(path, color = tint, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun HeartFilledIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(12f * u, 20.5f * u)
            cubicTo(4f * u, 15f * u, 2.5f * u, 10.5f * u, 2.5f * u, 7.5f * u)
            cubicTo(2.5f * u, 4.8f * u, 4.7f * u, 3f * u, 7.2f * u, 3f * u)
            cubicTo(9.1f * u, 3f * u, 10.9f * u, 4f * u, 12f * u, 5.7f * u)
            cubicTo(13.1f * u, 4f * u, 14.9f * u, 3f * u, 16.8f * u, 3f * u)
            cubicTo(19.3f * u, 3f * u, 21.5f * u, 4.8f * u, 21.5f * u, 7.5f * u)
            cubicTo(21.5f * u, 10.5f * u, 20f * u, 15f * u, 12f * u, 20.5f * u)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
internal fun CoffeeTopBar(onDismiss: () -> Unit) {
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
                modifier = Modifier.size(36.dp).clip(CircleShape).background(btnBg).border(1.dp, border, CircleShape).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) { ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp) }

            Text("Buy Me a Coffee", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.85f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CoffeeCupIcon(tint = colorScheme.secondary, size = 14.dp)
                Text("Free App", style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            }
        }
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.30f))
    }
}
