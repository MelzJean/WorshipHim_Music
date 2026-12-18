package com.casipong.worshiphim.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.casipong.worshiphim.music.BuildConfig
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.network.AppUpdateCheckResult
import com.casipong.worshiphim.music.core.ui.theme.WorshipHimTheme
import com.casipong.worshiphim.music.feature.home.HomeScreen
import com.casipong.worshiphim.music.feature.onboarding.AudioSetupScreen
import com.casipong.worshiphim.music.feature.onboarding.WelcomeScreen
import com.casipong.worshiphim.music.feature.settings.SettingsUpdateDialog
import com.casipong.worshiphim.music.feature.splash.SplashOverlay
import com.casipong.worshiphim.music.feature.updates.PostUpdateWhatsNewScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        var firstFrameRendered = false
        splashScreen.setKeepOnScreenCondition { !firstFrameRendered }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val appContainer = (application as WorshipHimApplication).container

        setContent {
            SideEffect { firstFrameRendered = true }
            var showSplashOverlay by rememberSaveable { mutableStateOf(true) }
            var hasCompletedWelcomeStep by rememberSaveable { mutableStateOf(false) }
            var badgeBounds by remember { mutableStateOf<Pair<Offset, Float>?>(null) }
            var dismissedLaunchUpdate by rememberSaveable { mutableStateOf(false) }

            val appUpdateResult by appContainer.worshipUpdatesStore.appUpdateResult.collectAsState()
            LaunchedEffect(Unit) { appContainer.worshipUpdatesStore.refreshAppUpdate() }

            val settingsState by appContainer.settingsRepository.settingsFlow.collectAsState(initial = null)
            val settings = settingsState ?: UserSettings()
            val scope = rememberCoroutineScope()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (settings.themeMode) {
                ThemeModeOption.DARK_OBSIDIAN, ThemeModeOption.PURE_MIDNIGHT -> true
                ThemeModeOption.LIGHT_ALABASTER -> false
                ThemeModeOption.SYSTEM_AUTO -> systemDark
            }
            val isPureMidnight = settings.themeMode == ThemeModeOption.PURE_MIDNIGHT

            LaunchedEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            WorshipHimTheme(
                darkTheme = isDarkTheme,
                pureMidnight = isPureMidnight,
                accentPalette = settings.accentPalette,
                refractionIntensity = settings.refractionIntensity
            ) {
                val stage = when {
                    settingsState != null && !settings.hasCompletedOnboarding && !hasCompletedWelcomeStep -> 1
                    settingsState != null && !settings.hasCompletedOnboarding -> 2
                    settingsState != null &&
                        settings.lastSeenVersionCode < BuildConfig.VERSION_CODE -> 3
                    else -> 4
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = stage,
                        animationSpec = tween(durationMillis = 320),
                        label = "appLaunchStage"
                    ) { currentStage ->
                        when (currentStage) {
                            1 -> WelcomeScreen(
                                onStartWorshipping = {
                                    scope.launch { appContainer.settingsRepository.setThemeMode(ThemeModeOption.DARK_OBSIDIAN) }
                                    hasCompletedWelcomeStep = true
                                },
                                onPreviewLightMode = {
                                    scope.launch { appContainer.settingsRepository.setThemeMode(ThemeModeOption.LIGHT_ALABASTER) }
                                    hasCompletedWelcomeStep = true
                                }
                            )
                            2 -> AudioSetupScreen(
                                onBack = { hasCompletedWelcomeStep = false },
                                onContinue = {
                                    scope.launch {
                                        appContainer.settingsRepository.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
                                        appContainer.settingsRepository.setOnboardingCompleted(true)
                                    }
                                }
                            )
                            3 -> PostUpdateWhatsNewScreen(
                                onContinue = {
                                    scope.launch {
                                        appContainer.settingsRepository.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
                                    }
                                }
                            )
                            else -> HomeScreen(
                                themeMode = settings.themeMode,
                                onThemeModeChange = { mode ->
                                    scope.launch { appContainer.settingsRepository.setThemeMode(mode) }
                                },
                                onToggleTheme = {
                                    val next = if (isDarkTheme) ThemeModeOption.LIGHT_ALABASTER else ThemeModeOption.DARK_OBSIDIAN
                                    scope.launch { appContainer.settingsRepository.setThemeMode(next) }
                                },
                                hideEmblemForSplash = showSplashOverlay,
                                onEmblemPositioned = { offset, sizePx -> badgeBounds = offset to sizePx }
                            )
                        }
                    }
                    if (showSplashOverlay) {
                        SplashOverlay(
                            targetBadgeBounds = badgeBounds,
                            onFinished = { showSplashOverlay = false }
                        )
                    } else if (stage == 4 && !dismissedLaunchUpdate && appUpdateResult is AppUpdateCheckResult.UpdateAvailable) {
                        SettingsUpdateDialog(
                            result = appUpdateResult,
                            onDismiss = { dismissedLaunchUpdate = true }
                        )
                    }
                }
            }
        }
    }
}
