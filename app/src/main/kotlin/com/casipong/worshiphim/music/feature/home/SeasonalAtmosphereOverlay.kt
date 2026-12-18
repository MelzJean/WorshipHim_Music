package com.casipong.worshiphim.music.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

internal enum class HomeSeason {
    HOLIDAY_SNOW,
    EASTER_DAWN,
    SUMMER_WARMTH,
    MONSOON_RAIN,
    NONE;

    companion object {
        fun current(cal: Calendar = Calendar.getInstance()): HomeSeason {
            if (isEasterWeek(cal)) return EASTER_DAWN
            return when (cal.get(Calendar.MONTH)) {
                Calendar.DECEMBER -> HOLIDAY_SNOW
                Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> SUMMER_WARMTH
                Calendar.JUNE, Calendar.JULY, Calendar.AUGUST, Calendar.SEPTEMBER, Calendar.OCTOBER -> MONSOON_RAIN
                else -> NONE
            }
        }

        private fun isEasterWeek(cal: Calendar): Boolean {
            val year = cal.get(Calendar.YEAR)
            val a = year % 19; val b = year / 100; val c = year % 100
            val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
            val h = (19 * a + b - d - g + 15) % 30
            val i = c / 4; val k = c % 4
            val l = (32 + 2 * e + 2 * i - h - k) % 7
            val m = (a + 11 * h + 22 * l) / 451
            val month = (h + l - 7 * m + 114) / 31
            val day = ((h + l - 7 * m + 114) % 31) + 1
            val easter = Calendar.getInstance().apply { set(year, month - 1, day, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
            val today = (cal.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            val diffDays = ((today.timeInMillis - easter.timeInMillis) / 86_400_000L).toInt()
            return diffDays in -7..1
        }
    }
}

private data class SeasonalParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val alpha: Float,
    val swayPhase: Float,
    val swayAmplitudeDp: Float
)

@Composable
internal fun SeasonalAtmosphereOverlay(
    modifier: Modifier = Modifier,
    season: HomeSeason = remember { HomeSeason.current() }
) {
    if (season == HomeSeason.NONE) return
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val particleCount = when (season) {
        HomeSeason.HOLIDAY_SNOW -> 28
        HomeSeason.MONSOON_RAIN -> 26
        HomeSeason.EASTER_DAWN, HomeSeason.SUMMER_WARMTH -> 20
        HomeSeason.NONE -> 0
    }
    val particles = remember(season) {
        val rng = Random(season.ordinal * 409 + 1225)
        List(particleCount) {
            SeasonalParticle(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = if (season == HomeSeason.MONSOON_RAIN) 1.8f + rng.nextFloat() * 1.4f else 0.65f + rng.nextFloat() * 0.75f,
                radiusDp = if (season == HomeSeason.HOLIDAY_SNOW) 1.5f + rng.nextFloat() * 2.2f else 2.0f + rng.nextFloat() * 3.0f,
                alpha = when (season) {
                    HomeSeason.HOLIDAY_SNOW -> 0.14f + rng.nextFloat() * 0.22f
                    HomeSeason.MONSOON_RAIN -> 0.08f + rng.nextFloat() * 0.12f
                    else -> 0.09f + rng.nextFloat() * 0.17f
                },
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                swayAmplitudeDp = 8f + rng.nextFloat() * 14f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "seasonalAtmosphere")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "seasonalPhase"
    )
    val snowColor = if (glass.isDark) Color.White else colorScheme.primary
    val sunColor = if (glass.isDark) glass.accentGold else colorScheme.secondary
    val rainColor = if (glass.isDark) colorScheme.primary else colorScheme.secondary

    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        when (season) {
            HomeSeason.HOLIDAY_SNOW -> for (p in particles) {
                val prog = (p.yOffset + phase * p.speed) % 1f
                val y = prog * (h + 24.dp.toPx()) - 12.dp.toPx()
                val sway = sin(prog * 2f * PI.toFloat() + p.swayPhase) * p.swayAmplitudeDp.dp.toPx()
                drawCircle(snowColor.copy(alpha = p.alpha), p.radiusDp.dp.toPx(), Offset((p.xFraction * w + sway).coerceIn(0f, w), y))
            }
            HomeSeason.MONSOON_RAIN -> {
                val len = 16.dp.toPx(); val dx = -5.dp.toPx(); val stroke = 1.dp.toPx()
                for (p in particles) {
                    val prog = (p.yOffset + phase * p.speed) % 1f
                    val y = prog * (h + len) - len
                    val x = (p.xFraction * w - prog * 18.dp.toPx()).let { if (it < 0f) it + w else it }
                    drawLine(rainColor.copy(alpha = p.alpha), Offset(x, y), Offset(x + dx, y + len), strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }
            HomeSeason.SUMMER_WARMTH, HomeSeason.EASTER_DAWN -> {
                val sunCenter = if (season == HomeSeason.EASTER_DAWN) Offset(w * 0.50f, h * 0.02f) else Offset(w * 0.88f, h * 0.06f)
                val sunRadius = w * 0.70f
                drawCircle(
                    brush = Brush.radialGradient(listOf(sunColor.copy(alpha = if (glass.isDark) 0.16f else 0.24f), Color.Transparent), sunCenter, sunRadius),
                    radius = sunRadius, center = sunCenter
                )
                for (p in particles) {
                    val prog = (p.yOffset + phase * p.speed) % 1f
                    val y = (1f - prog) * (h + 24.dp.toPx()) - 12.dp.toPx()
                    val sway = sin(prog * 2f * PI.toFloat() + p.swayPhase) * p.swayAmplitudeDp.dp.toPx()
                    val pulse = 0.65f + 0.35f * sin(prog * 4f * PI.toFloat() + p.swayPhase)
                    drawCircle(sunColor.copy(alpha = (p.alpha * pulse).coerceIn(0.04f, 0.28f)), p.radiusDp.dp.toPx(), Offset((p.xFraction * w + sway).coerceIn(0f, w), y))
                }
            }
            HomeSeason.NONE -> Unit
        }
    }
}
