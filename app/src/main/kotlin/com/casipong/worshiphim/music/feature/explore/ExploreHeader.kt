package com.casipong.worshiphim.music.feature.explore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.core.ui.theme.rememberAdaptiveSearchBarColors
import com.casipong.worshiphim.music.feature.home.SearchGlyphIcon
import com.casipong.worshiphim.music.feature.home.ThemeModeIcon

@Composable
internal fun ExploreHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenRecentlyPlayed: () -> Unit = {}
) {
    val glass = LocalLiquidGlassColors.current
    val colorScheme = MaterialTheme.colorScheme
    val headerBg = if (glass.isDark) {
        colorScheme.surface.copy(alpha = 0.70f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }
    var isFocused by remember { mutableStateOf(false) }
    val searchColors = rememberAdaptiveSearchBarColors(
        isFocused = isFocused,
        hasQuery = query.isNotEmpty()
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .padding(top = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Explore Gospel & CCM",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val iconBg = colorScheme.surfaceContainerLowest.copy(alpha = if (glass.isDark) 0.14f else 0.90f)
                    val iconBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.45f else 0.60f)
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(iconBg).border(1.dp, iconBorder, CircleShape).clickable(onClick = onOpenRecentlyPlayed),
                        contentAlignment = Alignment.Center
                    ) {
                        ExploreHistoryIcon(tint = colorScheme.primary)
                    }
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(iconBg).border(1.dp, iconBorder, CircleShape).clickable(onClick = onToggleTheme),
                        contentAlignment = Alignment.Center
                    ) {
                        ThemeModeIcon(isDark = glass.isDark, tint = colorScheme.secondary, size = 18.dp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (glass.isDark) 8.dp else 4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(searchColors.container)
                    .border(1.dp, searchColors.border, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SearchGlyphIcon(
                    tint = searchColors.iconTint,
                    size = 18.dp,
                    modifier = Modifier.clickable(onClick = onSearchSubmit)
                )

                Box(modifier = Modifier.weight(1f)) {
                    var textFieldValue by remember {
                        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
                    }
                    LaunchedEffect(query) {
                        if (textFieldValue.text != query) {
                            textFieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
                        }
                    }
                    if (query.isEmpty()) {
                        Text(
                            text = "Search gospel songs, CCM artists, or hymns...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = searchColors.placeholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { newValue ->
                            textFieldValue = newValue
                            if (newValue.text != query) {
                                onQueryChange(newValue.text)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.30f else 0.50f)
        )
    }
}

@Composable
private fun ExploreHistoryIcon(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val u = size.width / 24f; val sw = 1.9.dp.toPx()
        drawCircle(tint, 8.5f * u, Offset(12f * u, 12f * u), style = Stroke(sw))
        drawLine(tint, Offset(12f * u, 7.5f * u), Offset(12f * u, 12.2f * u), sw, StrokeCap.Round)
        drawLine(tint, Offset(12f * u, 12.2f * u), Offset(15.2f * u, 14f * u), sw, StrokeCap.Round)
    }
}
