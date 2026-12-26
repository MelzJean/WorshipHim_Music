package com.casipong.worshiphim.music.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.components.LiquidGlassDialog
import com.casipong.worshiphim.music.feature.support.CoffeeCupIcon

private val RESET_TIME_REGEX = Regex("""Try again in\s+([0-9]{1,2}:[0-9]{2}:[0-9]{2})""", RegexOption.IGNORE_CASE)

@Composable
fun MinusOneQuotaDialog(
    rawErrorMessage: String,
    onSupportDeveloper: () -> Unit,
    onDismiss: () -> Unit
) {
    val resetCountdown = remember(rawErrorMessage) {
        RESET_TIME_REGEX.find(rawErrorMessage)?.groupValues?.getOrNull(1)
    }
    val resetLine = if (!resetCountdown.isNullOrBlank()) {
        "Free GPU quota will automatically restore after 24 hours (resets in $resetCountdown)."
    } else {
        "Free GPU quota will automatically restore after 24 hours."
    }

    val message =
        "The developer currently uses the free AI server package for Minus-One vocal removal, and today's daily limit has been reached.\n\n" +
            "$resetLine\n\n" +
            "Songs already separated in the shared library still work anytime! You can also support the developer to help cover a PRO subscription for more daily Minus-One capacity."

    val colorScheme = MaterialTheme.colorScheme
    val badgeShape = RoundedCornerShape(14.dp)

    LiquidGlassDialog(
        title = "Daily Minus-One Limit Reached",
        message = message,
        confirmLabel = "Support Developer",
        onConfirm = onSupportDeveloper,
        onDismiss = onDismiss,
        dismissLabel = "Got It"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(badgeShape)
                .background(colorScheme.secondary.copy(alpha = 0.14f))
                .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), badgeShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CoffeeCupIcon(tint = colorScheme.secondary, size = 18.dp)
            Text(
                text = "Help upgrade WorshipHim Music to PRO GPU capacity",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurface
            )
        }
    }
}
