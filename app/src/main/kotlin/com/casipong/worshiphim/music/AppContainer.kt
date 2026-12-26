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
import com.casipong.worshiphim.music.core.audio.AudioPcmDecoder
import com.casipong.worshiphim.music.core.audio.AudioStemCache
import com.casipong.worshiphim.music.core.audio.MinusOneCatalogRepository
import com.casipong.worshiphim.music.core.audio.MinusOneDspAudioProcessor
import com.casipong.worshiphim.music.core.audio.MinusOneModelManager
import com.casipong.worshiphim.music.core.audio.MinusOneProcessor
import com.casipong.worshiphim.music.core.audio.NetworkQualityResolver
import com.casipong.worshiphim.music.core.audio.OnnxVocalSeparator
import com.casipong.worshiphim.music.core.audio.WorshipAudioController
import com.casipong.worshiphim.music.core.audio.WorshipEqualizerController
import com.casipong.worshiphim.music.core.network.RemoteMinusOneClient
import com.casipong.worshiphim.music.core.data.LocalAudioScanner
import com.casipong.worshiphim.music.core.data.WorshipCatalogRepository
import com.casipong.worshiphim.music.core.data.WorshipMusicRepository
import com.casipong.worshiphim.music.core.data.WorshipPreferenceStore
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackDeviceBackup
import com.casipong.worshiphim.music.core.data.local.LikedSongsDeviceBackup
import com.casipong.worshiphim.music.core.data.local.PlaylistsDeviceBackup
import com.casipong.worshiphim.music.core.data.local.RecentlyPlayedDeviceBackup
import com.casipong.worshiphim.music.core.data.local.WorshipRecapDeviceBackup
import com.casipong.worshiphim.music.core.data.local.WorshipDatabase
import com.casipong.worshiphim.music.core.datastore.PlaybackSessionStore
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.network.ExploreRemoteDataSource
import com.casipong.worshiphim.music.core.network.ImagePrefetcher
import com.casipong.worshiphim.music.core.network.JamendoDataSource
import com.casipong.worshiphim.music.core.network.LrcLibDataSource
import com.casipong.worshiphim.music.core.network.NewPipeDownloader
import com.casipong.worshiphim.music.core.network.RadioBrowserDataSource
import com.casipong.worshiphim.music.core.network.WorshipHttpClient
import com.casipong.worshiphim.music.core.network.WorshipLyricsRepository
import com.casipong.worshiphim.music.core.network.WorshipStreamDataSource
import com.casipong.worshiphim.music.core.notifications.NewWorshipReleaseWorker
import com.casipong.worshiphim.music.core.notifications.WorshipUpdatesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val httpClient by lazy { WorshipHttpClient.instance }
    val database by lazy { WorshipDatabase.create(appContext) }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val playbackSessionStore by lazy { PlaybackSessionStore(appContext) }
    val networkQualityResolver by lazy { NetworkQualityResolver(appContext, settingsRepository) }

    val radioBrowserDataSource by lazy { RadioBrowserDataSource(httpClient) }
    val jamendoDataSource by lazy { JamendoDataSource(httpClient, networkQualityResolver) }
    val worshipStreamDataSource by lazy { WorshipStreamDataSource() }
    val exploreRemoteDataSource by lazy { ExploreRemoteDataSource() }
    val lrcLibDataSource by lazy { LrcLibDataSource(httpClient) }
    val lyricsRepository by lazy {
        WorshipLyricsRepository(
            lrcLibDataSource,
            worshipStreamDataSource,
            database.cachedLyricsDao(),
            httpClient,
            database.savedTrackDao()
        )
    }
    val localAudioScanner by lazy { LocalAudioScanner(appContext) }
    val preferenceStore by lazy { WorshipPreferenceStore(appContext) }
    val worshipUpdatesStore by lazy { WorshipUpdatesStore(appContext) }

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
    val minusOneDspProcessor by lazy { MinusOneDspAudioProcessor() }
    val minusOneModelManager by lazy { MinusOneModelManager(appContext) }
    val audioStemCache by lazy { AudioStemCache(appContext) }
    val onnxVocalSeparator by lazy { OnnxVocalSeparator(minusOneModelManager) }
    val audioPcmDecoder by lazy { AudioPcmDecoder(appContext) }
    val remoteMinusOneClient by lazy { RemoteMinusOneClient(hfToken = BuildConfig.HF_TOKEN) }
    val minusOneCatalogRepository by lazy {
        MinusOneCatalogRepository(
            context = appContext,
            stemCache = audioStemCache,
            savedTrackDao = database.savedTrackDao()
        )
    }
    val minusOneProcessor by lazy {
        MinusOneProcessor(
            context = appContext,
            stemCache = audioStemCache,
            savedTrackDao = database.savedTrackDao(),
            streamDataSource = worshipStreamDataSource,
            remoteClient = remoteMinusOneClient,
            catalogRepository = minusOneCatalogRepository
        )
    }

    val downloadManager by lazy {
        WorshipDownloadManager(
            context = appContext,
            httpClient = httpClient,
            savedTrackDao = database.savedTrackDao(),
            settingsRepository = settingsRepository,
            qualityResolver = networkQualityResolver,
            lyricsRepository = lyricsRepository,
            streamDataSource = worshipStreamDataSource
        )
    }

    val soakingTimerController by lazy { com.casipong.worshiphim.music.core.audio.SoakingTimerController() }

    val audioController by lazy {
        WorshipAudioController(
            context = appContext,
            settingsRepository = settingsRepository,
            qualityResolver = networkQualityResolver,
            savedTrackDao = database.savedTrackDao(),
            playbackHistoryDao = database.playbackHistoryDao(),
            dailyPlaybackDao = database.dailyPlaybackDao(),
            downloadManager = downloadManager,
            streamDataSource = worshipStreamDataSource,
            preferenceStore = preferenceStore,
            sessionStore = playbackSessionStore
        ).also { controller ->
            soakingTimerController.setOnComplete {
                controller.pauseForSleep(fadeOut = soakingTimerController.state.value.fadeOutEnabled)
            }
        }
    }
}

