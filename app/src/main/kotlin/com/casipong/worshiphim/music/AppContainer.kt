package com.casipong.worshiphim.music

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import okio.Path.Companion.toOkioPath
import com.casipong.worshiphim.music.core.audio.NetworkQualityResolver
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.audio.WorshipEqualizerController
import com.casipong.worshiphim.music.core.data.LocalAudioScanner
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.data.WorshipMusicRepository
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.WorshipDatabase
import com.casipong.worshiphim.music.core.datastore.PlaybackSessionStore
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.network.AiMinusOneClient
import com.casipong.worshiphim.music.core.network.ExploreRemoteDataSource
import com.casipong.worshiphim.music.core.network.JamendoDataSource
import com.casipong.worshiphim.music.core.network.LrcLibDataSource
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.network.RadioBrowserDataSource
import com.casipong.worshiphim.music.core.network.WorshipHttpClient
import com.casipong.worshiphim.music.core.network.WorshipLyricsRepository
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val httpClient by lazy { WorshipHttpClient.instance }
    val database by lazy { WorshipDatabase.create(appContext) }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val playbackSessionStore by lazy { PlaybackSessionStore(appContext) }
    val networkQualityResolver by lazy { NetworkQualityResolver(appContext, settingsRepository) }

    val radioBrowserDataSource by lazy { RadioBrowserDataSource(httpClient) }
    val jamendoDataSource by lazy { JamendoDataSource(httpClient, networkQualityResolver) }
    val worshipStreamDataSource by lazy { WorshipStreamDataSource() }
    val aiMinusOneClient by lazy {
        AiMinusOneClient(appContext, settingsRepository, worshipStreamDataSource, database.savedTrackDao())
    }
    val exploreRemoteDataSource by lazy { ExploreRemoteDataSource() }
    val lrcLibDataSource by lazy { LrcLibDataSource(httpClient) }
    val lyricsRepository by lazy {
        WorshipLyricsRepository(lrcLibDataSource, worshipStreamDataSource, database.cachedLyricsDao(), httpClient)
    }
    val localAudioScanner by lazy { LocalAudioScanner(appContext) }
    val preferenceStore by lazy { WorshipPreferenceStore(appContext) }

    val catalogRepository by lazy {
        WorshipCatalogRepository(
            streamDataSource = worshipStreamDataSource,
            localScanner = localAudioScanner,
            preferenceStore = preferenceStore,
            savedTrackDao = database.savedTrackDao(),
            playbackHistoryDao = database.playbackHistoryDao(),
            homeFeedCacheDao = database.homeFeedCacheDao()
        )
    }

    val musicRepository by lazy {
        WorshipMusicRepository(
            context = appContext,
            database = database,
            radioBrowser = radioBrowserDataSource,
            jamendo = jamendoDataSource,
            localScanner = localAudioScanner
        )
    }

    val equalizerController by lazy { WorshipEqualizerController() }

    val downloadManager by lazy {
        WorshipDownloadManager(
            context = appContext,
            httpClient = httpClient,
            savedTrackDao = database.savedTrackDao(),
            settingsRepository = settingsRepository,
            qualityResolver = networkQualityResolver,
            lyricsDataSource = lrcLibDataSource,
            streamDataSource = worshipStreamDataSource
        )
    }

    val audioController by lazy {
        WorshipAudioController(
            context = appContext,
            settingsRepository = settingsRepository,
            qualityResolver = networkQualityResolver,
            savedTrackDao = database.savedTrackDao(),
            playbackHistoryDao = database.playbackHistoryDao(),
            downloadManager = downloadManager,
            streamDataSource = worshipStreamDataSource,
            preferenceStore = preferenceStore,
            sessionStore = playbackSessionStore
        )
    }
}

class WorshipHimApplication : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Warm up NewPipe, Room DB, and cached/online worship catalogs off the main thread.
        appScope.launch {
            runCatching { NewPipeDownloader.ensureInitialized() }
            runCatching { container.database.openHelper.writableDatabase }
            runCatching { container.playbackSessionStore.readSession() }
            runCatching { container.catalogRepository.loadCachedFeed(HomeGenre.FOR_YOU) }
            runCatching { container.catalogRepository.refreshCatalog() }
            runCatching { container.musicRepository.refreshOnlineCatalog() }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { container.httpClient }))
            }
            .crossfade(150)
            .build()
    }
}
