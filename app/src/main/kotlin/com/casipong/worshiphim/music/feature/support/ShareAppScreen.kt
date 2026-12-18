package com.casipong.worshiphim.music.feature.support

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import com.casipong.worshiphim.music.feature.home.WaveformEmblemIcon
import kotlinx.coroutines.delay

private const val INVITE_MESSAGE =
    "Join me on WorshipHim Music — stream global gospel songs, multi-language synced lyrics, and worship team line-ups for free!"

@Composable
fun ShareAppScreen(
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val versionTag = remember { "v${BuildConfig.VERSION_NAME.substringBefore("-")}" }
    var releaseUrl by remember { mutableStateOf(GitHubUpdateChecker.LATEST_APK_DOWNLOAD_URL) }

    LaunchedEffect(Unit) {
        releaseUrl = GitHubUpdateChecker.fetchLatestApkDownloadUrl()
    }

    var linkCopied by remember { mutableStateOf(false) }
    var msgCopied by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val appIconBitmap = remember(context) {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
        }.getOrNull()
    }

    LaunchedEffect(linkCopied) { if (linkCopied) { delay(2_000L); linkCopied = false } }
    LaunchedEffect(msgCopied) { if (msgCopied) { delay(2_000L); msgCopied = false } }
    LaunchedEffect(toastMessage) { if (toastMessage != null) { delay(2_600L); toastMessage = null } }

    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val innerBg = if (glass.isDark) colorScheme.background.copy(alpha = 0.55f) else colorScheme.surfaceContainerLow
    val innerBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)

    Box(modifier = modifier.fillMaxSize().background(colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            ShareAppTopBar(versionTag = versionTag, onDismiss = onDismiss)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // App Invite Hero Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (glass.isDark) 16.dp else 8.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colorScheme.primary.copy(alpha = 0.15f))
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = "WorshipHim Music app icon",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            WaveformEmblemIcon(tint = colorScheme.primary, size = 32.dp)
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("WorshipHim Music", style = MaterialTheme.typography.headlineSmall, color = colorScheme.onSurface, textAlign = TextAlign.Center)
                        Text(
                            text = "Invite friends, family, and your worship team to stream lossless gospel songs and multi-language synced lyrics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Scannable Release QR Code Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(innerBg)
                            .border(1.dp, innerBorder, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .shadow(6.dp, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            QrCodeMatrixImage(payload = releaseUrl, modifier = Modifier.size(160.dp))
                        }
                        Text("Scan QR code to download APK ($versionTag)", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }

                    // Copyable Release Link
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(innerBg)
                            .border(1.dp, innerBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Direct APK Download Link", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colorScheme.primary)
                                    .clickable {
                                        copyToClipboard(context, "WorshipHim APK Link", releaseUrl)
                                        linkCopied = true
                                        toastMessage = "APK download link copied to clipboard"
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (linkCopied) CheckGlyphIcon(tint = colorScheme.onPrimary, size = 14.dp)
                                else CopyGlyphIcon(tint = colorScheme.onPrimary, size = 14.dp)
                                Text(if (linkCopied) "Copied" else "Copy Link", style = MaterialTheme.typography.labelSmall, color = colorScheme.onPrimary)
                            }
                        }

                        SelectionContainer {
                            Text(
                                text = releaseUrl,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = colorScheme.primary
                            )
                        }
                    }
                }

                ShareChannelsRow(
                    onChannelClick = { channel ->
                        launchShareChannel(context, channel, "$INVITE_MESSAGE $releaseUrl")
                        toastMessage = "Opening ${channel.label} share sheet..."
                    }
                )

                InviteMessageCard(
                    inviteMessage = INVITE_MESSAGE,
                    msgCopied = msgCopied,
                    toastMessage = toastMessage,
                    onCopyMessage = {
                        copyToClipboard(context, "WorshipHim Invite", "$INVITE_MESSAGE $releaseUrl")
                        msgCopied = true
                        toastMessage = "Invite message copied"
                    }
                )
            }
        }
    }
}
