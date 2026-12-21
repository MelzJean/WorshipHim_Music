package com.casipong.worshiphim.music.feature.support

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.player.ShareGlyphIcon

internal enum class ShareChannel(val label: String) {
    MESSAGES("Messages"),
    CHAT("Chat"),
    EMAIL("Email"),
    MORE("More")
}

@Composable
internal fun ShareChannelsRow(
    onChannelClick: (ShareChannel) -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Share via", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShareChannel.entries.forEach { channel ->
                val (badgeBg, badgeBorder, iconTint) = when (channel) {
                    ShareChannel.MESSAGES, ShareChannel.EMAIL -> Triple(
                        colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.75f),
                        colorScheme.primary.copy(alpha = 0.35f),
                        colorScheme.primary
                    )
                    ShareChannel.CHAT -> Triple(
                        colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.75f),
                        colorScheme.secondary.copy(alpha = 0.35f),
                        colorScheme.secondary
                    )
                    ShareChannel.MORE -> Triple(
                        colorScheme.surfaceContainerHigh,
                        colorScheme.outlineVariant.copy(alpha = 0.50f),
                        colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, border, RoundedCornerShape(16.dp))
                        .clickable { onChannelClick(channel) }
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeBg)
                            .border(1.dp, badgeBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when (channel) {
                            ShareChannel.MESSAGES -> SmsBubbleIcon(tint = iconTint, size = 20.dp)
                            ShareChannel.CHAT -> ChatDotsIcon(tint = iconTint, size = 20.dp)
                            ShareChannel.EMAIL -> MailEnvelopeIcon(tint = iconTint, size = 20.dp)
                            ShareChannel.MORE -> ShareGlyphIcon(tint = iconTint, size = 20.dp)
                        }
                    }
                    Text(
                        text = channel.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun InviteMessageCard(
    inviteMessage: String,
    msgCopied: Boolean,
    toastMessage: String?,
    onCopyMessage: () -> Unit
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.70f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
    val innerBg = if (glass.isDark) colorScheme.background.copy(alpha = 0.50f) else colorScheme.surfaceContainerLow

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                EditNoteIcon(tint = colorScheme.secondary, size = 18.dp)
                Text("Invite Message", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.50f), CircleShape)
                    .clickable(onClick = onCopyMessage)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (msgCopied) {
                    CheckGlyphIcon(tint = colorScheme.primary, size = 14.dp)
                } else {
                    CopyGlyphIcon(tint = colorScheme.onSurface, size = 14.dp)
                }
                Text(
                    text = if (msgCopied) "Copied" else "Copy Text",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msgCopied) colorScheme.primary else colorScheme.onSurface
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(innerBg)
                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Text(
                text = inviteMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            visible = !toastMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.80f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CheckCircleIcon(tint = colorScheme.primary, size = 18.dp)
                Text(
                    text = toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

internal fun launchShareChannel(context: Context, channel: ShareChannel, shareText: String) {
    when (channel) {
        ShareChannel.MESSAGES -> {
            val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply { putExtra("sms_body", shareText); if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (runCatching { context.startActivity(sms) }.isFailure) launchSystemChooser(context, shareText)
        }
        ShareChannel.EMAIL -> {
            val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply { putExtra(Intent.EXTRA_SUBJECT, "WorshipHim Music — Download & Worship Together"); putExtra(Intent.EXTRA_TEXT, shareText); if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (runCatching { context.startActivity(email) }.isFailure) launchSystemChooser(context, shareText)
        }
        ShareChannel.CHAT, ShareChannel.MORE -> launchSystemChooser(context, shareText)
    }
}

private fun launchSystemChooser(context: Context, shareText: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "WorshipHim Music"); putExtra(Intent.EXTRA_TEXT, shareText) }
    val chooser = Intent.createChooser(sendIntent, "Share WorshipHim Music").apply { if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    runCatching { context.startActivity(chooser) }
}
