package com.casipong.worshiphim.music.feature.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.R
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import kotlinx.coroutines.delay

private val SplashObsidian = Color(0xFF0B1010)

@Composable
fun SplashScreen(
    isReady: Boolean,
    onEnterSanctuary: () -> Unit,
    onSkipToHome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    var minTimeElapsed by remember { mutableStateOf(false) }

    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "splashAlpha"
    )
    val emblemScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.92f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splashScale"
    )
    val targetProgress = when {
        isReady && minTimeElapsed -> 1f
        isReady || minTimeElapsed -> 0.85f
        else -> 0.55f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(650L)
        minTimeElapsed = true
        delay(1500L)
        onEnterSanctuary()
    }
    LaunchedEffect(isReady, minTimeElapsed) {
        if (isReady && minTimeElapsed) {
            delay(120L)
            onEnterSanctuary()
        }
    }

    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.80f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashObsidian)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(contentAlpha)
                .scale(emblemScale),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_worshiphim_icon),
                    contentDescription = "WorshipHim Music",
                    modifier = Modifier.size(82.dp)
                )
            }
            Text(
                text = "WorshipHim Music",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 40.dp)
                .alpha(contentAlpha),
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
