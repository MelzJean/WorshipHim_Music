package com.casipong.worshiphim.music.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.InAppUpdateDownloader
import com.casipong.worshiphim.music.core.network.InAppUpdateState
import com.casipong.worshiphim.music.core.ui.components.rememberInAppInstallLauncher
import com.casipong.worshiphim.music.core.ui.theme.LocalLiquidGlassColors

@Composable
fun UpdateAvailableModal(
    result: AppUpdateCheckResult.UpdateAvailable,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val downloadState by InAppUpdateDownloader.state.collectAsState()
    var permissionDeniedHint by remember { mutableStateOf(false) }
    val installLauncher = rememberInAppInstallLauncher(
        onPermissionDenied = { permissionDeniedHint = true }
    )

    LaunchedEffect(downloadState) {
        val state = downloadState
        if (state is InAppUpdateState.ReadyToInstall &&
            state.version == result.latestVersion &&
            InAppUpdateDownloader.canInstallPackages(context)
        ) {
            InAppUpdateDownloader.launchApkInstaller(context, state.apkFile)
        }
    }

    val isDownloading = downloadState is InAppUpdateState.Downloading &&
        (downloadState as InAppUpdateState.Downloading).version == result.latestVersion
    val isReady = downloadState is InAppUpdateState.ReadyToInstall &&
        (downloadState as InAppUpdateState.ReadyToInstall).version == result.latestVersion
    val errorState = (downloadState as? InAppUpdateState.Error)?.takeIf { it.version == result.latestVersion }

    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalLiquidGlassColors.current
    val currentVersion = BuildConfig.VERSION_NAME.substringBefore("-")
    val highlights = remember(result.releaseNotes, result.releaseTitle) {
        parseUpdateHighlights(result.releaseNotes, result.releaseTitle)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                                colorScheme.surfaceContainer.copy(alpha = 0.96f),
                                colorScheme.surfaceContainerLow.copy(alpha = 0.98f)
                            )
                        )
                    )
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UpdateModalHeader(result = result)
                UpdateVersionRow(currentVersion = currentVersion, latestVersion = result.latestVersion)
                UpdateHighlightsCard(
                    highlights = highlights,
                    onOpenReleaseNotes = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.releaseUrl)))
                        }
                    }
                )

                AnimatedVisibility(
                    visible = isDownloading || isReady || errorState != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    UpdateProgressSection(
                        downloadState = downloadState,
                        latestVersion = result.latestVersion,
                        hasInstallPermission = InAppUpdateDownloader.canInstallPackages(context),
                        permissionDeniedHint = permissionDeniedHint
                    )
                }

                UpdateActionButtons(
                    isDownloading = isDownloading,
                    isReady = isReady,
                    isError = errorState != null,
                    hasApkUrl = result.apkDownloadUrl != null,
                    hasInstallPermission = InAppUpdateDownloader.canInstallPackages(context),
                    onPrimaryClick = {
                        when {
                            isReady -> {
                                permissionDeniedHint = false
                                val file = (downloadState as InAppUpdateState.ReadyToInstall).apkFile
                                installLauncher.installOrRequestPermission(file)
                            }
                            result.apkDownloadUrl != null -> {
                                InAppUpdateDownloader.startDownload(
                                    context,
                                    result.latestVersion,
                                    result.apkDownloadUrl,
                                    result.apkSizeBytes
                                )
                            }
                            else -> {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.releaseUrl)))
                                }
                                onDismiss()
                            }
                        }
                    },
                    onSecondaryClick = {
                        if (isDownloading) InAppUpdateDownloader.cancelDownload()
                        else if (errorState != null) InAppUpdateDownloader.reset()
                        onDismiss()
                    }
                )
            }
        }
    }
}
