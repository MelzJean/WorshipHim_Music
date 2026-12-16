package com.casipong.worshiphim.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.ui.theme.WorshipHimTheme
import com.casipong.worshiphim.music.feature.home.HomeScreen
import com.casipong.worshiphim.music.feature.onboarding.AudioSetupScreen
import com.casipong.worshiphim.music.feature.onboarding.SplashScreen
import com.casipong.worshiphim.music.feature.onboarding.WelcomeScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as WorshipHimApplication).container

        setContent {
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var hasCompletedWelcomeStep by rememberSaveable { mutableStateOf(false) }

            val settingsState by appContainer.settingsRepository.settingsFlow.collectAsState(initial = null)
            val onlineTracks by appContainer.catalogRepository.onlineTracks.collectAsState()
            val localTracks by appContainer.catalogRepository.localTracks.collectAsState()
            val initialCatalogLoadDone by appContainer.catalogRepository.hasCompletedInitialLoad.collectAsState()
            val isStartupReady = settingsState != null &&
                (onlineTracks.isNotEmpty() || localTracks.isNotEmpty() || initialCatalogLoadDone)
            val settings = settingsState ?: UserSettings()
            val scope = rememberCoroutineScope()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (settings.themeMode) {
                ThemeModeOption.DARK_OBSIDIAN -> true
                ThemeModeOption.LIGHT_ALABASTER -> false
                ThemeModeOption.SYSTEM_AUTO -> systemDark
            }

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
                accentPalette = settings.accentPalette
            ) {
                val stage = when {
                    showSplash || settingsState == null -> 0
                    settings.hasCompletedOnboarding -> 3
                    !hasCompletedWelcomeStep -> 1
                    else -> 2
                }
                Crossfade(targetState = stage, label = "appLaunchStage") { currentStage ->
                    when (currentStage) {
                        0 -> SplashScreen(
                            isReady = isStartupReady,
                            onEnterSanctuary = { showSplash = false },
                            onSkipToHome = {
                                showSplash = false
                                scope.launch { appContainer.settingsRepository.setOnboardingCompleted(true) }
                            }
                        )
                        1 -> WelcomeScreen(
                            onStartWorshipping = {
                                scope.launch {
                                    appContainer.settingsRepository.setThemeMode(ThemeModeOption.DARK_OBSIDIAN)
                                }
                                hasCompletedWelcomeStep = true
                            },
                            onPreviewLightMode = {
                                scope.launch {
                                    appContainer.settingsRepository.setThemeMode(ThemeModeOption.LIGHT_ALABASTER)
                                }
                                hasCompletedWelcomeStep = true
                            }
                        )
                        2 -> AudioSetupScreen(
                            onBack = { hasCompletedWelcomeStep = false },
                            onContinue = {
                                scope.launch { appContainer.settingsRepository.setOnboardingCompleted(true) }
                            }
                        )
                        else -> HomeScreen(
                            themeMode = settings.themeMode,
                            onThemeModeChange = { mode ->
                                scope.launch { appContainer.settingsRepository.setThemeMode(mode) }
                            },
                            onToggleTheme = {
                                val next = if (isDarkTheme) {
                                    ThemeModeOption.LIGHT_ALABASTER
                                } else {
                                    ThemeModeOption.DARK_OBSIDIAN
                                }
                                scope.launch { appContainer.settingsRepository.setThemeMode(next) }
                            }
                        )
                    }
                }
            }
        }
    }
}
