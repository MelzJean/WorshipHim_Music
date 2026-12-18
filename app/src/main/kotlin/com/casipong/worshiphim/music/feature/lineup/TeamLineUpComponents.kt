package com.casipong.worshiphim.music.feature.lineup

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casipong.worshiphim.music.core.domain.model.TeamLineUpSongItem
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.PlayPauseGlyph
import com.casipong.worshiphim.music.feature.home.WorshipArtwork
import com.casipong.worshiphim.music.feature.player.LocalInspectTrack

@Composable
fun ServiceInfoCard(
    teamMembers: List<WorshipMinistry>,
    songCount: Int = 0,
    onRehearseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val gradient = Brush.linearGradient(
        listOf(
            colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.55f),
            colorScheme.surfaceContainer.copy(alpha = if (glass.isDark) 0.80f else 0.92f)
        )
    )
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(if (glass.isDark) 12.dp else 4.dp, shape)
            .clip(shape)
            .background(gradient)
            .border(1.dp, border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "SUNDAY 9:00 AM SERVICE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = colorScheme.secondary
                )
                Text(
                    text = "Main Sanctuary Setlist",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onSurface
                )
                Text(
                    text = if (songCount > 0) "$songCount songs • WorshipHim Sync" else "0 songs • WorshipHim Sync",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(if (songCount > 0) 8.dp else 0.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (songCount > 0) colorScheme.primary else colorScheme.surfaceContainerHighest)
                    .clickable(onClick = onRehearseClick),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseGlyph(
                    isPlaying = false,
                    tint = if (songCount > 0) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    size = 20.dp
                )
            }
        }

        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                teamMembers.take(3).forEachIndexed { idx, member ->
                    WorshipArtwork(
                        artworkUrl = member.avatarUrl,
                        contentDescription = member.name,
                        accentColor = Color(member.accentHue),
                        modifier = Modifier
                            .offset(x = (-8 * idx).dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .border(2.dp, colorScheme.background, CircleShape)
                    )
                }
            }

            Text(
                text = "6 team members",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TeamLineUpSongRow(
    item: TeamLineUpSongItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (glass.isDark) {
        colorScheme.surfaceContainer.copy(alpha = 0.65f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    }
    val border = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.40f else 0.60f)
    val shape = RoundedCornerShape(16.dp)

    val badgeBg = if (item.useSecondaryBadge) {
        colorScheme.secondaryContainer.copy(alpha = if (glass.isDark) 0.35f else 0.75f)
    } else {
        colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.25f else 0.70f)
    }
    val badgeColor = if (item.useSecondaryBadge) colorScheme.secondary else colorScheme.primary
    val onInspectTrack = LocalInspectTrack.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, border, shape)
            .combinedClickable(onClick = onClick, onLongClick = { onInspectTrack(item.track) })
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = item.orderNumber,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = if (item.orderNumber == "01") colorScheme.secondary else colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(24.dp)
        )

        WorshipArtwork(
            artworkUrl = item.track.artworkUrl,
            contentDescription = item.title,
            accentColor = Color(item.track.accentHue),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.roleAndArtist,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(badgeBg)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = item.bpmLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = badgeColor
            )
        }
    }
}
