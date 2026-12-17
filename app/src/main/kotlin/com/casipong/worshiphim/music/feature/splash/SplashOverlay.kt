package com.casipong.worshiphim.music.feature.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.feature.onboarding.AnimatedGlassLoadingBar
import com.casipong.worshiphim.music.feature.onboarding.AnimatedSanctuaryWaveform
import kotlinx.coroutines.delay

private val SplashOverlayBg = Color(0xFF0B1010)
private val StartEmblemSize = 72.dp
private val EndEmblemSize = 34.dp
private const val PULSE_HOLD_MS = 140L
private const val DOCK_DURATION_MS = 200

@Composable
fun SplashOverlay(
    targetBadgeBounds: Pair<Offset, Float>?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var loadingStarted by remember { mutableStateOf(false) }
    var startDocking by remember { mutableStateOf(false) }

    val animatedProgress by animateFloatAsState(
        targetValue = if (loadingStarted) 1f else 0.25f,
        animationSpec = tween(durationMillis = PULSE_HOLD_MS.toInt(), easing = FastOutSlowInEasing),
        label = "splashLoadingProgress"
    )
    val dockProgress by animateFloatAsState(
        targetValue = if (startDocking) 1f else 0f,
        animationSpec = tween(durationMillis = DOCK_DURATION_MS, easing = FastOutSlowInEasing),
        label = "splashDockProgress"
    )

    LaunchedEffect(Unit) {
        loadingStarted = true
        delay(PULSE_HOLD_MS)
        startDocking = true
        delay(DOCK_DURATION_MS.toLong())
        onFinished()
    }

    val density = LocalDensity.current
    val startSizePx = with(density) { StartEmblemSize.toPx() }
    val textTopGapPx = with(density) { 20.dp.toPx() }
    val endScale = EndEmblemSize.value / StartEmblemSize.value
    val currentScale = 1f + (endScale - 1f) * dockProgress
    val overlayAlpha = (1f - dockProgress).coerceIn(0f, 1f)
    val contentFadeAlpha = (1f - dockProgress * 1.6f).coerceIn(0f, 1f)
    val emblemAlpha = if (dockProgress > 0.78f) {
        (1f - (dockProgress - 0.78f) / 0.22f).coerceIn(0f, 1f)
    } else {
        1f
    }

    val colorScheme = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val startCenter = Offset(widthPx / 2f, heightPx / 2f)
        val targetCenter = targetBadgeBounds?.let { (topLeft, sizePx) ->
            Offset(topLeft.x + sizePx / 2f, topLeft.y + sizePx / 2f)
        } ?: with(density) { Offset(34.dp.toPx(), 64.dp.toPx()) }

        val deltaX = (targetCenter.x - startCenter.x) * dockProgress
        val deltaY = (targetCenter.y - startCenter.y) * dockProgress

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = overlayAlpha }
                .background(SplashOverlayBg)
        )

        Text(
            text = "WorshipHim Music",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationY = startCenter.y + startSizePx / 2f + textTopGapPx
                    alpha = contentFadeAlpha
                }
        )

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(StartEmblemSize)
                .graphicsLayer {
                    translationX = deltaX
                    translationY = deltaY
                    scaleX = currentScale
                    scaleY = currentScale
                    alpha = emblemAlpha
                }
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

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 48.dp)
                .graphicsLayer { alpha = contentFadeAlpha }
        ) {
            AnimatedGlassLoadingBar(
                progress = animatedProgress,
                primaryColor = colorScheme.primary,
                secondaryColor = colorScheme.secondary,
                trackColor = colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
            )
        }
    }
}
