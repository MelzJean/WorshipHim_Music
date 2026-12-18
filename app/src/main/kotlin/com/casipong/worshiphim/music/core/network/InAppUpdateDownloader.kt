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
        val cachedFile = findCachedApk(appContext, version, expectedBytes)
        if (cachedFile != null) {
            _state.value = InAppUpdateState.ReadyToInstall(version, cachedFile)
            return
        }

        downloadJob?.cancel()
        downloadJob = scope.launch {
            downloadApkInternal(appContext, version, downloadUrl, expectedBytes, emitErrors = true)
        }
    }

    /** Downloads the update APK synchronously on the caller's coroutine for background workers. */
    suspend fun downloadApkForBackground(
        context: Context,
        version: String,
        downloadUrl: String,
        expectedBytes: Long? = null
    ): File? {
        val appContext = context.applicationContext
        findCachedApk(appContext, version, expectedBytes)?.let { cached ->
            _state.value = InAppUpdateState.ReadyToInstall(version, cached)
            return cached
        }
        val current = _state.value
        if (current is InAppUpdateState.Downloading && current.version == version) return null
        return downloadApkInternal(appContext, version, downloadUrl, expectedBytes, emitErrors = false)
    }

    fun findCachedApk(
        context: Context,
        version: String,
        expectedBytes: Long? = null
    ): File? {
        val updatesDir = File(context.applicationContext.cacheDir, "updates")
        val targetFile = targetApkFile(updatesDir, version)
        val valid = targetFile.isFile && targetFile.length() > 0L &&
            (expectedBytes == null || expectedBytes <= 0L || targetFile.length() == expectedBytes)
        return targetFile.takeIf { valid }
    }

    private fun targetApkFile(updatesDir: File, version: String): File {
        val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(updatesDir, "worshiphim-$safeVersion.apk")
    }

    private suspend fun downloadApkInternal(
        appContext: Context,
        version: String,
        downloadUrl: String,
        expectedBytes: Long?,
        emitErrors: Boolean
    ): File? = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        val targetFile = targetApkFile(updatesDir, version)
        val tempFile = File(updatesDir, "${targetFile.name}.tmp")
        _state.value = InAppUpdateState.Downloading(version, 0L, expectedBytes)
        var connection: HttpURLConnection? = null
        try {
            cleanupOldUpdates(updatesDir, keepName = targetFile.name)
            if (tempFile.exists()) tempFile.delete()

            connection = openFollowingRedirects(downloadUrl)
            val code = connection.responseCode
            if (code !in 200..299) {
                if (emitErrors) _state.value = InAppUpdateState.Error(version, "Download failed (HTTP $code).")
                else _state.value = InAppUpdateState.Idle
                return@withContext null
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
                return@withContext null
            }

            if (downloaded <= 0L || !tempFile.renameTo(targetFile)) {
                tempFile.delete()
                if (emitErrors) _state.value = InAppUpdateState.Error(version, "Downloaded APK file is incomplete.")
                else _state.value = InAppUpdateState.Idle
                return@withContext null
            }

            _state.value = InAppUpdateState.ReadyToInstall(version, targetFile)
            targetFile
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            if (emitErrors) {
                _state.value = InAppUpdateState.Error(
                    version = version,
                    message = e.message?.takeIf { it.isNotBlank() }
                        ?: "Could not download the update. Check your connection."
                )
            } else {
                _state.value = InAppUpdateState.Idle
            }
            null
        } finally {
            connection?.disconnect()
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

    fun createApkInstallIntent(context: Context, apkFile: File): Intent? {
        if (!apkFile.isFile) return null
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }.getOrNull()
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        val intent = createApkInstallIntent(context, apkFile) ?: return false
        return runCatching {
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
