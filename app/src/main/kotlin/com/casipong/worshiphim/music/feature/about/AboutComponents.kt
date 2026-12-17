package com.casipong.worshiphim.music.feature.about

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.artist.ArrowBackIcon
import com.casipong.worshiphim.music.feature.library.ChevronRightIcon
import com.casipong.worshiphim.music.feature.support.CheckGlyphIcon
import com.casipong.worshiphim.music.feature.support.CopyGlyphIcon

@Composable
internal fun AboutTopBar(versionTag: String, onBack: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.surface.copy(alpha = if (glass.isDark) 0.75f else 0.88f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainer.copy(alpha = 0.75f))
                    .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                ArrowBackIcon(tint = colorScheme.onSurface, size = 18.dp)
            }
            Text("About", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.75f))
                    .border(1.dp, colorScheme.secondary.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(versionTag, style = MaterialTheme.typography.labelSmall, color = colorScheme.secondary)
            }
        }
        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.30f))
    }
}

@Composable
internal fun DeveloperCard(
    devEmail: String,
    cardBg: Color,
    cardBorder: Color,
    dividerColor: Color,
    emailCopied: Boolean,
    onCopyEmail: () -> Unit,
    onEmailClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CodeBracketsIcon(tint = colorScheme.secondary, size = 18.dp)
            Text("Developer", style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.30f else 0.80f))
                    .border(1.dp, colorScheme.primary.copy(alpha = 0.40f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("MC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorScheme.primary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Melanio Casipong", style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                Text("Creator & Lead Developer", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = dividerColor)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GMAIL", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable(onClick = onCopyEmail)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (emailCopied) CheckGlyphIcon(tint = colorScheme.primary, size = 13.dp) else CopyGlyphIcon(tint = colorScheme.primary, size = 13.dp)
                    Text(if (emailCopied) "Copied!" else "Copy", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
                }
            }
            Text(
                text = devEmail,
                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                color = colorScheme.primary,
                modifier = Modifier.clickable(onClick = onEmailClick)
            )
        }
    }
}

@Composable
internal fun AboutLinkRow(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            icon()
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurface)
        }
        ChevronRightIcon(tint = colorScheme.onSurfaceVariant, size = 16.dp)
    }
}
