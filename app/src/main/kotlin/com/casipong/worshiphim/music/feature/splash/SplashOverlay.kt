package com.casipong.worshiphim.music.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.R
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.feature.onboarding.AnimatedGlassLoadingBar
import com.casipong.worshiphim.music.feature.onboarding.AnimatedSanctuaryWaveform
import kotlinx.coroutines.delay

private val SplashOverlayBg = Color(0xFF0B1010)
private val StartEmblemSize = 72.dp
private val EndEmblemSize = 34.dp
private const val LOADING_DURATION_MS = 900
private const val COMPLETE_HOLD_MS = 120L
private const val DOCK_DURATION_MS = 650

@Composable
fun SplashOverlay(
    targetBadgeBounds: Pair<Offset, Float>?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressAnim = remember { Animatable(0.08f) }
    val dockAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = LOADING_DURATION_MS, easing = FastOutSlowInEasing)
        )
        delay(COMPLETE_HOLD_MS)
        dockAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = DOCK_DURATION_MS, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val animatedProgress = progressAnim.value
    val dockProgress = dockAnim.value

    val density = LocalDensity.current
    val startSizePx = with(density) { StartEmblemSize.toPx() }
    val textTopGapPx = with(density) { 20.dp.toPx() }
    val endScale = EndEmblemSize.value / StartEmblemSize.value
    val currentScale = 1f + (endScale - 1f) * dockProgress
    val overlayAlpha = (1f - dockProgress).coerceIn(0f, 1f)
    val contentFadeAlpha = (1f - dockProgress * 1.6f).coerceIn(0f, 1f)
    val emblemAlpha = if (dockProgress > 0.88f) {
        (1f - (dockProgress - 0.88f) / 0.12f).coerceIn(0f, 1f)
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
            Image(
                painter = painterResource(R.drawable.ic_worshiphim_icon),
                contentDescription = "WorshipHim Music",
                modifier = Modifier.size(48.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 40.dp)
                .graphicsLayer { alpha = contentFadeAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedGlassLoadingBar(
                progress = animatedProgress,
                primaryColor = colorScheme.primary,
                secondaryColor = colorScheme.secondary,
                trackColor = colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME.substringBefore("-")}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
}
