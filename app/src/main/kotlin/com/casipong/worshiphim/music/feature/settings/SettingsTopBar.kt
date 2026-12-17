package com.casipong.worshiphim.music.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.WhatsNewDestination
import com.casipong.worshiphim.music.core.ui.components.LiquidGlassDialog
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.about.AboutScreen
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.eq.EqualizerScreen
import com.casipong.worshiphim.music.feature.player.GraphicEqIcon
import com.casipong.worshiphim.music.feature.support.BuyMeACoffeeScreen
import com.casipong.worshiphim.music.feature.updates.WhatsNewScreen

@Composable
fun SettingsGearIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = 1.9.dp.toPx()
        drawCircle(color = tint, radius = 3.2f * u, center = Offset(12f * u, 12f * u), style = Stroke(stroke))
        drawCircle(color = tint, radius = 7.2f * u, center = Offset(12f * u, 12f * u), style = Stroke(stroke))
    }
}

@Composable
fun SettingsTopBar(
    onBackClick: () -> Unit,
    onOpenEqClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }
    val btnBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.75f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                ArrowBackIcon(tint = colorScheme.onSurface)
            }

            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .border(1.dp, border, CircleShape)
                    .clickable(onClick = onOpenEqClick),
                contentAlignment = Alignment.Center
            ) {
                GraphicEqIcon(tint = colorScheme.primary, size = 18.dp)
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
fun SettingsDialogs(
    activeDialog: String?,
    onDismiss: () -> Unit
) {
    when (activeDialog) {
        "export" -> LiquidGlassDialog(
            title = "Export WorshipHim Backup",
            message = "Saved playlists, equalizer presets, and audio settings to /storage/emulated/0/Music/WorshipHim/backup.json.",
            confirmLabel = "Done",
            dismissLabel = null,
            onConfirm = onDismiss,
            onDismiss = onDismiss
        )
        "import" -> LiquidGlassDialog(
            title = "Import WorshipHim Backup",
            message = "Restore playlists and DSP presets from your latest WorshipHim backup file?",
            confirmLabel = "Restore",
            onConfirm = onDismiss,
            onDismiss = onDismiss
        )
        "update" -> LiquidGlassDialog(
            title = "You’re Up to Date",
            message = "WorshipHim Music v${BuildConfig.VERSION_NAME.substringBefore("-")} (Build ${BuildConfig.VERSION_CODE}) is the latest release.",
            confirmLabel = "OK",
            dismissLabel = null,
            onConfirm = onDismiss,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun SettingsOverlays(
    isEqOpen: Boolean,
    isWhatsNewOpen: Boolean,
    isCoffeeOpen: Boolean,
    isAboutOpen: Boolean,
    onDismissEq: () -> Unit,
    onDismissWhatsNew: () -> Unit,
    onDismissCoffee: () -> Unit,
    onDismissAbout: () -> Unit,
    onOpenWhatsNewFromAbout: () -> Unit,
    onOpenCoffeeFromAbout: () -> Unit,
    onNavigateFromWhatsNew: (WhatsNewDestination) -> Unit
) {
    AnimatedVisibility(
        visible = isEqOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) { EqualizerScreen(onDismiss = onDismissEq, backHandlerEnabled = isEqOpen) }

    AnimatedVisibility(
        visible = isWhatsNewOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        WhatsNewScreen(
            onNavigate = onNavigateFromWhatsNew,
            onDismiss = onDismissWhatsNew,
            backHandlerEnabled = isWhatsNewOpen
        )
    }

    AnimatedVisibility(
        visible = isCoffeeOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) { BuyMeACoffeeScreen(onDismiss = onDismissCoffee, backHandlerEnabled = isCoffeeOpen) }

    AnimatedVisibility(
        visible = isAboutOpen,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        AboutScreen(
            onOpenWhatsNew = onOpenWhatsNewFromAbout,
            onOpenCoffee = onOpenCoffeeFromAbout,
            onDismiss = onDismissAbout,
            backHandlerEnabled = isAboutOpen
        )
    }
}
