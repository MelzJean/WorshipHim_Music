package com.casipong.worshiphim.music.feature.settings

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casipong.worshiphim.music.WorshipHimApplication
import com.casipong.worshiphim.music.core.data.LocalAudioScanner
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.WhatsNewDestination
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    onOpenLocalAudio: () -> Unit,
    onOpenTeamLineUp: () -> Unit = {},
    onOpenRecap: () -> Unit = {},
    onDismiss: () -> Unit,
    backHandlerEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as WorshipHimApplication).container
    }
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            settingsRepository = appContainer.settingsRepository,
            musicRepository = appContainer.musicRepository,
            downloadManager = appContainer.downloadManager
        )
    )
    val settingsRepo = settingsViewModel.settingsRepository
    val musicRepo = settingsViewModel.musicRepository
    val storageState by settingsViewModel.storageState.collectAsState()
    val settings = storageState.settings
    val scope = rememberCoroutineScope()

    var updateState by remember { mutableStateOf(SettingsUpdateUiState()) }
    var updateDialogResult by remember { mutableStateOf<AppUpdateCheckResult?>(null) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var coffeeSupported by rememberSaveable { mutableStateOf(false) }
    var isEqOpen by rememberSaveable { mutableStateOf(false) }
    var isWhatsNewOpen by rememberSaveable { mutableStateOf(false) }
    var isCoffeeOpen by rememberSaveable { mutableStateOf(false) }
    var isAboutOpen by rememberSaveable { mutableStateOf(false) }
    var activeDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var exportConfirmed by remember { mutableStateOf(false) }
    var importConfirmed by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            val label = LocalAudioScanner.resolveTreeDisplayPath(uri)
            settingsViewModel.setDownloadDirectory(uri.toString(), label)
            scope.launch { settingsRepo.setActiveLocalFolder(label, uri.toString()) }
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.refreshStorageMetrics()
        performGitHubUpdateCheck(false, { updateState = it }, { updateDialogResult = it })
    }
    LaunchedEffect(exportConfirmed) { if (exportConfirmed) { delay(1_800L); exportConfirmed = false } }
    LaunchedEffect(importConfirmed) { if (importConfirmed) { delay(1_800L); importConfirmed = false } }

    BackHandler(enabled = backHandlerEnabled && !isEqOpen && !isWhatsNewOpen && !isCoffeeOpen, onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (settings.ambientGlowEnabled) 1f else 0.15f)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                onBackClick = onDismiss,
                onOpenEqClick = { isEqOpen = true }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item(key = "sec-appearance") {
                    AppearanceSettingsSection(
                        themeMode = settings.themeMode,
                        refraction = settings.refractionIntensity,
                        ambientGlowEnabled = settings.ambientGlowEnabled,
                        palette = settings.accentPalette,
                        onThemeModeChange = {
                            onThemeModeChange(it)
                            scope.launch { settingsRepo.setThemeMode(it) }
                        },
                        onRefractionChange = { scope.launch { settingsRepo.setRefractionIntensity(it) } },
                        onAmbientGlowChange = { scope.launch { settingsRepo.setAmbientGlowEnabled(it) } },
                        onPaletteChange = { scope.launch { settingsRepo.setAccentPalette(it) } }
                    )
                }

                item(key = "sec-streaming") {
                    StreamingQualitySection(
                        wifiIndex = settings.wifiQualityIndex,
                        cellIndex = settings.mobileQualityIndex,
                        autoAdjustSignal = settings.autoAdjustWeakSignal,
                        onWifiSelect = { scope.launch { settingsRepo.setWifiQualityIndex(it) } },
                        onCellSelect = { scope.launch { settingsRepo.setMobileQualityIndex(it) } },
                        onAutoAdjustChange = { scope.launch { settingsRepo.setAutoAdjustWeakSignal(it) } }
                    )
                }

                item(key = "sec-downloads") {
                    DownloadsStorageSection(
                        dlQualityIndex = settings.downloadQualityIndex,
                        downloadDirLabel = settings.downloadDirectoryLabel,
                        cacheBytes = storageState.cacheBytes,
                        downloadedBytes = storageState.downloadedBytes,
                        wifiOnlyDl = settings.downloadWifiOnly,
                        autoDlLiked = settings.autoDownloadLiked,
                        autoDlLyrics = settings.autoDownloadLyrics,
                        hideShortAudioUnder60s = settings.hideShortAudioUnder60s,
                        onDlQualitySelect = { scope.launch { settingsRepo.setDownloadQualityIndex(it) } },
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onClearCache = { settingsViewModel.clearCache() },
                        onRemoveAllDownloads = { settingsViewModel.removeAllDownloads() },
                        onWifiOnlyChange = { scope.launch { settingsRepo.setDownloadWifiOnly(it) } },
                        onAutoDlLikedChange = { scope.launch { settingsRepo.setAutoDownloadLiked(it) } },
                        onAutoDlLyricsChange = { scope.launch { settingsRepo.setAutoDownloadLyrics(it) } },
                        onHideShortAudioChange = { scope.launch { settingsRepo.setHideShortAudioUnder60s(it) } }
                    )
                }

                item(key = "sec-playback") {
                    PlaybackDspSection(
                        crossfadeSeconds = settings.crossfadeSeconds,
                        gaplessEnabled = settings.gaplessEnabled,
                        loudnessNorm = settings.loudnessNormalization,
                        usbDacBitPerfect = settings.bitPerfectUsbDac,
                        keepScreenOnLyrics = settings.keepScreenOnLyrics,
                        dynamicLockscreenWallpaper = settings.dynamicLockscreenWallpaper,
                        sleepTimerIndex = settings.sleepTimerIndex,
                        equalizerPresetLabel = settings.equalizerPreset,
                        onCrossfadeChange = { scope.launch { settingsRepo.setCrossfadeSeconds(it) } },
                        onGaplessChange = { scope.launch { settingsRepo.setGaplessEnabled(it) } },
                        onLoudnessChange = { scope.launch { settingsRepo.setLoudnessNormalization(it) } },
                        onUsbDacChange = { scope.launch { settingsRepo.setBitPerfectUsbDac(it) } },
                        onKeepScreenChange = { scope.launch { settingsRepo.setKeepScreenOnLyrics(it) } },
                        onDynamicLockscreenWallpaperChange = {
                            scope.launch { settingsRepo.setDynamicLockscreenWallpaper(it) }
                        },
                        onSleepTimerSelect = { scope.launch { settingsRepo.setSleepTimerIndex(it) } },
                        onOpenEqualizer = { isEqOpen = true }
                    )
                }

                item(key = "sec-minus-one") {
                    SettingsMinusOneSection(
                        savedServerUrl = settings.minusOneServerUrl,
                        savedApiKey = settings.minusOneApiKey,
                        onSaveConfig = { url, key -> settingsRepo.setMinusOneServerConfig(url, key) },
                        onTestConnection = { url -> appContainer.aiMinusOneClient.checkHealth(url) }
                    )
                }

                item(key = "sec-ecosystem-about") {
                    EcosystemAndAboutSections(
                        syncChordsEnabled = settings.syncChordsWithWorshipHim,
                        exportConfirmed = exportConfirmed,
                        importConfirmed = importConfirmed,
                        updateState = updateState,
                        historyExpanded = historyExpanded,
                        coffeeSupported = coffeeSupported,
                        onSyncChordsChange = { scope.launch { settingsRepo.setSyncChordsWithWorshipHim(it) } },
                        onOpenLocalAudio = {
                            scope.launch { musicRepo.refreshOnlineCatalog(); musicRepo.scanLocalAudio() }
                            onOpenLocalAudio()
                        },
                        onExportBackup = { exportConfirmed = true },
                        onImportBackup = { importConfirmed = true },
                        onCheckUpdate = { scope.launch { performGitHubUpdateCheck(true, { updateState = it }, { updateDialogResult = it }) } },
                        onToggleHistory = { historyExpanded = !historyExpanded },
                        onSupportCoffee = { coffeeSupported = true; isCoffeeOpen = true },
                        onOpenWhatsNew = { isWhatsNewOpen = true },
                        onOpenAbout = { isAboutOpen = true }
                    )
                }
            }
        }

        SettingsOverlays(
            isEqOpen = isEqOpen,
            isWhatsNewOpen = isWhatsNewOpen,
            isCoffeeOpen = isCoffeeOpen,
            isAboutOpen = isAboutOpen,
            onDismissEq = { isEqOpen = false },
            onDismissWhatsNew = { isWhatsNewOpen = false },
            onDismissCoffee = { isCoffeeOpen = false },
            onDismissAbout = { isAboutOpen = false },
            onOpenWhatsNewFromAbout = { isAboutOpen = false; isWhatsNewOpen = true },
            onOpenCoffeeFromAbout = { isAboutOpen = false; isCoffeeOpen = true },
            onNavigateFromWhatsNew = { destination ->
                isWhatsNewOpen = false
                when (destination) {
                    WhatsNewDestination.EQUALIZER -> isEqOpen = true
                    WhatsNewDestination.TEAM_LINEUP -> { onDismiss(); onOpenTeamLineUp() }
                    WhatsNewDestination.WORSHIP_RECAP -> { onDismiss(); onOpenRecap() }
                }
            }
        )

        SettingsDialogs(activeDialog = activeDialog, onDismiss = { activeDialog = null })
        SettingsUpdateDialog(result = updateDialogResult, onDismiss = { updateDialogResult = null })
    }
}
