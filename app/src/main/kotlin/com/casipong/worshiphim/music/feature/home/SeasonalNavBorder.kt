package com.casipong.worshiphim.music.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LiquidGlassColors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class PillParticle(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val alpha: Float,
    val swayPhase: Float
)

private data class SnowPile(
    val startFrac: Float,
    val endFrac: Float,
    val heightDp: Float
)

@Composable
internal fun Modifier.seasonalNavEffect(
    season: HomeSeason,
    glass: LiquidGlassColors,
    colorScheme: ColorScheme,
    drawStandardBorder: Boolean = true,
    isEdgeToEdge: Boolean = false
): Modifier {
    if (season == HomeSeason.NONE) {
        return if (!drawStandardBorder) this else drawWithContent {
            drawContent()
            if (isEdgeToEdge) {
                drawLine(
                    color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            } else {
                val r = size.height / 2f
                drawRoundRect(
                    color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }

    val particles = remember(season) {
        val rng = Random(season.ordinal * 733 + 1225)
        List(22) {
            PillParticle(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = if (season == HomeSeason.MONSOON_RAIN) 1.6f + rng.nextFloat() * 1.2f else 0.7f + rng.nextFloat() * 0.8f,
                radiusDp = 1.2f + rng.nextFloat() * 1.8f,
                alpha = 0.25f + rng.nextFloat() * 0.45f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }
    val snowPiles = remember {
        val rng = Random(202612)
        List(7) {
            val start = rng.nextFloat() * 0.82f
            val width = 0.12f + rng.nextFloat() * 0.16f
            SnowPile(startFrac = start, endFrac = (start + width).coerceAtMost(0.96f), heightDp = 3.5f + rng.nextFloat() * 4.5f)
        }
    }

    val transition = rememberInfiniteTransition(label = "navSeason")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
        label = "navSeasonPhase"
    )

    return drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawWithContent
        val r = if (isEdgeToEdge) 0f else h / 2f

        when (season) {
            HomeSeason.HOLIDAY_SNOW -> {
                val snowCol = if (glass.isDark) Color.White else colorScheme.primary
                for (p in particles) {
                    val prog = (p.yOffset + phase * p.speed) % 1f
                    val y = prog * h
                    val sway = sin(prog * 2f * PI.toFloat() + p.swayPhase) * 6.dp.toPx()
                    val x = (p.xFrac * w + sway).coerceIn(r * 0.2f, w - r * 0.2f)
                    drawCircle(snowCol.copy(alpha = p.alpha), p.radiusDp.dp.toPx(), Offset(x, y))
                }
                val pileBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (glass.isDark) 0.55f else 0.80f), Color.White.copy(alpha = 0.15f)),
                    startY = h - 8.dp.toPx(),
                    endY = h
                )
                for (pile in snowPiles) {
                    val x0 = w * pile.startFrac
                    val x1 = w * pile.endFrac
                    val peakY = h - pile.heightDp.dp.toPx()
                    val path = Path().apply {
                        moveTo(x0, h)
                        quadraticTo((x0 + x1) * 0.5f, peakY, x1, h)
                        close()
                    }
                    drawPath(path, brush = pileBrush)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.25f))),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            HomeSeason.EASTER_DAWN -> {
                for (p in particles) {
                    val prog = (p.yOffset + phase * p.speed) % 1f
                    val y = (1f - prog) * h
                    val sway = sin(prog * 2f * PI.toFloat() + p.swayPhase) * 5.dp.toPx()
                    drawCircle(colorScheme.secondary.copy(alpha = p.alpha * 0.75f), p.radiusDp.dp.toPx(), Offset((p.xFrac * w + sway).coerceIn(0f, w), y))
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(colorScheme.primary.copy(alpha = 0.55f), colorScheme.secondary.copy(alpha = 0.85f), colorScheme.primary.copy(alpha = 0.55f))),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            HomeSeason.SUMMER_WARMTH -> {
                val gold = if (glass.isDark) glass.accentGold else colorScheme.secondary
                for (p in particles) {
                    val prog = (p.yOffset + phase * p.speed) % 1f
                    val y = (1f - prog) * h
                    val sway = sin(prog * 2f * PI.toFloat() + p.swayPhase) * 5.dp.toPx()
                    drawCircle(gold.copy(alpha = p.alpha * 0.70f), p.radiusDp.dp.toPx(), Offset((p.xFrac * w + sway).coerceIn(0f, w), y))
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(gold.copy(alpha = 0.72f), colorScheme.outlineVariant.copy(alpha = 0.35f))),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }
            HomeSeason.MONSOON_RAIN -> {
                val mist = if (glass.isDark) colorScheme.primary else colorScheme.secondary
                val len = 10.dp.toPx(); val dx = -3.dp.toPx(); val stroke = 1.dp.toPx()
                for (p in particles) {
                    val prog = (p.yOffset + phase * p.speed) % 1f
                    val y = prog * (h + len) - len
                    val x = (p.xFrac * w - prog * 12.dp.toPx()).let { if (it < 0f) it + w else it }
                    drawLine(mist.copy(alpha = p.alpha * 0.65f), Offset(x, y), Offset(x + dx, y + len), strokeWidth = stroke, cap = StrokeCap.Round)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(mist.copy(alpha = 0.65f), colorScheme.outlineVariant.copy(alpha = 0.30f))),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
            HomeSeason.NONE -> Unit
        }
    }
}
