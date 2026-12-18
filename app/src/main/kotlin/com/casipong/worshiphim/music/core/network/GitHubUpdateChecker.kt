package com.casipong.worshiphim.music.core.network

import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.DynamicReleaseNotes
import com.casipong.worshiphim.music.core.domain.model.ReleaseNotesParser
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

sealed interface AppUpdateCheckResult {
    data class UpToDate(val currentVersion: String) : AppUpdateCheckResult

    data class UpdateAvailable(
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val releaseUrl: String,
        val apkDownloadUrl: String?,
        val apkSizeBytes: Long?
    ) : AppUpdateCheckResult

    data class Error(val message: String) : AppUpdateCheckResult
}

object GitHubUpdateChecker {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/MelzJean/WorshipHim_Music/releases/latest"
    private const val ALL_RELEASES_URL =
        "https://api.github.com/repos/MelzJean/WorshipHim_Music/releases?per_page=10"
    const val RELEASES_PAGE_URL =
        "https://github.com/MelzJean/WorshipHim_Music/releases"
    const val LATEST_RELEASE_PAGE_URL =
        "https://github.com/MelzJean/WorshipHim_Music/releases/latest"
    const val LATEST_APK_DOWNLOAD_URL =
        "https://github.com/MelzJean/WorshipHim_Music/releases/latest/download/app-release.apk"

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val localClean = normalizeVersion(currentVersion)
        runCatching {
            val response = WorshipHttpClient.instance.get(LATEST_RELEASE_URL) {
                header("Accept", "application/vnd.github+json")
            }
            if (response.status == HttpStatusCode.NotFound) {
                return@runCatching AppUpdateCheckResult.UpToDate(localClean)
            }
            if (!response.status.isSuccess()) {
                return@runCatching AppUpdateCheckResult.Error(
                    "GitHub update check returned HTTP ${response.status.value}."
                )
            }
            val release: GitHubReleaseDto = response.body()

            if (release.tagName.isBlank() || release.draft) {
                return@runCatching AppUpdateCheckResult.UpToDate(localClean)
            }

            val remoteClean = normalizeVersion(release.tagName)
            if (isNewerVersion(remoteClean, localClean)) {
                val apkAsset = pickBestApkAsset(release.assets)
                AppUpdateCheckResult.UpdateAvailable(
                    latestVersion = remoteClean,
                    releaseTitle = release.name.ifBlank { "WorshipHim Music v$remoteClean" },
                    releaseNotes = release.body.trim().ifBlank { "New update available on GitHub." },
                    releaseUrl = release.htmlUrl.ifBlank { RELEASES_PAGE_URL },
                    apkDownloadUrl = apkAsset?.browserDownloadUrl?.takeIf { it.isNotBlank() },
                    apkSizeBytes = apkAsset?.size?.takeIf { it > 0L }
                )
            } else {
                AppUpdateCheckResult.UpToDate(localClean)
            }
        }.getOrElse { error ->
            AppUpdateCheckResult.Error(
                error.message?.takeIf { it.isNotBlank() }
                    ?: "Could not reach GitHub Releases. Check your internet connection."
            )
        }
    }

    suspend fun fetchReleaseNotesForCurrentVersion(
        currentVersion: String = BuildConfig.VERSION_NAME,
        maxHighlights: Int = 5
    ): DynamicReleaseNotes = withContext(Dispatchers.IO) {
        val clean = normalizeVersion(currentVersion)
        val tagUrl = "https://api.github.com/repos/MelzJean/WorshipHim_Music/releases/tags/v$clean"
        val fallback = ReleaseNotesParser.fromCatalogFallback("v$clean")
        runCatching {
            val tagResp = WorshipHttpClient.instance.get(tagUrl) {
                header("Accept", "application/vnd.github+json")
            }
            val release = when {
                tagResp.status.isSuccess() -> tagResp.body<GitHubReleaseDto>()
                else -> {
                    val latestResp = WorshipHttpClient.instance.get(LATEST_RELEASE_URL) {
                        header("Accept", "application/vnd.github+json")
                    }
                    if (latestResp.status.isSuccess()) latestResp.body<GitHubReleaseDto>() else null
                }
            }
            val body = release?.body?.trim().orEmpty()
            if (body.isNotBlank()) ReleaseNotesParser.parseMarkdown(body, "v$clean", maxHighlights = maxHighlights) else fallback
        }.getOrDefault(fallback)
    }

    suspend fun fetchAllReleases(): List<GitHubReleaseDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = WorshipHttpClient.instance.get(ALL_RELEASES_URL) {
                header("Accept", "application/vnd.github+json")
            }
            if (!resp.status.isSuccess()) emptyList()
            else resp.body<List<GitHubReleaseDto>>().filter { !it.draft && it.tagName.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchLatestApkDownloadUrl(): String = withContext(Dispatchers.IO) {
        runCatching {
            val resp = WorshipHttpClient.instance.get(LATEST_RELEASE_URL) {
                header("Accept", "application/vnd.github+json")
            }
            if (!resp.status.isSuccess()) return@runCatching LATEST_APK_DOWNLOAD_URL
            val release: GitHubReleaseDto = resp.body()
            val apkAsset = pickBestApkAsset(release.assets)
            when {
                apkAsset == null -> LATEST_APK_DOWNLOAD_URL
                apkAsset.name.equals("app-release.apk", ignoreCase = true) -> LATEST_APK_DOWNLOAD_URL
                apkAsset.browserDownloadUrl.isNotBlank() -> apkAsset.browserDownloadUrl
                else -> LATEST_APK_DOWNLOAD_URL
            }
        }.getOrDefault(LATEST_APK_DOWNLOAD_URL)
    }

    internal fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

    internal fun isNewerVersion(remote: String, local: String): Boolean {
        val remoteParts = normalizeVersion(remote).split(".").map { it.toIntOrNull() ?: 0 }
        val localParts = normalizeVersion(local).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun pickBestApkAsset(assets: List<GitHubAssetDto>): GitHubAssetDto? {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        return apks.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
            ?: apks.firstOrNull()
    }
}
