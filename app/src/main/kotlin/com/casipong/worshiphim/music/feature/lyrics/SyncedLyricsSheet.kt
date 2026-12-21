package com.casipong.worshiphim.music.feature.lyrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
