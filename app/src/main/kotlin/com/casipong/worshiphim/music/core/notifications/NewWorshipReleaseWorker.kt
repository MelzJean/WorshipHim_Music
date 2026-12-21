package com.casipong.worshiphim.music.core.notifications

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.network.GitHubUpdateChecker
import com.casipong.worshiphim.music.core.network.InAppUpdateDownloader
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Periodically checks YouTube for newly uploaded worship/praise songs and notifies the user. */
class NewWorshipReleaseWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        checkAppUpdate(prefs)
        val seenIds = prefs.getStringSet(KEY_SEEN_IDS, null).orEmpty()

        val tracks = runCatching {
            NewPipeDownloader.ensureInitialized()
            val dataSource = (applicationContext as? WorshipHimApplication)
                ?.container?.worshipStreamDataSource ?: WorshipStreamDataSource()
            RELEASE_QUERIES.flatMap { query ->
                dataSource.searchWorshipTracks(query = query, genre = HomeGenre.FOR_YOU, limit = 5)
            }.distinctBy { it.id }
        }.getOrNull() ?: return@withContext Result.retry()

        if (tracks.isEmpty()) return@withContext Result.success()

        val currentIds = tracks.map { it.id }.toSet()
        if (seenIds.isEmpty()) {
            // Seed baseline on first run so existing songs don't trigger spam notifications.
            prefs.edit().putStringSet(KEY_SEEN_IDS, currentIds.take(MAX_SEEN_IDS).toSet()).apply()
            return@withContext Result.success()
        }

        val newTracks = tracks.filter { it.id !in seenIds }
        val latestNew: WorshipTrack? = newTracks.firstOrNull()
        if (latestNew != null) {
            WorshipReleaseNotifier.notifyNewRelease(applicationContext, latestNew)
        }
        if (newTracks.isNotEmpty()) {
            (applicationContext as? WorshipHimApplication)
                ?.container
                ?.worshipUpdatesStore
                ?.recordDiscoveredReleases(newTracks.take(5))
        }

        val merged = (currentIds + seenIds).take(MAX_SEEN_IDS).toSet()
        prefs.edit().putStringSet(KEY_SEEN_IDS, merged).apply()
        Result.success()
    }

    private suspend fun checkAppUpdate(prefs: android.content.SharedPreferences) {
        val result = GitHubUpdateChecker.checkLatestRelease()
        val store = (applicationContext as? WorshipHimApplication)?.container?.worshipUpdatesStore
        if (result !is AppUpdateCheckResult.Error) {
            store?.setAppUpdateResult(result)
        }
        if (result !is AppUpdateCheckResult.UpdateAvailable) return

        val lastNotified = prefs.getString(KEY_NOTIFIED_APP_VERSION, "").orEmpty()
        val lastReady = prefs.getString(KEY_READY_APP_VERSION, "").orEmpty()
        if (result.latestVersion == lastReady) return
        val apkUrl = result.apkDownloadUrl

        val preDownloadedFile = if (apkUrl != null && isUnmeteredConnection(applicationContext)) {
            InAppUpdateDownloader.downloadApkForBackground(
                context = applicationContext,
                version = result.latestVersion,
                downloadUrl = apkUrl,
                expectedBytes = result.apkSizeBytes
            )
        } else {
            null
        }

        if (preDownloadedFile != null) {
            if (result.latestVersion != lastReady) {
                WorshipReleaseNotifier.notifyAppUpdateReady(
                    context = applicationContext,
                    latestVersion = result.latestVersion,
                    releaseTitle = result.releaseTitle,
                    apkFile = preDownloadedFile
                )
                prefs.edit()
                    .putString(KEY_READY_APP_VERSION, result.latestVersion)
                    .putString(KEY_NOTIFIED_APP_VERSION, result.latestVersion)
                    .apply()
            }
        } else if (result.latestVersion != lastNotified) {
            WorshipReleaseNotifier.notifyAppUpdate(
                context = applicationContext,
                latestVersion = result.latestVersion,
                releaseTitle = result.releaseTitle
            )
            prefs.edit().putString(KEY_NOTIFIED_APP_VERSION, result.latestVersion).apply()
        }
    }

    companion object {
        private const val WORK_NAME = "new_worship_releases"
        private const val PREFS_NAME = "worship_release_alerts"
        private const val KEY_SEEN_IDS = "seen_release_ids"
        private const val KEY_NOTIFIED_APP_VERSION = "notified_app_version"
        private const val KEY_READY_APP_VERSION = "ready_app_version"
        private const val MAX_SEEN_IDS = 120
        private const val CHECK_INTERVAL_MINUTES = 15L

        private val RELEASE_QUERIES = listOf(
            "Victory Worship new song",
            "Musikatha new worship",
            "Malayang Pilipino worship",
            "Elevation Worship new song",
            "Maverick City Music new song"
        )

        private fun isUnmeteredConnection(context: Context): Boolean = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }.getOrDefault(false)

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<NewWorshipReleaseWorker>(
                CHECK_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
