package com.casipong.worshiphim.music.core.ui.components

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.InAppUpdateDownloader
import java.io.File

@Composable
fun rememberHasAppUpdate(): Boolean {
    val context = LocalContext.current
    val store = remember(context) {
        (context.applicationContext as? WorshipHimApplication)?.container?.worshipUpdatesStore
    }
    val result by (store?.appUpdateResult?.collectAsState() ?: remember { mutableStateOf(null) })
    return result is AppUpdateCheckResult.UpdateAvailable
}

@Stable
class InAppInstallLauncher(
    private val context: Context,
    private val requestPermission: () -> Unit,
    private val onSetPendingFile: (File?) -> Unit
) {
    fun installOrRequestPermission(apkFile: File) {
        if (InAppUpdateDownloader.canInstallPackages(context)) {
            onSetPendingFile(null)
            InAppUpdateDownloader.launchApkInstaller(context, apkFile)
        } else {
            onSetPendingFile(apkFile)
            requestPermission()
        }
    }
}

@Composable
fun rememberInAppInstallLauncher(
    onPermissionDenied: () -> Unit = {}
): InAppInstallLauncher {
    val context = LocalContext.current
    var pendingFile by remember { mutableStateOf<File?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingFile
        pendingFile = null
        if (file != null && InAppUpdateDownloader.canInstallPackages(context)) {
            InAppUpdateDownloader.launchApkInstaller(context, file)
        } else if (file != null) {
            onPermissionDenied()
        }
    }

    return remember(context, permissionLauncher) {
        InAppInstallLauncher(
            context = context,
            requestPermission = {
                runCatching {
                    permissionLauncher.launch(InAppUpdateDownloader.createInstallPermissionIntent(context))
                }
            },
            onSetPendingFile = { pendingFile = it }
        )
    }
}

fun formatApkMb(bytes: Long): String = "%.1f MB".format(bytes / (1024f * 1024f))
