package com.casipong.worshiphim.music.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current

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
            val sizeText = result.apkSizeBytes?.let { bytes ->
                val mb = bytes / (1024f * 1024f)
                " (%.1f MB)".format(mb)
            }.orEmpty()
            val notesPreview = result.releaseNotes.lineSequence().take(6).joinToString("\n")
            LiquidGlassDialog(
                title = "Update Available • v${result.latestVersion}",
                message = "${result.releaseTitle}$sizeText\n\n$notesPreview",
                confirmLabel = if (result.apkDownloadUrl != null) "Download APK" else "View Release",
                dismissLabel = "Later",
                onConfirm = {
                    val targetUrl = result.apkDownloadUrl ?: result.releaseUrl
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                    }
                    onDismiss()
                },
                onDismiss = onDismiss
            )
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
