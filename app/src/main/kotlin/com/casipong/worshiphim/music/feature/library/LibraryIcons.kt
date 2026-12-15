package com.casipong.worshiphim.music.feature.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun PlusIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        drawLine(tint, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), stroke, StrokeCap.Round)
        drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), stroke, StrokeCap.Round)
    }
}

@Composable
fun DownloadDoneIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        val check = Path().apply {
            moveTo(5.5f * u, 11.5f * u)
            lineTo(10f * u, 16f * u)
            lineTo(18.5f * u, 7.5f * u)
        }
        drawPath(check, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(5f * u, 19.5f * u), Offset(19f * u, 19.5f * u), stroke, StrokeCap.Round)
    }
}

@Composable
fun ChevronRightIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path().apply {
            moveTo(9f * u, 6f * u)
            lineTo(15f * u, 12f * u)
            lineTo(9f * u, 18f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun DragHandleIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        drawLine(tint, Offset(5f * u, 9.5f * u), Offset(19f * u, 9.5f * u), stroke, StrokeCap.Round)
        drawLine(tint, Offset(5f * u, 14.5f * u), Offset(19f * u, 14.5f * u), stroke, StrokeCap.Round)
    }
}

@Composable
fun FolderOpenIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 2.dp.toPx()
        val folder = Path().apply {
            moveTo(3.5f * u, 6.5f * u)
            lineTo(9.5f * u, 6.5f * u)
            lineTo(11.5f * u, 9f * u)
            lineTo(20.5f * u, 9f * u)
            lineTo(20.5f * u, 18.5f * u)
            lineTo(3.5f * u, 18.5f * u)
            close()
        }
        drawPath(folder, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
