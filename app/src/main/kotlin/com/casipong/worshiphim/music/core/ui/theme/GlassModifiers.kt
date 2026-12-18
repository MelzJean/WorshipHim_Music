package com.casipong.worshiphim.music.core.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.domain.model.RefractionIntensity
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid

private data class LiquidPillTuning(
    val frost: Dp,
    val refraction: Float,
    val curve: Float,
    val edge: Float,
    val dispersion: Float,
    val tintAlpha: Float
)

/**
 * Applies a translucent Liquid Glass surface with a subtle 1dp specular border
 * using the active [LocalLiquidGlassColors] tokens.
 */
@Composable
fun Modifier.liquidGlassCard(
    shape: Shape = RoundedCornerShape(24.dp)
): Modifier {
    val glass = LocalLiquidGlassColors.current
    return this
        .clip(shape)
        .background(glass.glassSurface, shape)
        .border(width = 1.dp, color = glass.glassBorder, shape = shape)
}

/**
 * Applies GPU-accelerated Liquid Glass refraction (frost, lens curve, specular edge,
 * and adaptive tint) to floating pill components using [io.github.fletchmckee.liquid.liquid].
 */
@Composable
fun Modifier.trueLiquidGlassPill(
    liquidState: LiquidState,
    shape: Shape = CircleShape
): Modifier {
    val glass = LocalLiquidGlassColors.current
    val tuning = when (glass.refractionIntensity) {
        RefractionIntensity.SUBTLE -> LiquidPillTuning(2.dp, 0.22f, 0.22f, 0.08f, 0.06f, 0.04f)
        RefractionIntensity.BALANCED -> LiquidPillTuning(4.dp, 0.35f, 0.32f, 0.12f, 0.10f, 0.06f)
        RefractionIntensity.ULTRA_FROST -> LiquidPillTuning(10.dp, 0.45f, 0.38f, 0.16f, 0.14f, 0.12f)
    }
    val tintColor = if (glass.isDark) {
        Color.White.copy(alpha = tuning.tintAlpha)
    } else {
        Color(0xFFF8FAFC).copy(alpha = (tuning.tintAlpha + 0.56f).coerceAtMost(0.78f))
    }
    val specularRim = Brush.verticalGradient(
        colors = if (glass.isDark) {
            listOf(
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.14f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color(0xFF475569).copy(alpha = 0.30f),
                Color(0xFF0F172A).copy(alpha = 0.28f)
            )
        }
    )
    val baseModifier = if (glass.isDark) {
        this
    } else {
        this.shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Color(0xFF0F172A).copy(alpha = 0.14f),
            spotColor = Color(0xFF0F172A).copy(alpha = 0.18f)
        )
    }
    return baseModifier
        .liquid(liquidState) {
            this.shape = shape
            frost = tuning.frost
            refraction = tuning.refraction
            curve = tuning.curve
            edge = tuning.edge
            dispersion = tuning.dispersion
            tint = tintColor
            saturation = 1.25f
            contrast = if (glass.isDark) 1.05f else 1.12f
        }
        .border(width = if (glass.isDark) 1.dp else 1.25.dp, brush = specularRim, shape = shape)
}

@Composable
fun Modifier.rainbowLiquidGlassPill(
    liquidState: LiquidState,
    shape: Shape = CircleShape
): Modifier {
    val glass = LocalLiquidGlassColors.current
    val tuning = when (glass.refractionIntensity) {
        RefractionIntensity.SUBTLE -> LiquidPillTuning(2.dp, 0.22f, 0.22f, 0.08f, 0.12f, 0.05f)
        RefractionIntensity.BALANCED -> LiquidPillTuning(4.dp, 0.35f, 0.32f, 0.12f, 0.18f, 0.08f)
        RefractionIntensity.ULTRA_FROST -> LiquidPillTuning(10.dp, 0.45f, 0.38f, 0.16f, 0.22f, 0.12f)
    }
    val transition = rememberInfiniteTransition(label = "rainbowGlass")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rainbowShift"
    )
    val palette = listOf(
        Color(0xFFFF6B9D),
        Color(0xFFFF9E44),
        Color(0xFFFABC45),
        Color(0xFF34D399),
        Color(0xFF38BDF8),
        Color(0xFF818CF8),
        Color(0xFFC084FC)
    )
    val startOffset = Offset(x = -200f + shift * 400f, y = 0f)
    val endOffset = Offset(x = 700f + shift * 400f, y = 260f)
    val tintAlpha = if (glass.isDark) 0.22f else 0.24f
    val borderAlpha = if (glass.isDark) 0.72f else 0.85f
    val rainbowWash = Brush.linearGradient(
        colors = palette.map { it.copy(alpha = tintAlpha) },
        start = startOffset,
        end = endOffset
    )
    val rainbowRim = Brush.linearGradient(
        colors = palette.map { it.copy(alpha = borderAlpha) },
        start = startOffset,
        end = endOffset
    )
    val baseTint = if (glass.isDark) {
        Color.White.copy(alpha = tuning.tintAlpha)
    } else {
        Color(0xFFF8FAFC).copy(alpha = (tuning.tintAlpha + 0.50f).coerceAtMost(0.72f))
    }
    val baseModifier = if (glass.isDark) {
        this
    } else {
        this.shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Color(0xFF0F172A).copy(alpha = 0.14f),
            spotColor = Color(0xFF0F172A).copy(alpha = 0.18f)
        )
    }
    return baseModifier
        .liquid(liquidState) {
            this.shape = shape
            frost = tuning.frost
            refraction = tuning.refraction
            curve = tuning.curve
            edge = tuning.edge
            dispersion = tuning.dispersion
            tint = baseTint
            saturation = 1.35f
            contrast = if (glass.isDark) 1.06f else 1.12f
        }
        .background(brush = rainbowWash, shape = shape)
        .border(width = 1.5.dp, brush = rainbowRim, shape = shape)
}

@Immutable
data class AdaptiveSearchBarColors(
    val container: Color,
    val border: Color,
    val iconTint: Color,
    val placeholder: Color
)

@Composable
fun rememberAdaptiveSearchBarColors(
    isFocused: Boolean,
    hasQuery: Boolean
): AdaptiveSearchBarColors {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val baseBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.80f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
    }
    val tintWeight = when {
        isFocused -> if (glass.isDark) 0.28f else 0.36f
        hasQuery -> if (glass.isDark) 0.22f else 0.28f
        else -> if (glass.isDark) 0.16f else 0.20f
    }
    val container = lerp(baseBg, colorScheme.primaryContainer.copy(alpha = baseBg.alpha), tintWeight)
    val border = if (isFocused || hasQuery) {
        colorScheme.primary.copy(alpha = if (isFocused) 0.72f else 0.45f)
    } else {
        lerp(colorScheme.outlineVariant, colorScheme.primary, 0.28f)
            .copy(alpha = if (glass.isDark) 0.55f else 0.65f)
    }
    val iconTint = if (isFocused || hasQuery) colorScheme.primary else colorScheme.onSurfaceVariant
    return AdaptiveSearchBarColors(
        container = container,
        border = border,
        iconTint = iconTint,
        placeholder = colorScheme.onSurfaceVariant
    )
}
