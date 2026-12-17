package com.casipong.worshiphim.music.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption
import com.casipong.worshiphim.music.core.domain.model.RefractionIntensity

@Immutable
data class LiquidGlassColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val accentGold: Color,
    val accentViolet: Color,
    val isDark: Boolean,
    val accentPalette: AccentPaletteOption = AccentPaletteOption.SANCTUARY_GOLD,
    val refractionIntensity: RefractionIntensity = RefractionIntensity.BALANCED
)

val LocalLiquidGlassColors = staticCompositionLocalOf {
    LiquidGlassColors(
        glassSurface = DarkGlassSurface,
        glassBorder = DarkGlassBorder,
        accentGold = AccentGold,
        accentViolet = AccentViolet,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

@Composable
fun WorshipHimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentPalette: AccentPaletteOption = AccentPaletteOption.SANCTUARY_GOLD,
    refractionIntensity: RefractionIntensity = RefractionIntensity.BALANCED,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = remember(darkTheme, accentPalette, context) {
        when (accentPalette) {
            AccentPaletteOption.SANCTUARY_GOLD -> baseScheme
            AccentPaletteOption.MATERIAL_YOU -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    baseScheme
                }
            }
            AccentPaletteOption.MONOCHROME -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFE2E8F0),
                    onPrimary = Color(0xFF0F172A),
                    primaryContainer = Color(0xFF334155),
                    onPrimaryContainer = Color(0xFFF8FAFC),
                    secondary = Color(0xFF94A3B8),
                    onSecondary = Color(0xFF0F172A),
                    secondaryContainer = Color(0xFF1E293B),
                    onSecondaryContainer = Color(0xFFE2E8F0),
                    tertiary = Color(0xFFCBD5E1)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF0F172A),
                    onPrimary = Color(0xFFFFFFFF),
                    primaryContainer = Color(0xFFE2E8F0),
                    onPrimaryContainer = Color(0xFF0F172A),
                    secondary = Color(0xFF334155),
                    onSecondary = Color(0xFFFFFFFF),
                    secondaryContainer = Color(0xFFF1F5F9),
                    onSecondaryContainer = Color(0xFF0F172A),
                    tertiary = Color(0xFF475569)
                )
            }
        }
    }

    val glassColors = remember(darkTheme, accentPalette, refractionIntensity, colorScheme) {
        val (surface, border) = when (refractionIntensity) {
            RefractionIntensity.SUBTLE -> if (darkTheme) {
                DarkGlassSurface.copy(alpha = 0.55f) to DarkGlassBorder.copy(alpha = 0.08f)
            } else {
                LightGlassSurface.copy(alpha = 0.55f) to LightGlassBorder.copy(alpha = 0.45f)
            }
            RefractionIntensity.BALANCED -> if (darkTheme) {
                DarkGlassSurface to DarkGlassBorder
            } else {
                LightGlassSurface to LightGlassBorder
            }
            RefractionIntensity.ULTRA_FROST -> if (darkTheme) {
                DarkGlassSurface.copy(alpha = 0.94f) to Color.White.copy(alpha = 0.28f)
            } else {
                LightGlassSurface.copy(alpha = 0.94f) to Color.White.copy(alpha = 0.92f)
            }
        }
        LiquidGlassColors(
            glassSurface = surface,
            glassBorder = border,
            accentGold = when (accentPalette) {
                AccentPaletteOption.SANCTUARY_GOLD -> AccentGold
                else -> colorScheme.secondary
            },
            accentViolet = when (accentPalette) {
                AccentPaletteOption.SANCTUARY_GOLD -> AccentViolet
                else -> colorScheme.primary
            },
            isDark = darkTheme,
            accentPalette = accentPalette,
            refractionIntensity = refractionIntensity
        )
    }

    CompositionLocalProvider(LocalLiquidGlassColors provides glassColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WorshipHimTypography,
            content = content
        )
    }
}
