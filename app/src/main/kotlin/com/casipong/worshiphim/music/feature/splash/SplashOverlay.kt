package com.casipong.worshiphim.music.feature.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.feature.onboarding.AnimatedSanctuaryWaveform
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val SplashOverlayBg = Color(0xFF0B1010)
private val StartEmblemSize = 72.dp
private val EndEmblemSize = 34.dp
private const val PULSE_HOLD_MS = 350L
private const val DOCK_DURATION_MS = 380

@Composable
fun SplashOverlay(
    targetBadgeBounds: Pair<Offset, Float>?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var startDocking by remember { mutableStateOf(false) }

    val dockProgress by animateFloatAsState(
        targetValue = if (startDocking) 1f else 0f,
        animationSpec = tween(durationMillis = DOCK_DURATION_MS, easing = FastOutSlowInEasing),
        label = "splashDockProgress"
    )

    LaunchedEffect(Unit) {
        delay(PULSE_HOLD_MS)
        startDocking = true
        delay(DOCK_DURATION_MS.toLong())
        onFinished()
    }

    val density = LocalDensity.current
    val startSizePx = with(density) { StartEmblemSize.toPx() }
    val endScale = EndEmblemSize.value / StartEmblemSize.value
    val currentScale = 1f + (endScale - 1f) * dockProgress
    val overlayAlpha = (1f - dockProgress).coerceIn(0f, 1f)
    val emblemAlpha = if (dockProgress > 0.78f) {
        (1f - (dockProgress - 0.78f) / 0.22f).coerceIn(0f, 1f)
    } else {
        1f
    }

    val startCenter = Offset(containerSize.width / 2f, containerSize.height / 2f)
    val targetCenter = targetBadgeBounds?.let { (topLeft, sizePx) ->
        Offset(topLeft.x + sizePx / 2f, topLeft.y + sizePx / 2f)
    } ?: with(density) { Offset(34.dp.toPx(), 64.dp.toPx()) }

    val currentCenterX = startCenter.x + (targetCenter.x - startCenter.x) * dockProgress
    val currentCenterY = startCenter.y + (targetCenter.y - startCenter.y) * dockProgress
    val offsetX = (currentCenterX - startSizePx / 2f).roundToInt()
    val offsetY = (currentCenterY - startSizePx / 2f).roundToInt()

    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(overlayAlpha)
                .background(SplashOverlayBg)
        )

        if (containerSize != IntSize.Zero) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(StartEmblemSize)
                    .scale(currentScale)
                    .alpha(emblemAlpha)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colorScheme.surfaceContainer.copy(alpha = 0.85f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedSanctuaryWaveform(
                    primaryColor = colorScheme.primary,
                    secondaryColor = colorScheme.secondary,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
    }
}