class WorshipHimApplication : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Warm up cached Home feed + thumbnails immediately in parallel with NewPipe & session init.
        appScope.launch {
            val cachedJob = async {
                val safUri = runCatching { container.settingsRepository.settingsFlow.first().downloadDirectoryUri }.getOrDefault("")
                runCatching { LikedSongsDeviceBackup.restoreIfEmpty(this@WorshipHimApplication, container.database.savedTrackDao(), safUri) }
                runCatching { PlaylistsDeviceBackup.restoreIfEmpty(this@WorshipHimApplication, container.database.playlistDao(), container.database.savedTrackDao(), safUri) }
                runCatching { RecentlyPlayedDeviceBackup.restoreIfEmpty(this@WorshipHimApplication, container.database.savedTrackDao(), safUri) }
                runCatching { WorshipRecapDeviceBackup.restoreIfEmpty(this@WorshipHimApplication, container.database.playbackHistoryDao(), safUri) }
                runCatching { DailyPlaybackDeviceBackup.restoreIfEmpty(this@WorshipHimApplication, container.database.dailyPlaybackDao(), safUri) }
                runCatching { container.catalogRepository.loadCachedFeed(HomeGenre.FOR_YOU) }.getOrNull()
            }
            val newPipeJob = async { runCatching { NewPipeDownloader.ensureInitialized() } }
            launch { runCatching { NewWorshipReleaseWorker.schedule(this@WorshipHimApplication) } }
            launch { runCatching { container.playbackSessionStore.readSession() } }
            launch { runCatching { container.musicRepository.refreshOnlineCatalog() } }

            val cached = cachedJob.await()
            if (cached != null) {
                val urls = (listOfNotNull(cached.spotlight) + cached.quickPicks + cached.trending)
                    .map { it.artworkUrl }
                runCatching { ImagePrefetcher.prefetchThumbnails(this@WorshipHimApplication, urls, maxCount = 14) }
            }
            newPipeJob.await()
            if (cached == null) {
                runCatching { container.catalogRepository.refreshCatalog(HomeGenre.FOR_YOU) }
            } else if (!container.catalogRepository.hasFreshCache(HomeGenre.FOR_YOU)) {
                runCatching { container.catalogRepository.refreshCacheSilently(HomeGenre.FOR_YOU) }
            }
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
