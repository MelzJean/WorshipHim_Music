package com.casipong.worshiphim.music.core.audio

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface MinusOneModelState {
    data object NotDownloaded : MinusOneModelState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : MinusOneModelState
    data object Verifying : MinusOneModelState
    data class Ready(val modelFile: File) : MinusOneModelState
    data class Error(val message: String) : MinusOneModelState
}

class MinusOneModelManager(
    private val context: Context,
    private val client: OkHttpClient = defaultClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _modelState = MutableStateFlow<MinusOneModelState>(MinusOneModelState.NotDownloaded)
    val modelState: StateFlow<MinusOneModelState> = _modelState.asStateFlow()

    private val _activeMinusOneTrackId = MutableStateFlow<String?>(null)
    val activeMinusOneTrackId: StateFlow<String?> = _activeMinusOneTrackId.asStateFlow()

    private val _pendingOpenKaraokeLyrics = MutableStateFlow(false)
    val pendingOpenKaraokeLyrics: StateFlow<Boolean> = _pendingOpenKaraokeLyrics.asStateFlow()

    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { mkdirs() }

    private val modelFile: File
        get() = File(modelsDir, MODEL_FILE_NAME)

    private val tempFile: File
        get() = File(modelsDir, "$MODEL_FILE_NAME.tmp")

    init {
        scope.launch { checkExistingModel() }
    }

    fun toggleMinusOne(trackId: String): Boolean {
        val turningOn = _activeMinusOneTrackId.value != trackId
        _activeMinusOneTrackId.value = if (turningOn) trackId else null
        return turningOn
    }

    fun startDownload() {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            if (checkExistingModel()) {
                return@launch
            }
            performDownload()
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        runCatching { tempFile.delete() }
        _modelState.value = MinusOneModelState.NotDownloaded
    }

    fun enableMinusOneForTrack(trackId: String, openKaraokeLyrics: Boolean = false) {
        _activeMinusOneTrackId.value = trackId
        if (openKaraokeLyrics) _pendingOpenKaraokeLyrics.value = true
    }

    fun clearIfDifferentTrack(currentTrackId: String) {
        val active = _activeMinusOneTrackId.value
        if (active != null && active != currentTrackId) {
            _activeMinusOneTrackId.value = null
        }
    }

    fun consumeOpenKaraokeLyrics(): Boolean {
        val pending = _pendingOpenKaraokeLyrics.value
        if (pending) _pendingOpenKaraokeLyrics.value = false
        return pending
    }

    fun disableMinusOne() {
        _activeMinusOneTrackId.value = null
    }

    private fun checkExistingModel(): Boolean {
        val target = modelFile
        if (!target.isFile || target.length() <= 0L) {
            _modelState.value = MinusOneModelState.NotDownloaded
            return false
        }
        val hash = sha256Hex(target)
        return if (hash.equals(EXPECTED_SHA256, ignoreCase = true)) {
            _modelState.value = MinusOneModelState.Ready(target)
            true
        } else {
            runCatching { target.delete() }
            _modelState.value = MinusOneModelState.NotDownloaded
            false
        }
    }

    private fun performDownload() {
        _modelState.value = MinusOneModelState.Downloading(0f, 0L, EXPECTED_SIZE_BYTES)
        try {
            val request = Request.Builder().url(MODEL_URL).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: error("Empty response body")
                val contentLength = body.contentLength().takeIf { it > 0L } ?: EXPECTED_SIZE_BYTES
                val tmp = tempFile
                if (tmp.exists()) tmp.delete()

                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val progress = (downloaded.toFloat() / contentLength).coerceIn(0f, 1f)
                            _modelState.value = MinusOneModelState.Downloading(progress, downloaded, contentLength)
                        }
                        output.flush()
                    }
                }

                _modelState.value = MinusOneModelState.Verifying
                val actualHash = sha256Hex(tmp)
                if (!actualHash.equals(EXPECTED_SHA256, ignoreCase = true)) {
                    tmp.delete()
                    error("Model verification failed (SHA-256 mismatch)")
                }

                val target = modelFile
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                _modelState.value = MinusOneModelState.Ready(target)
            }
        } catch (ce: CancellationException) {
            runCatching { tempFile.delete() }
            _modelState.value = MinusOneModelState.NotDownloaded
            throw ce
        } catch (t: Throwable) {
            runCatching { tempFile.delete() }
            _modelState.value = MinusOneModelState.Error(t.message ?: "Unable to download Minus-One model")
        }
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val MODEL_FILE_NAME = "UVR-MDX-NET-Inst_1.onnx"
        const val MODEL_URL = "https://huggingface.co/seanghay/uvr_models/resolve/main/UVR-MDX-NET-Inst_1.onnx"
        const val EXPECTED_SHA256 = "6ca53f94b7a0cbb04fcfcc8f3ea5ec1ae22cd8ad044f5e673588859f83976f5e"
        private const val EXPECTED_SIZE_BYTES = 70_040_000L

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
