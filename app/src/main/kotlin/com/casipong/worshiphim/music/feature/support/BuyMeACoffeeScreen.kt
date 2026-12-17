package com.casipong.worshiphim.music.feature.support

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.delay

private const val GCASH_QR_PAYLOAD =
    "00020101021127830012com.p2pqrpay0111GXCHPHM2XXX02089996440303152170200000006560417DWQM4TK3JDO5Y08YD5204601653036085802PH5913ME****O J* C.6014St. Francis II6104123463044D48"
private const val GCASH_NUMBER_RAW = "09534713271"
private const val GCASH_NUMBER_DISPLAY = "0953 471 3271"
private const val GCASH_ACCOUNT_NAME = "Melanio Casipong Jr"

@Composable
fun BuyMeACoffeeScreen(
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1_800L)
            copied = false
        }
    }
    BackHandler(enabled = backHandlerEnabled, onBack = onDismiss)

    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Box(modifier = modifier.fillMaxSize().background(colorScheme.background)) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            CoffeeTopBar(onDismiss = onDismiss)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.85f))
                            .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) { CoffeeCupIcon(tint = colorScheme.secondary, size = 24.dp) }

                    Text(
                        text = "WorshipHim Music is Free",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "No ads, no subscriptions, and no paywalls—built to bless your daily worship. If this app has helped you and you feel generous, you can buy me a coffee via GCash.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (glass.isDark) 16.dp else 8.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .border(1.dp, border, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrCodeBadgeIcon(tint = colorScheme.primary, size = 18.dp)
                            Text("GCash QR Code", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f))
                                .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text("QR Ph", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        QrCodeMatrixImage(
                            payload = GCASH_QR_PAYLOAD,
                            modifier = Modifier.size(208.dp)
                        )
                    }

                    Text(
                        text = "Open GCash, tap QR, and scan this barcode to send any amount.",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (glass.isDark) 12.dp else 6.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .border(1.dp, border, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("GCASH NUMBER", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text(GCASH_NUMBER_DISPLAY, style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Account: $GCASH_ACCOUNT_NAME", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("GCash Number", GCASH_NUMBER_RAW))
                                copied = true
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (copied) CheckGlyphIcon(tint = colorScheme.onPrimary, size = 15.dp) else CopyGlyphIcon(tint = colorScheme.onPrimary, size = 15.dp)
                        Text(if (copied) "Copied!" else "Copy", style = MaterialTheme.typography.labelMedium, color = colorScheme.onPrimary)
                    }
                }

                Row(
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HeartFilledIcon(tint = colorScheme.secondary, size = 15.dp)
                    Text("Thank you for your generosity and prayers.", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
