package com.casipong.worshiphim.music.core.network

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit

class NewPipeDownloader(
    private val client: OkHttpClient = defaultClient()
) : Downloader() {

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url().trim()
        if (url.startsWith("file://", ignoreCase = true) ||
            url.startsWith("content://", ignoreCase = true) ||
            url.startsWith("/")
        ) {
            throw IllegalArgumentException("Refusing to execute HTTP request for local URI: $url")
        }
        val dataToSend = request.dataToSend()
        val body = when {
            dataToSend != null -> dataToSend.toRequestBody(null)
            httpMethod.equals("POST", ignoreCase = true) -> ByteArray(0).toRequestBody(null)
            else -> null
        }

        val okRequest = okhttp3.Request.Builder()
            .url(url)
            .method(httpMethod, body)
            .apply {
                var hasUserAgent = false
                for ((headerName, headerValues) in request.headers()) {
                    if (headerName.equals("User-Agent", ignoreCase = true)) {
                        hasUserAgent = true
                    }
                    headerValues.forEach { value ->
                        addHeader(headerName, value)
                    }
                }
                if (!hasUserAgent) {
                    header("User-Agent", BROWSER_USER_AGENT)
                }
            }
            .build()

        client.newCall(okRequest).execute().use { okResponse ->
            if (okResponse.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", url)
            }
            val responseBody = okResponse.body?.string().orEmpty()
            val latestUrl = okResponse.request.url.toString()
            return Response(
                okResponse.code,
                okResponse.message,
                okResponse.headers.toMultimap(),
                responseBody,
                latestUrl
            )
        }
    }

    companion object {
        const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        @Volatile
        private var initialized = false

        private val instance: NewPipeDownloader by lazy { NewPipeDownloader() }

        fun ensureInitialized() {
            if (initialized) return
            synchronized(this) {
                if (!initialized) {
                    NewPipe.init(instance)
                    initialized = true
                }
            }
        }

        fun playbackOkHttpClient(): OkHttpClient = instance.client

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
