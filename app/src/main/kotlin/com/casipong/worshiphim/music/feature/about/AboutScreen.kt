package com.casipong.worshiphim.music.feature.about

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.support.CoffeeCupIcon
import com.casipong.worshiphim.music.feature.support.HeartFilledIcon
import kotlinx.coroutines.delay

private const val DEV_EMAIL = "casipong12345melanio@gmail.com"

@Composable
fun AboutScreen(
    onOpenWhatsNew: () -> Unit,
    onOpenCoffee: () -> Unit,
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true
) {
    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var emailCopied by remember { mutableStateOf(false) }

    val versionTag = remember { "v${BuildConfig.VERSION_NAME.substringBefore("-")}" }
    val appIconBitmap = remember(context) {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
        }.getOrNull()
    }

    LaunchedEffect(emailCopied) {
        if (emailCopied) {
            delay(1800L)
            emailCopied = false
        }
    }

    val cardBg = colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.78f else 0.90f)
    val cardBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.65f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.45f)

    Box(modifier = Modifier.fillMaxSize().background(colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            AboutTopBar(versionTag = versionTag, onBack = onDismiss)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = "WorshipHim Music app icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("WorshipHim Music", style = MaterialTheme.typography.headlineSmall, color = colorScheme.onSurface)
                    Text(
                        text = "Global gospel and worship streaming built for distraction-free devotion, synced lyrics, and studio-grade audio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.80f))
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VerifiedBadgeIcon(tint = colorScheme.primary, size = 14.dp)
                    Text("Free & Ad-Free", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                }

                DeveloperCard(
                    devEmail = DEV_EMAIL,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    dividerColor = dividerColor,
                    emailCopied = emailCopied,
                    onCopyEmail = {
                        clipboard.setText(AnnotatedString(DEV_EMAIL))
                        emailCopied = true
                    },
                    onEmailClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEV_EMAIL")))
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
                ) {
                    AboutLinkRow(
                        label = "What's New in $versionTag",
                        icon = { NewReleasesIcon(tint = colorScheme.primary, size = 18.dp) },
                        onClick = onOpenWhatsNew
                    )
                    HorizontalDivider(color = dividerColor)
                    AboutLinkRow(
                        label = "Buy Me a Coffee (GCash)",
                        icon = { CoffeeCupIcon(tint = colorScheme.secondary, size = 18.dp) },
                        onClick = onOpenCoffee
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    HeartFilledIcon(tint = colorScheme.secondary, size = 14.dp)
                    Text(
                        text = "Made with faith for worshipers everywhere.",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "All Rights Reserved™\nThrone of the Risen Christ International Christian Ministry",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
            }
        }
    }
}
