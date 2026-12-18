package com.casipong.worshiphim.music.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.core.ui.components.LiquidGlassDialog

suspend fun performGitHubUpdateCheck(
    showDialog: Boolean,
    onStateChange: (SettingsUpdateUiState) -> Unit,
    onDialogResult: (AppUpdateCheckResult) -> Unit
) {
    onStateChange(SettingsUpdateUiState(isChecking = true))
    val result = GitHubUpdateChecker.checkLatestRelease()
    if (showDialog || result !is AppUpdateCheckResult.Error) {
        onStateChange(
            SettingsUpdateUiState(
                isChecking = false,
                checkedOnce = true,
                availableVersion = (result as? AppUpdateCheckResult.UpdateAvailable)?.latestVersion
            )
        )
    } else {
        onStateChange(SettingsUpdateUiState(isChecking = false))
    }
    if (showDialog) onDialogResult(result)
}

@Immutable
data class SettingsUpdateUiState(
    val isChecking: Boolean = false,
    val checkedOnce: Boolean = false,
    val availableVersion: String? = null
) {
    fun statusText(versionTag: String, buildNum: Int): String = when {
        isChecking -> "Checking GitHub Releases..."
        availableVersion != null -> "New version v$availableVersion available!"
        checkedOnce -> "You are on the latest version • $versionTag"
        else -> "$versionTag (Build $buildNum)"
    }

    fun buttonLabel(): String = when {
        isChecking -> "Checking..."
        availableVersion != null -> "Update"
        checkedOnce -> "Up to Date"
        else -> "Check Now"
    }
}

@Composable
fun SettingsUpdateDialog(
    result: AppUpdateCheckResult?,
    onDismiss: () -> Unit
) {
    if (result == null) return

    when (result) {
        is AppUpdateCheckResult.UpToDate -> {
            LiquidGlassDialog(
                title = "You’re Up to Date",
                message = "WorshipHim Music v${result.currentVersion} (Build ${BuildConfig.VERSION_CODE}) is the latest release.",
                confirmLabel = "OK",
                dismissLabel = null,
                onConfirm = onDismiss,
                onDismiss = onDismiss
            )
        }
        is AppUpdateCheckResult.UpdateAvailable -> {
            UpdateAvailableModal(result = result, onDismiss = onDismiss)
        }
        is AppUpdateCheckResult.Error -> {
            LiquidGlassDialog(
                title = "Update Check Failed",
                message = result.message,
                confirmLabel = "OK",
                dismissLabel = null,
                onConfirm = onDismiss,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
internal fun DownloadArrowGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cx = size.width * 0.5f
        drawLine(tint, Offset(cx, size.height * 0.15f), Offset(cx, size.height * 0.65f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.46f)
            lineTo(cx, size.height * 0.68f)
            lineTo(size.width * 0.72f, size.height * 0.46f)
        }
        drawPath(arrow, tint, style = stroke)
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.18f, size.height * 0.80f),
            size = Size(size.width * 0.64f, size.height * 0.10f),
            cornerRadius = CornerRadius(size.minDimension * 0.05f)
        )
    }
}

internal fun parseUpdateHighlights(notes: String, fallbackTitle: String): List<String> {
    val lines = notes.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .toList()
    val bulletLines = lines
        .filter { it.startsWith("- ") || it.startsWith("* ") || it.startsWith("• ") }
        .map { it.removePrefix("- ").removePrefix("* ").removePrefix("• ").trim() }
        .filter { it.isNotBlank() }
        .take(3)
    if (bulletLines.isNotEmpty()) return bulletLines
    val plainLines = lines.take(3)
    return plainLines.ifEmpty { listOf(fallbackTitle.ifBlank { "Bug fixes and performance improvements." }) }
}
