package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

@Composable
internal fun CreditsBookIcon(tint: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            quadraticTo(w * 0.30f, h * 0.20f, w * 0.14f, h * 0.26f)
            lineTo(w * 0.14f, h * 0.78f)
            quadraticTo(w * 0.30f, h * 0.72f, w * 0.50f, h * 0.80f)
            quadraticTo(w * 0.70f, h * 0.72f, w * 0.86f, h * 0.78f)
            lineTo(w * 0.86f, h * 0.26f)
            quadraticTo(w * 0.70f, h * 0.20f, w * 0.50f, h * 0.28f)
            moveTo(w * 0.50f, h * 0.28f)
            lineTo(w * 0.50f, h * 0.80f)
        }
        drawPath(path, tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun AlbumDiscIcon(tint: Color, size: Dp = 16.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val s = this.size.minDimension * 0.10f
        drawCircle(tint, radius = r * 0.82f, style = Stroke(width = s))
        drawCircle(tint, radius = r * 0.24f, style = Stroke(width = s))
    }
}

@Composable
internal fun GenreTagIcon(tint: Color, size: Dp = 16.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.10f
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.18f)
            lineTo(w * 0.52f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.84f)
            lineTo(w * 0.18f, h * 0.52f)
            close()
        }
        drawPath(path, tint, style = Stroke(width = s, join = StrokeJoin.Round))
        drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.34f, h * 0.34f))
    }
}

@Composable
internal fun TeamGroupsIcon(tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.32f), style = Stroke(width = s))
        drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.22f, h * 0.40f), style = Stroke(width = s))
        drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.78f, h * 0.40f), style = Stroke(width = s))
        val arch = Path().apply {
            moveTo(w * 0.28f, h * 0.78f)
            quadraticTo(w * 0.50f, h * 0.54f, w * 0.72f, h * 0.78f)
        }
        drawPath(arch, tint, style = Stroke(width = s, cap = StrokeCap.Round))
    }
}

@Composable
internal fun PlayNextIcon(tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.68f, h * 0.28f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.52f, h * 0.50f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.46f, h * 0.72f), s, StrokeCap.Round)
        val play = Path().apply {
            moveTo(w * 0.62f, h * 0.48f)
            lineTo(w * 0.86f, h * 0.63f)
            lineTo(w * 0.62f, h * 0.78f)
            close()
        }
        drawPath(play, tint)
    }
}

@Composable
internal fun QueueAddListIcon(tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.68f, h * 0.30f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.52f), Offset(w * 0.68f, h * 0.52f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.74f), Offset(w * 0.48f, h * 0.74f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.64f, h * 0.72f), Offset(w * 0.88f, h * 0.72f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.76f, h * 0.60f), Offset(w * 0.76f, h * 0.84f), s, StrokeCap.Round)
    }
}

@Composable
internal fun PersonArtistIcon(tint: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.10f
        drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.34f), style = Stroke(width = s))
        val shoulders = Path().apply {
            moveTo(w * 0.22f, h * 0.82f)
            quadraticTo(w * 0.50f, h * 0.56f, w * 0.78f, h * 0.82f)
        }
        drawPath(shoulders, tint, style = Stroke(width = s, cap = StrokeCap.Round))
    }
}

@Composable
internal fun InfoCircleIcon(tint: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        drawCircle(tint, radius = w * 0.40f, style = Stroke(width = s))
        drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.32f))
        drawLine(tint, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.50f, h * 0.70f), s, StrokeCap.Round)
    }
}

@Composable
internal fun CopySpecsIcon(tint: Color, size: Dp = 15.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.10f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.30f, h * 0.30f),
            size = Size(w * 0.52f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = s)
        )
        val back = Path().apply {
            moveTo(w * 0.20f, h * 0.68f)
            lineTo(w * 0.20f, h * 0.20f)
            lineTo(w * 0.66f, h * 0.20f)
        }
        drawPath(back, tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun CheckCircleIcon(tint: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.10f
        drawCircle(tint, radius = w * 0.40f, style = Stroke(width = s))
        val check = Path().apply {
            moveTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.66f)
            lineTo(w * 0.70f, h * 0.36f)
        }
        drawPath(check, tint, style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
