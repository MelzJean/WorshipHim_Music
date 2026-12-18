package com.casipong.worshiphim.music.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.core.network.InAppUpdateDownloader
import com.casipong.worshiphim.music.core.network.InAppUpdateState
import com.casipong.worshiphim.music.core.ui.components.LiquidGlassDialog
import com.casipong.worshiphim.music.core.ui.components.formatApkMb
import com.casipong.worshiphim.music.core.ui.components.rememberInAppInstallLauncher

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
    val downloadState by InAppUpdateDownloader.state.collectAsState()
    var permissionDeniedHint by remember { mutableStateOf(false) }
    val installLauncher = rememberInAppInstallLauncher(
        onPermissionDenied = { permissionDeniedHint = true }
    )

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
            val activeState = downloadState
            LaunchedEffect(activeState) {
                if (activeState is InAppUpdateState.ReadyToInstall &&
                    activeState.version == result.latestVersion &&
                    InAppUpdateDownloader.canInstallPackages(context)
                ) {
                    InAppUpdateDownloader.launchApkInstaller(context, activeState.apkFile)
                }
            }

            when {
                activeState is InAppUpdateState.Downloading && activeState.version == result.latestVersion -> {
                    val total = activeState.totalBytes?.takeIf { it > 0L }
                    val progress = total?.let { (activeState.bytesDownloaded.toFloat() / it).coerceIn(0f, 1f) }
                    val progressLabel = if (total != null && progress != null) {
                        "${formatApkMb(activeState.bytesDownloaded)} / ${formatApkMb(total)} (${(progress * 100).toInt()}%)"
                    } else {
                        "${formatApkMb(activeState.bytesDownloaded)} downloaded"
                    }
                    LiquidGlassDialog(
                        title = "Downloading v${result.latestVersion}",
                        message = "Downloading update inside WorshipHim Music...",
                        confirmLabel = "Hide",
                        dismissLabel = "Cancel",
                        onConfirm = onDismiss,
                        onDismiss = {
                            InAppUpdateDownloader.cancelDownload()
                            onDismiss()
                        },
                        extraContent = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val barModifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                if (progress != null) {
                                    LinearProgressIndicator(progress = { progress }, modifier = barModifier)
                                } else {
                                    LinearProgressIndicator(modifier = barModifier)
                                }
                                Text(
                                    text = progressLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
                activeState is InAppUpdateState.ReadyToInstall && activeState.version == result.latestVersion -> {
                    val hasPermission = InAppUpdateDownloader.canInstallPackages(context)
                    LiquidGlassDialog(
                        title = if (hasPermission) "Ready to Install • v${result.latestVersion}" else "Install Permission Needed",
                        message = when {
                            hasPermission -> "Update v${result.latestVersion} is downloaded and ready to install."
                            permissionDeniedHint -> "Please enable \"Allow from this source\" in Settings so WorshipHim Music can install v${result.latestVersion}."
                            else -> "Update v${result.latestVersion} is downloaded! Tap Allow & Install to grant install permission."
                        },
                        confirmLabel = if (hasPermission) "Install Now" else "Allow & Install",
                        dismissLabel = "Later",
                        onConfirm = {
                            permissionDeniedHint = false
                            installLauncher.installOrRequestPermission(activeState.apkFile)
                        },
                        onDismiss = onDismiss
                    )
                }
                activeState is InAppUpdateState.Error && activeState.version == result.latestVersion -> {
                    LiquidGlassDialog(
                        title = "Download Failed",
                        message = activeState.message,
                        confirmLabel = if (result.apkDownloadUrl != null) "Retry" else "OK",
                        dismissLabel = if (result.apkDownloadUrl != null) "Close" else null,
                        onConfirm = {
                            val url = result.apkDownloadUrl
                            if (url != null) {
                                InAppUpdateDownloader.startDownload(context, result.latestVersion, url, result.apkSizeBytes)
                            } else {
                                InAppUpdateDownloader.reset()
                                onDismiss()
                            }
                        },
                        onDismiss = {
                            InAppUpdateDownloader.reset()
                            onDismiss()
                        }
                    )
                }
                else -> {
                    val sizeText = result.apkSizeBytes?.let { " (${formatApkMb(it)})" }.orEmpty()
                    val notesPreview = result.releaseNotes.lineSequence().take(6).joinToString("\n")
                    LiquidGlassDialog(
                        title = "Update Available • v${result.latestVersion}",
                        message = "${result.releaseTitle}$sizeText\n\n$notesPreview",
                        confirmLabel = if (result.apkDownloadUrl != null) "Download Update" else "View Release",
                        dismissLabel = "Later",
                        onConfirm = {
                            val apkUrl = result.apkDownloadUrl
                            if (apkUrl != null) {
                                InAppUpdateDownloader.startDownload(context, result.latestVersion, apkUrl, result.apkSizeBytes)
                            } else {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.releaseUrl)))
                                }
                                onDismiss()
                            }
                        },
                        onDismiss = onDismiss
                    )
                }
            }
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
