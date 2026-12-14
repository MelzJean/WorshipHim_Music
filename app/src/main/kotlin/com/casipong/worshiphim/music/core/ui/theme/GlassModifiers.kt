package com.casipong.worshiphim.music.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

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
