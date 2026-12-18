package com.casipong.worshiphim.music.core.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption

internal fun resolveWorshipColorScheme(
    baseScheme: ColorScheme,
    darkTheme: Boolean,
    pureMidnight: Boolean,
    accentPalette: AccentPaletteOption,
    context: Context
): ColorScheme {
    val withPalette = when (accentPalette) {
        AccentPaletteOption.SANCTUARY_GOLD -> baseScheme
        AccentPaletteOption.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                baseScheme
            }
        }
        AccentPaletteOption.LIVING_WATER -> if (darkTheme) {
            baseScheme.copy(
                primary = Color(0xFF2DD4BF), onPrimary = Color(0xFF003731),
                primaryContainer = Color(0xFF0F766E), onPrimaryContainer = Color(0xFFCCFBF1),
                secondary = Color(0xFF7DD3FC), onSecondary = Color(0xFF082F49),
                secondaryContainer = Color(0xFF0369A1), onSecondaryContainer = Color(0xFFE0F2FE),
                tertiary = Color(0xFFA5F3FC)
            )
        } else {
            baseScheme.copy(
                primary = Color(0xFF0F766E), onPrimary = Color.White,
                primaryContainer = Color(0xFFCCFBF1), onPrimaryContainer = Color(0xFF042F2E),
                secondary = Color(0xFF0284C7), onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE), onSecondaryContainer = Color(0xFF082F49),
                tertiary = Color(0xFF0891B2)
            )
        }
        AccentPaletteOption.OLIVE_GARDEN -> if (darkTheme) {
            baseScheme.copy(
                primary = Color(0xFF86EFAC), onPrimary = Color(0xFF052E16),
                primaryContainer = Color(0xFF166534), onPrimaryContainer = Color(0xFFDCFCE7),
                secondary = Color(0xFFFCD34D), onSecondary = Color(0xFF422006),
                secondaryContainer = Color(0xFF854D0E), onSecondaryContainer = Color(0xFFFEF3C7),
                tertiary = Color(0xFFBEF264)
            )
        } else {
            baseScheme.copy(
                primary = Color(0xFF15803D), onPrimary = Color.White,
                primaryContainer = Color(0xFFDCFCE7), onPrimaryContainer = Color(0xFF052E16),
                secondary = Color(0xFFB45309), onSecondary = Color.White,
                secondaryContainer = Color(0xFFFEF3C7), onSecondaryContainer = Color(0xFF451A03),
                tertiary = Color(0xFF4D7C0F)
            )
        }
        AccentPaletteOption.CATHEDRAL_ROSE -> if (darkTheme) {
            baseScheme.copy(
                primary = Color(0xFFFB7185), onPrimary = Color(0xFF4C0519),
                primaryContainer = Color(0xFF9F1239), onPrimaryContainer = Color(0xFFFFE4E6),
                secondary = Color(0xFFFDBA74), onSecondary = Color(0xFF431407),
                secondaryContainer = Color(0xFF9A3412), onSecondaryContainer = Color(0xFFFFEDD5),
                tertiary = Color(0xFFFDA4AF)
            )
        } else {
            baseScheme.copy(
                primary = Color(0xFFBE123C), onPrimary = Color.White,
                primaryContainer = Color(0xFFFFE4E6), onPrimaryContainer = Color(0xFF4C0519),
                secondary = Color(0xFFC2410C), onSecondary = Color.White,
                secondaryContainer = Color(0xFFFFEDD5), onSecondaryContainer = Color(0xFF431407),
                tertiary = Color(0xFF9D174D)
            )
        }
        AccentPaletteOption.MORNING_DAWN -> if (darkTheme) {
            baseScheme.copy(
                primary = Color(0xFF818CF8), onPrimary = Color(0xFF1E1B4B),
                primaryContainer = Color(0xFF4338CA), onPrimaryContainer = Color(0xFFE0E7FF),
                secondary = Color(0xFFFDBA74), onSecondary = Color(0xFF431407),
                secondaryContainer = Color(0xFF9A3412), onSecondaryContainer = Color(0xFFFFEDD5),
                tertiary = Color(0xFFA5B4FC)
            )
        } else {
            baseScheme.copy(
                primary = Color(0xFF4338CA), onPrimary = Color.White,
                primaryContainer = Color(0xFFE0E7FF), onPrimaryContainer = Color(0xFF1E1B4B),
                secondary = Color(0xFFEA580C), onSecondary = Color.White,
                secondaryContainer = Color(0xFFFFEDD5), onSecondaryContainer = Color(0xFF431407),
                tertiary = Color(0xFF6366F1)
            )
        }
        AccentPaletteOption.MONOCHROME -> if (darkTheme) {
            baseScheme.copy(
                primary = Color(0xFFE2E8F0), onPrimary = Color(0xFF0F172A),
                primaryContainer = Color(0xFF334155), onPrimaryContainer = Color(0xFFF8FAFC),
                secondary = Color(0xFF94A3B8), onSecondary = Color(0xFF0F172A),
                secondaryContainer = Color(0xFF1E293B), onSecondaryContainer = Color(0xFFE2E8F0),
                tertiary = Color(0xFFCBD5E1)
            )
        } else {
            baseScheme.copy(
                primary = Color(0xFF0F172A), onPrimary = Color.White,
                primaryContainer = Color(0xFFE2E8F0), onPrimaryContainer = Color(0xFF0F172A),
                secondary = Color(0xFF334155), onSecondary = Color.White,
                secondaryContainer = Color(0xFFF1F5F9), onSecondaryContainer = Color(0xFF0F172A),
                tertiary = Color(0xFF475569)
            )
        }
    }

    return if (darkTheme && pureMidnight) {
        withPalette.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF06070A),
            surfaceContainer = Color(0xFF0C0E14),
            surfaceContainerHigh = Color(0xFF141821),
            surfaceContainerHighest = Color(0xFF1D222E)
        )
    } else {
        withPalette
    }
}

internal fun accentPalettePreviewDots(option: AccentPaletteOption, fallbackPrimary: Color, fallbackSecondary: Color, fallbackOutline: Color): Pair<Color, Color> = when (option) {
    AccentPaletteOption.SANCTUARY_GOLD -> fallbackPrimary to fallbackSecondary
    AccentPaletteOption.LIVING_WATER -> Color(0xFF2DD4BF) to Color(0xFF7DD3FC)
    AccentPaletteOption.OLIVE_GARDEN -> Color(0xFF86EFAC) to Color(0xFFFCD34D)
    AccentPaletteOption.CATHEDRAL_ROSE -> Color(0xFFFB7185) to Color(0xFFFDBA74)
    AccentPaletteOption.MORNING_DAWN -> Color(0xFF818CF8) to Color(0xFFFDBA74)
    AccentPaletteOption.MATERIAL_YOU -> AccentViolet to Color(0xFF38BDF8)
    AccentPaletteOption.MONOCHROME -> fallbackPrimary to fallbackOutline
}
