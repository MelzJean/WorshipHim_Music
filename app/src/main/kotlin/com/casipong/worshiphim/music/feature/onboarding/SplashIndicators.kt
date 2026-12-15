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
import androidx.compose.foundation.border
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

@Composable
fun AnimatedGlassLoadingBar(
    progress: Float,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color,
    borderColor: Color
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
            .height(10.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.04f, 1f))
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
                .fillMaxWidth(progress.coerceIn(0.04f, 1f))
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
    val anim1 by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar1"
    )
    val anim2 by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 180, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar2"
    )
    val anim3 by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar3"
    )

    Canvas(modifier = modifier) {
        val unitX = size.width / 120f
        val unitY = size.height / 120f
        val bars = listOf(
            Triple(14f, 18f, anim1),
            Triple(29f, 40f, anim2),
            Triple(44f, 62f, anim3),
            Triple(55.5f, 92f, 1f),
            Triple(67f, 62f, anim3),
            Triple(82f, 40f, anim2),
            Triple(97f, 18f, anim1)
        )
        bars.forEachIndexed { index, (x, baseH, scaleY) ->
            val isCenter = index == 3
            val h = baseH * scaleY * unitY
            val top = (size.height - h) / 2f
            val w = 9f * unitX
            val r = 4.5f * unitX
            drawRoundRect(
                color = if (isCenter) secondaryColor else primaryColor.copy(alpha = 0.80f + 0.20f * scaleY),
                topLeft = Offset(x * unitX, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(r, r)
            )
        }
    }
}
