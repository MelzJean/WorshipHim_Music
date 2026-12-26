package com.casipong.worshiphim.music.core.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class RemoteMinusOneClient(
    private val baseUrl: String = DEFAULT_SPACE_URL,
    private val datasetRepo: String = DEFAULT_DATASET_REPO,
    hfToken: String = ""
) {
    private val cleanToken: String =
        hfToken.trim().removePrefix("Bearer ").removePrefix("bearer ").trim()
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .readTimeout(240, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun tryDownloadSharedStem(
        sharedTrackKey: String,
        tempFileForExt: (String) -> File,
        onProgress: (Float) -> Unit
    ): Pair<File, String>? = withContext(Dispatchers.IO) {
        val safeKey = sharedTrackKey.trim()
        if (!safeKey.startsWith("yt-")) return@withContext null
        for (ext in SHARED_EXTENSIONS) {
            currentCoroutineContext().ensureActive()
            val cdnUrl = "https://huggingface.co/datasets/$datasetRepo/resolve/main/stems/$safeKey.$ext"
            val req = Request.Builder().url(cdnUrl).build()
            val hit = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body ?: return@use null
                Log.i(TAG, "Global stem cache HIT: $safeKey.$ext")
                val dest = tempFileForExt(ext)
                if (dest.exists()) dest.delete()
                val total = body.contentLength()
                var written = 0L
                val buf = ByteArray(32 * 1024)
                dest.outputStream().use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            written += n
                            if (total > 0L) {
                                onProgress(0.10f + (written.toFloat() / total).coerceIn(0f, 1f) * 0.89f)
                            }
                        }
                    }
                }
                if (dest.length() > 1024L) dest to ext else {
                    dest.delete()
                    null
                }
            }
            if (hit != null) return@withContext hit
        }
        Log.i(TAG, "Global stem cache MISS: $safeKey")
        null
    }

    suspend fun separateToStem(
        sourceFile: File,
        tempFileForExt: (String) -> File,
        onProgress: (Float) -> Unit
    ): Pair<File, String> = withContext(Dispatchers.IO) {
        val token = cleanToken
        onProgress(0.15f)
        val uploadedPath = uploadAudio(sourceFile, token)
        Log.i(TAG, "Uploaded audio to HF Space (auth=${token.isNotEmpty()}): $uploadedPath")

        onProgress(0.28f)
        val eventId = submitSeparationJob(uploadedPath, token)
        Log.i(TAG, "Submitted HF ZeroGPU job: event_id=$eventId")

        val outputUrl = awaitCompletionUrl(eventId, token, onProgress)
        val cleanUrl = outputUrl.substringBefore('?').lowercase()
        val ext = when {
            cleanUrl.endsWith(".flac") -> "flac"
            cleanUrl.endsWith(".m4a") -> "m4a"
            cleanUrl.endsWith(".wav") -> "wav"
            else -> "mp3"
        }
        Log.i(TAG, "HF ZeroGPU job complete, downloading .$ext stem")

        onProgress(0.88f)
        val destTempFile = tempFileForExt(ext)
        downloadOutputFile(outputUrl, destTempFile, token, onProgress)
        destTempFile to ext
    }

    private fun Request.Builder.withAuth(token: String): Request.Builder = apply {
        if (token.isNotBlank()) {
            header("Authorization", "Bearer $token")
            header("X-HF-Authorization", "Bearer $token")
        }
    }

    private suspend fun uploadAudio(sourceFile: File, token: String): String {
        currentCoroutineContext().ensureActive()
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files", sourceFile.name, sourceFile.asRequestBody("audio/*".toMediaType()))
            .build()
        val req = Request.Builder().url("$baseUrl/gradio_api/upload").withAuth(token).post(body).build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HF upload failed (HTTP ${resp.code}): ${text.take(160)}")
            return JSONArray(text).optString(0).takeIf { it.isNotBlank() }
                ?: error("HF upload returned empty path")
        }
    }

    private suspend fun submitSeparationJob(uploadedPath: String, token: String): String {
        currentCoroutineContext().ensureActive()
        val fileObj = JSONObject()
            .put("path", uploadedPath)
            .put("meta", JSONObject().put("_type", "gradio.FileData"))
        val payload = JSONObject().put("data", JSONArray().put(fileObj))
        val req = Request.Builder()
            .url("$baseUrl/gradio_api/call/separate")
            .withAuth(token)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HF submit failed (HTTP ${resp.code}): ${text.take(160)}")
            return JSONObject(text).optString("event_id").takeIf { it.isNotBlank() }
                ?: error("HF submit missing event_id")
        }
    }

    private suspend fun awaitCompletionUrl(
        eventId: String,
        token: String,
        onProgress: (Float) -> Unit
    ): String = coroutineScope {
        val req = Request.Builder()
            .url("$baseUrl/gradio_api/call/separate/$eventId")
            .withAuth(token)
            .header("Accept", "text/event-stream")
            .build()
        val startMs = System.currentTimeMillis()
        val ticker = launch {
            while (isActive) {
                delay(500L)
                val elapsedRatio = ((System.currentTimeMillis() - startMs) / 40_000f).coerceIn(0f, 1f)
                onProgress(0.30f + elapsedRatio * 0.56f)
            }
        }
        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HF SSE failed (HTTP ${resp.code})")
                val source = resp.body?.source() ?: error("Empty SSE stream")
                var currentEvent = ""
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    when {
                        line.startsWith("event:") -> currentEvent = line.removePrefix("event:").trim()
                        line.startsWith("data:") -> {
                            val data = line.removePrefix("data:").trim()
                            if (currentEvent == "error") {
                                error("HF ZeroGPU error: ${data.take(180)}")
                            }
                            if (currentEvent == "complete") {
                                val first = JSONArray(data).optJSONObject(0)
                                    ?: error("HF completion missing output")
                                val directUrl = first.optString("url")
                                if (directUrl.isNotBlank()) return@coroutineScope directUrl
                                val path = first.optString("path")
                                if (path.isNotBlank()) return@coroutineScope "$baseUrl/gradio_api/file=$path"
                                error("HF completion missing file URL")
                            }
                        }
                    }
                }
            }
            error("HF ZeroGPU stream ended without completion")
        } finally {
            ticker.cancel()
        }
    }

    private suspend fun downloadOutputFile(
        url: String,
        destFile: File,
        token: String,
        onProgress: (Float) -> Unit
    ) {
        currentCoroutineContext().ensureActive()
        if (destFile.exists()) destFile.delete()
        val req = Request.Builder().url(url).withAuth(token).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HF stem download failed (HTTP ${resp.code})")
            val body = resp.body ?: error("Empty stem body")
            val total = body.contentLength()
            var written = 0L
            val buf = ByteArray(32 * 1024)
            destFile.outputStream().use { out ->
                body.byteStream().use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        written += n
                        if (total > 0L) {
                            onProgress(0.88f + (written.toFloat() / total).coerceIn(0f, 1f) * 0.11f)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "RemoteMinusOne"
        const val DEFAULT_SPACE_URL = "https://melz97-worshiphim-minusone.hf.space"
        const val DEFAULT_DATASET_REPO = "Melz97/worshiphim-stems"
        private val SHARED_EXTENSIONS = listOf("flac", "mp3")
    }
}
