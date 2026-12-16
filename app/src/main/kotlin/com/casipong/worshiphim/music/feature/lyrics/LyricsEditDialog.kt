package com.casipong.worshiphim.music.feature.lyrics

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun LyricsEditDialog(
    songTitle: String,
    initialLyrics: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    artistName: String = "",
    currentPositionMs: Long = 0L
) {
    val context = LocalContext.current
    var draft by remember(initialLyrics) { mutableStateOf(initialLyrics) }
    var isLrcMode by remember(initialLyrics) {
        mutableStateOf(initialLyrics.isBlank() || initialLyrics.contains("["))
    }
    var statusText by remember(initialLyrics) { mutableStateOf("Unsaved draft") }

    val importLrcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val loaded = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!loaded.isNullOrBlank()) {
                draft = loaded
                isLrcMode = loaded.contains("[")
                statusText = "Imported .lrc"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler(onBack = onDismiss)
        val glass = LocalLiquidGlassColors.current
        val colorScheme = MaterialTheme.colorScheme
        val cardBg = if (glass.isDark) colorScheme.surfaceContainer.copy(alpha = 0.75f) else colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
        val cardBorder = colorScheme.outlineVariant.copy(alpha = if (glass.isDark) 0.50f else 0.65f)
        val lineCount = remember(draft) { countLyricLines(draft) }
        val formattedTimestamp = remember(currentPositionMs) { formatLrcTimestamp(currentPositionMs) }

        Box(modifier = Modifier.fillMaxSize().background(colorScheme.background)) {
            AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

            Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
                LyricsEditorHeader(
                    songTitle = songTitle,
                    artistName = artistName,
                    onBack = onDismiss,
                    onSave = { onSave(draft); onDismiss() }
                )

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LyricsFormatModeToggle(isLrcMode = isLrcMode, onModeChange = { isLrcMode = it })

                    LyricsToolbarRow(
                        formattedTimestamp = formattedTimestamp,
                        onInsertTimestamp = {
                            val prefix = if (draft.trim().isNotEmpty()) "\n" else ""
                            draft = "$draft$prefix$formattedTimestamp "
                            statusText = "Unsaved draft"
                        },
                        onCleanLines = {
                            draft = cleanLyricLines(draft, stripTimestamps = !isLrcMode)
                            statusText = "Cleaned lines"
                        },
                        onClear = {
                            draft = ""
                            statusText = "Cleared"
                        }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isLrcMode) "Paste [mm:ss.xx] LRC timestamps or plain lyrics" else "Plain lyrics mode (no timestamps required)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$lineCount ${if (lineCount == 1) "line" else "lines"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = colorScheme.primary
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = 0.25f))

                        val editorStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isLrcMode) FontFamily.Monospace else FontFamily.Default,
                            color = colorScheme.onSurface
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = "[00:12.00] Line 1\n[00:18.50] Line 2\n\nOr paste plain lyrics...",
                                    style = editorStyle.copy(color = colorScheme.onSurfaceVariant.copy(alpha = 0.65f))
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { draft = it; statusText = "Unsaved draft" },
                                textStyle = editorStyle,
                                cursorBrush = SolidColor(colorScheme.primary),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cardBg)
                                .border(1.dp, cardBorder, CircleShape)
                                .clickable { importLrcLauncher.launch(arrayOf("*/*")) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(text = "Import .lrc File", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
