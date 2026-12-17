package com.casipong.worshiphim.music.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
        RefractionIntensity.SUBTLE -> LiquidPillTuning(8.dp, 0.14f, 0.18f, 0.05f, 0.18f)
        RefractionIntensity.BALANCED -> LiquidPillTuning(14.dp, 0.28f, 0.25f, 0.09f, 0.24f)
        RefractionIntensity.ULTRA_FROST -> LiquidPillTuning(22.dp, 0.40f, 0.32f, 0.14f, 0.34f)
    }
    val tintColor = if (glass.isDark) {
        Color(0xFF0E141C).copy(alpha = tuning.tintAlpha + 0.18f)
    } else {
        Color.White.copy(alpha = tuning.tintAlpha + 0.14f)
    }
    return this
        .shadow(if (glass.isDark) 14.dp else 8.dp, shape)
        .liquid(liquidState) {
            this.shape = shape
            frost = tuning.frost
            refraction = tuning.refraction
            curve = tuning.curve
            edge = tuning.edge
            tint = tintColor
            saturation = 1.15f
        }
}
