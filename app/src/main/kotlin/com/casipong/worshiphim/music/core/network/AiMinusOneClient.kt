package com.casipong.worshiphim.music.core.network

import android.content.Context
import android.net.Uri
import android.util.Log
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

@Serializable
private data class KaraokeHealthResponse(val status: String = "", val service: String = "")

data class KaraokeStemFiles(val instrumentalFile: File, val vocalFile: File?)

sealed interface KaraokeSeparationState {
    data object Idle : KaraokeSeparationState
    data class Loading(val stage: String, val progress: Float? = null) : KaraokeSeparationState
    data class Success(val stems: KaraokeStemFiles, val label: String) : KaraokeSeparationState
    data class Error(val message: String) : KaraokeSeparationState
}

class AiMinusOneClient(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val streamDataSource: WorshipStreamDataSource,
    private val savedTrackDao: SavedTrackDao
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val _state = MutableStateFlow<KaraokeSeparationState>(KaraokeSeparationState.Idle)
    val state: StateFlow<KaraokeSeparationState> = _state.asStateFlow()

    @Volatile private var activeCall: okhttp3.Call? = null

    private val separationOkHttp = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.MINUTES)
        .writeTimeout(5, TimeUnit.MINUTES)
        .callTimeout(10, TimeUnit.MINUTES)
        .build()

    private val downloadOkHttp = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(4, TimeUnit.MINUTES)
        .build()

    suspend fun checkHealth(serverUrl: String = ""): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = resolveBaseUrl(serverUrl)
            val request = Request.Builder().url("$baseUrl/").get().build()
            downloadOkHttp.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val parsed = json.decodeFromString<KaraokeHealthResponse>(body)
                if (parsed.status.lowercase() != "ok") error("Unexpected status: ${parsed.status}")
                "Connected • ${parsed.service.ifBlank { "worshiphim-karaoke" }}"
            }
        }
    }

    suspend fun separateLocalFile(uri: Uri): Result<KaraokeStemFiles> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = KaraokeStemStorage.resolveDisplayName(context, uri)
            val key = KaraokeStemStorage.sanitizeId("local_${displayName}_${uri.toString().hashCode()}")
            val stemDir = KaraokeStemStorage.stemDirFor(context, key)
            KaraokeStemStorage.findCachedStems(stemDir)?.let { cached ->
                _state.value = KaraokeSeparationState.Success(cached, displayName)
                return@runCatching cached
            }
            _state.value = KaraokeSeparationState.Loading("Reading local audio...", 0.15f)
            val tempInput = KaraokeStemStorage.copyUriToTempFile(context, uri, displayName)
            try {
                uploadAndUnzip(tempInput, stemDir, displayName)
            } finally {
                tempInput.delete()
            }
        }.onFailure { err ->
            Log.e(TAG, "separateLocalFile failed", err)
            _state.value = KaraokeSeparationState.Error(err.message ?: "Separation failed")
        }
    }

    suspend fun getOrSeparateInstrumental(track: WorshipTrack): Result<WorshipTrack> = withContext(Dispatchers.IO) {
        runCatching {
            val key = KaraokeStemStorage.sanitizeId(track.id)
            val stemDir = KaraokeStemStorage.stemDirFor(context, key)
            KaraokeStemStorage.findCachedStems(stemDir)?.let { cached ->
                _state.value = KaraokeSeparationState.Success(cached, track.title)
                return@runCatching buildInstrumentalTrack(track, key, cached.instrumentalFile)
            }
            _state.value = KaraokeSeparationState.Loading("Preparing audio...", 0.1f)
            Log.d(TAG, "Preparing audio for trackId=${track.id}, url=${track.streamUrl}")
            val sourceFile = materializeTrackToSourceFile(track, key)
            val stems = uploadAndUnzip(sourceFile, stemDir, track.title)
            buildInstrumentalTrack(track, key, stems.instrumentalFile)
        }.onFailure { err ->
            Log.e(TAG, "getOrSeparateInstrumental failed for ${track.id}", err)
            _state.value = KaraokeSeparationState.Error(err.message ?: "AI Minus-One failed")
        }
    }

    fun cancel() { activeCall?.cancel(); activeCall = null; _state.value = KaraokeSeparationState.Idle }

    fun resetState() { _state.value = KaraokeSeparationState.Idle }

    private suspend fun uploadAndUnzip(inputFile: File, stemDir: File, label: String): KaraokeStemFiles {
        if (!inputFile.exists() || inputFile.length() == 0L) error("Source audio file is empty")
        val settings = settingsRepository.settingsFlow.first()
        val baseUrl = resolveBaseUrl(settings.minusOneServerUrl)
        val apiKey = settings.minusOneApiKey.trim()
        _state.value = KaraokeSeparationState.Loading("Uploading & separating vocals (1-2 min)...", 0.45f)

        val mediaType = when (inputFile.extension.lowercase()) {
            "wav" -> "audio/wav"
            "m4a", "mp4" -> "audio/mp4"
            else -> "audio/mpeg"
        }.toMediaType()
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", inputFile.name, inputFile.asRequestBody(mediaType))
            .build()

        val sepUrl = "$baseUrl/separate"
        Log.d(TAG, "POST $sepUrl file=${inputFile.name} bytes=${inputFile.length()}")
        val requestBuilder = Request.Builder().url(sepUrl).post(body)
        if (apiKey.isNotEmpty()) requestBuilder.header("X-API-Key", apiKey)

        val zipFile = File(context.cacheDir, "stems_${System.currentTimeMillis()}.zip")
        try {
            val call = separationOkHttp.newCall(requestBuilder.build())
            activeCall = call
            call.execute().use { response ->
                Log.d(TAG, "POST $sepUrl -> HTTP ${response.code}")
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty().take(160)
                    error("Server error HTTP ${response.code}${if (errBody.isNotBlank()) ": $errBody" else ""}")
                }
                _state.value = KaraokeSeparationState.Loading("Downloading stems...", 0.8f)
                val stream = response.body?.byteStream() ?: error("Empty response from server")
                zipFile.outputStream().use { out -> stream.copyTo(out) }
            }
            _state.value = KaraokeSeparationState.Loading("Unzipping stems...", 0.92f)
            val stems = KaraokeStemStorage.unzipStems(zipFile, stemDir)
            _state.value = KaraokeSeparationState.Success(stems, label)
            return stems
        } finally {
            activeCall = null
            zipFile.delete()
        }
    }

    private suspend fun materializeTrackToSourceFile(track: WorshipTrack, key: String): File {
        val cachedSource = File(context.cacheDir, "source_${key}.m4a")
        if (cachedSource.exists() && cachedSource.length() > 1024L) {
            Log.d(TAG, "Reusing cached source audio: ${cachedSource.name} (${cachedSource.length()} B)")
            return cachedSource
        }
        val downloadedUri = runCatching { savedTrackDao.getById(track.id)?.localUri }.getOrNull().orEmpty()
        if (downloadedUri.isNotBlank()) {
            Log.d(TAG, "Using downloaded local track for ${track.id}: $downloadedUri")
            return KaraokeStemStorage.copyUriToTempFile(context, Uri.parse(downloadedUri), "$key.mp3")
        }
        val rawUrl = track.streamUrl.trim()
        if (rawUrl.isBlank()) error("Track has no audio URL")
        if (track.isLocal || WorshipStreamDataSource.isLocalUri(rawUrl)) {
            return KaraokeStemStorage.copyUriToTempFile(context, Uri.parse(rawUrl), "$key.mp3")
        }

        var lastError: Throwable? = null
        for (forceRefresh in listOf(false, true)) {
            val candidates = if (WorshipStreamDataSource.isStreamPageUrl(rawUrl)) {
                withTimeout(25_000L) { streamDataSource.resolvePlayableAudioUrls(rawUrl, forceRefresh) }
            } else listOf(rawUrl)
            if (candidates.isEmpty()) continue
            _state.value = KaraokeSeparationState.Loading(
                if (forceRefresh) "Retrying audio download..." else "Downloading audio for AI...",
                0.25f
            )
            for (url in candidates) {
                val host = runCatching { Uri.parse(url).host }.getOrNull().orEmpty()
                runCatching {
                    Log.d(TAG, "Downloading source audio host=$host refresh=$forceRefresh")
                    val req = Request.Builder().url(url).header("User-Agent", STREAM_USER_AGENT)
                        .header("Origin", "https://www.youtube.com").header("Referer", "https://www.youtube.com/").get().build()
                    val call = downloadOkHttp.newCall(req)
                    activeCall = call
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        val stream = resp.body?.byteStream() ?: error("Empty audio stream")
                        cachedSource.outputStream().use { out -> stream.copyTo(out) }
                    }
                    if (cachedSource.length() < 1024L) error("Downloaded audio too small (${cachedSource.length()} B)")
                    Log.d(TAG, "Source download succeeded host=$host bytes=${cachedSource.length()}")
                    return cachedSource
                }.onFailure { err ->
                    Log.e(TAG, "Source download failed host=$host refresh=$forceRefresh bytes=${cachedSource.length()}", err)
                    cachedSource.delete()
                    lastError = err
                }
            }
            if (!WorshipStreamDataSource.isStreamPageUrl(rawUrl)) break
        }
        error("Source audio download failed: ${lastError?.message ?: "unknown error"}")
    }

    private suspend fun resolveBaseUrl(overrideUrl: String): String {
        val raw = overrideUrl.ifBlank { settingsRepository.settingsFlow.first().minusOneServerUrl }
            .ifBlank { UserSettings.DEFAULT_MINUS_ONE_SERVER_URL }.trim().trimEnd('/')
        require(raw.startsWith("http://") || raw.startsWith("https://")) { "Server URL must start with http:// or https://" }
        return raw
    }

    private fun buildInstrumentalTrack(source: WorshipTrack, safeId: String, file: File): WorshipTrack =
        source.copy(
            id = "ai-minus-one-$safeId",
            title = if (source.title.contains("Minus-One", ignoreCase = true)) source.title else "${source.title} (AI Minus-One)",
            subtitle = "${source.artist} • AI Minus-One",
            streamUrl = Uri.fromFile(file).toString(),
            lowBitrateUrl = Uri.fromFile(file).toString(),
            isLocal = true,
            isLiveRadio = false,
            sourceBadge = "AI Minus-One"
        )

    private companion object {
        const val TAG = "AiMinusOneClient"
        const val STREAM_USER_AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
