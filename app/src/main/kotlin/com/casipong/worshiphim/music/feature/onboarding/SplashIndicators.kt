package com.casipong.worshiphim.music.feature.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AnimatedGlassLoadingBar(
    progress: Float,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    val shimmerTransition = rememberInfiniteTransition(label = "loadingShimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(primaryColor, secondaryColor, primaryColor)
                    )
                )
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
        ) {
            val highlightWidth = size.width * 0.35f
            val startX = (size.width + highlightWidth) * shimmerX - highlightWidth
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    startX = startX,
                    endX = startX + highlightWidth
                )
            )
        }
    }
}

@Composable
fun AnimatedSanctuaryWaveform(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "splashWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        val unitX = size.width / 120f
        val unitY = size.height / 120f
        val baseHeights = listOf(28f, 52f, 74f, 96f, 74f, 52f, 28f)
        val xPositions = listOf(14f, 29f, 44f, 55.5f, 67f, 82f, 97f)
        val phaseOffsets = listOf(0.0f, 1.1f, 2.3f, 0.6f, 3.2f, 1.9f, 4.1f)
        val minScale = 0.35f
        val maxScale = 1.0f

        baseHeights.forEachIndexed { index, baseH ->
            val raw = (sin(phase + phaseOffsets[index]) + 1f) * 0.5f
            val eased = FastOutSlowInEasing.transform(raw)
            val scaleY = minScale + (maxScale - minScale) * eased
            val h = baseH * scaleY * unitY
            val top = (size.height - h) / 2f
            val w = 9f * unitX
            val r = 4.5f * unitX
            val isCenter = index == 3
            drawRoundRect(
                color = if (isCenter) secondaryColor else primaryColor.copy(alpha = 0.78f + 0.22f * eased),
                topLeft = Offset(xPositions[index] * unitX, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(r, r)
            )
        }
    }
}
