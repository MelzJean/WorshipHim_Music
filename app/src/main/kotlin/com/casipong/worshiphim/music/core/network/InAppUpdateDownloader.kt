package com.casipong.worshiphim.music.core.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface InAppUpdateState {
    data object Idle : InAppUpdateState

    data class Downloading(
        val version: String,
        val bytesDownloaded: Long,
        val totalBytes: Long?
    ) : InAppUpdateState

    data class ReadyToInstall(
        val version: String,
        val apkFile: File
    ) : InAppUpdateState

    data class Error(
        val version: String,
        val message: String
    ) : InAppUpdateState
}

object InAppUpdateDownloader {
    private const val MAX_REDIRECTS = 5
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val PROGRESS_EMIT_INTERVAL_MS = 120L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow<InAppUpdateState>(InAppUpdateState.Idle)
    val state: StateFlow<InAppUpdateState> = _state.asStateFlow()

    fun startDownload(
        context: Context,
        version: String,
        downloadUrl: String,
        expectedBytes: Long? = null
    ) {
        val current = _state.value
        if (current is InAppUpdateState.Downloading && current.version == version) return

        val appContext = context.applicationContext
        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(updatesDir, "worshiphim-$safeVersion.apk")

        if (targetFile.isFile && targetFile.length() > 0L &&
            (expectedBytes == null || expectedBytes <= 0L || targetFile.length() == expectedBytes)
        ) {
            _state.value = InAppUpdateState.ReadyToInstall(version, targetFile)
            return
        }

        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.value = InAppUpdateState.Downloading(version, 0L, expectedBytes)
            val tempFile = File(updatesDir, "worshiphim-$safeVersion.apk.tmp")
            var connection: HttpURLConnection? = null
            try {
                cleanupOldUpdates(updatesDir, keepName = targetFile.name)
                if (tempFile.exists()) tempFile.delete()

                connection = openFollowingRedirects(downloadUrl)
                val code = connection.responseCode
                if (code !in 200..299) {
                    _state.value = InAppUpdateState.Error(version, "Download failed (HTTP $code).")
                    return@launch
                }

                val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: expectedBytes
                var downloaded = 0L
                var lastEmitTime = 0L
                val buffer = ByteArray(16 * 1024)

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= PROGRESS_EMIT_INTERVAL_MS) {
                                lastEmitTime = now
                                _state.value = InAppUpdateState.Downloading(version, downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (!isActive) {
                    tempFile.delete()
                    return@launch
                }

                if (downloaded <= 0L || !tempFile.renameTo(targetFile)) {
                    tempFile.delete()
                    _state.value = InAppUpdateState.Error(version, "Downloaded APK file is incomplete.")
                    return@launch
                }

                _state.value = InAppUpdateState.ReadyToInstall(version, targetFile)
            } catch (e: CancellationException) {
                tempFile.delete()
                throw e
            } catch (e: Exception) {
                tempFile.delete()
                _state.value = InAppUpdateState.Error(
                    version = version,
                    message = e.message?.takeIf { it.isNotBlank() }
                        ?: "Could not download the update. Check your connection."
                )
            } finally {
                connection?.disconnect()
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.value = InAppUpdateState.Idle
    }

    fun reset() {
        if (_state.value !is InAppUpdateState.Downloading) {
            _state.value = InAppUpdateState.Idle
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun createInstallPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.isFile) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "WorshipHimMusic")
            }
            val status = conn.responseCode
            if (status in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing Location header.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading APK.")
    }

    private fun cleanupOldUpdates(updatesDir: File, keepName: String) {
        updatesDir.listFiles()?.forEach { file ->
            if (file.name != keepName) {
                file.delete()
            }
        }
    }
}
