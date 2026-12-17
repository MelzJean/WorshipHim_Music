package com.casipong.worshiphim.music.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.casipong.worshiphim.music.core.domain.model.AccentPaletteOption
import com.casipong.worshiphim.music.core.domain.model.RefractionIntensity
import com.casipong.worshiphim.music.core.domain.model.ThemeModeOption
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "worshiphim_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REFRACTION = stringPreferencesKey("refraction_intensity")
        val AMBIENT_GLOW = booleanPreferencesKey("ambient_glow_enabled")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val WIFI_QUALITY = intPreferencesKey("wifi_quality_index")
        val MOBILE_QUALITY = intPreferencesKey("mobile_quality_index")
        val AUTO_ADJUST_SIGNAL = booleanPreferencesKey("auto_adjust_weak_signal")
        val DOWNLOAD_QUALITY = intPreferencesKey("download_quality_index")
        val DOWNLOAD_DIR_URI = stringPreferencesKey("download_directory_uri")
        val DOWNLOAD_DIR_LABEL = stringPreferencesKey("download_directory_label")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val AUTO_DOWNLOAD_LIKED = booleanPreferencesKey("auto_download_liked")
        val AUTO_DOWNLOAD_LYRICS = booleanPreferencesKey("auto_download_lyrics")
        val CROSSFADE_SECONDS = floatPreferencesKey("crossfade_seconds")
        val GAPLESS_ENABLED = booleanPreferencesKey("gapless_enabled")
        val LOUDNESS_NORM = booleanPreferencesKey("loudness_normalization")
        val LOUDNESS_BOOST = booleanPreferencesKey("loudness_boost_enabled")
        val BIT_PERFECT_DAC = booleanPreferencesKey("bit_perfect_usb_dac")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on_lyrics")
        val DYNAMIC_LOCKSCREEN_WALLPAPER = booleanPreferencesKey("dynamic_lockscreen_wallpaper")
        val SLEEP_TIMER = intPreferencesKey("sleep_timer_index")
        val SYNC_CHORDS = booleanPreferencesKey("sync_chords_worshiphim")
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val HIDE_SHORT_AUDIO_60S = booleanPreferencesKey("hide_short_audio_under_60s")
        val ACTIVE_LOCAL_FOLDER_PATH = stringPreferencesKey("active_local_folder_path")
        val ACTIVE_LOCAL_FOLDER_URI = stringPreferencesKey("active_local_folder_uri")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
        val MINUS_ONE_SERVER_URL = stringPreferencesKey("minus_one_server_url")
        val MINUS_ONE_API_KEY = stringPreferencesKey("minus_one_api_key")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            UserSettings(
                themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeModeOption.DARK_OBSIDIAN),
                refractionIntensity = enumOrDefault(prefs[Keys.REFRACTION], RefractionIntensity.BALANCED),
                ambientGlowEnabled = prefs[Keys.AMBIENT_GLOW] ?: true,
                accentPalette = enumOrDefault(prefs[Keys.ACCENT_PALETTE], AccentPaletteOption.SANCTUARY_GOLD),
                wifiQualityIndex = prefs[Keys.WIFI_QUALITY] ?: 0,
                mobileQualityIndex = prefs[Keys.MOBILE_QUALITY] ?: 1,
                autoAdjustWeakSignal = prefs[Keys.AUTO_ADJUST_SIGNAL] ?: true,
                downloadQualityIndex = prefs[Keys.DOWNLOAD_QUALITY] ?: 0,
                downloadDirectoryUri = prefs[Keys.DOWNLOAD_DIR_URI] ?: "",
                downloadDirectoryLabel = prefs[Keys.DOWNLOAD_DIR_LABEL]
                    ?: "/storage/emulated/0/Music/WorshipHim",
                downloadWifiOnly = prefs[Keys.DOWNLOAD_WIFI_ONLY] ?: true,
                autoDownloadLiked = prefs[Keys.AUTO_DOWNLOAD_LIKED] ?: true,
                autoDownloadLyrics = prefs[Keys.AUTO_DOWNLOAD_LYRICS] ?: true,
                crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 4.5f,
                gaplessEnabled = prefs[Keys.GAPLESS_ENABLED] ?: true,
                loudnessNormalization = prefs[Keys.LOUDNESS_NORM] ?: true,
                loudnessBoostEnabled = prefs[Keys.LOUDNESS_BOOST] ?: true,
                bitPerfectUsbDac = prefs[Keys.BIT_PERFECT_DAC] ?: true,
                keepScreenOnLyrics = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                dynamicLockscreenWallpaper = prefs[Keys.DYNAMIC_LOCKSCREEN_WALLPAPER] ?: false,
                sleepTimerIndex = prefs[Keys.SLEEP_TIMER] ?: 0,
                syncChordsWithWorshipHim = prefs[Keys.SYNC_CHORDS] ?: true,
                hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
                equalizerEnabled = prefs[Keys.EQ_ENABLED] ?: true,
                equalizerPreset = prefs[Keys.EQ_PRESET] ?: "Flat",
                equalizerBands = prefs[Keys.EQ_BANDS] ?: "0,0,0,0,0,0,0,0,0,0,0,0,0,0,0",
                hideShortAudioUnder60s = prefs[Keys.HIDE_SHORT_AUDIO_60S] ?: true,
                activeLocalFolderPath = prefs[Keys.ACTIVE_LOCAL_FOLDER_PATH] ?: "/storage/emulated/0/Music",
                activeLocalFolderUri = prefs[Keys.ACTIVE_LOCAL_FOLDER_URI],
                lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0,
                minusOneServerUrl = prefs[Keys.MINUS_ONE_SERVER_URL]
                    ?.takeIf { it.isNotBlank() }
                    ?: UserSettings.DEFAULT_MINUS_ONE_SERVER_URL,
                minusOneApiKey = prefs[Keys.MINUS_ONE_API_KEY] ?: ""
            )
        }

    suspend fun setThemeMode(mode: ThemeModeOption) = update(Keys.THEME_MODE, mode.name)
    suspend fun setRefractionIntensity(intensity: RefractionIntensity) = update(Keys.REFRACTION, intensity.name)
    suspend fun setAmbientGlowEnabled(enabled: Boolean) = update(Keys.AMBIENT_GLOW, enabled)
    suspend fun setAccentPalette(palette: AccentPaletteOption) = update(Keys.ACCENT_PALETTE, palette.name)
    suspend fun setWifiQualityIndex(index: Int) = update(Keys.WIFI_QUALITY, index)
    suspend fun setMobileQualityIndex(index: Int) = update(Keys.MOBILE_QUALITY, index)
    suspend fun setAutoAdjustWeakSignal(enabled: Boolean) = update(Keys.AUTO_ADJUST_SIGNAL, enabled)
    suspend fun setDownloadQualityIndex(index: Int) = update(Keys.DOWNLOAD_QUALITY, index)
    suspend fun setDownloadWifiOnly(enabled: Boolean) = update(Keys.DOWNLOAD_WIFI_ONLY, enabled)
    suspend fun setAutoDownloadLiked(enabled: Boolean) = update(Keys.AUTO_DOWNLOAD_LIKED, enabled)
    suspend fun setAutoDownloadLyrics(enabled: Boolean) = update(Keys.AUTO_DOWNLOAD_LYRICS, enabled)
    suspend fun setCrossfadeSeconds(seconds: Float) = update(Keys.CROSSFADE_SECONDS, seconds)
    suspend fun setGaplessEnabled(enabled: Boolean) = update(Keys.GAPLESS_ENABLED, enabled)
    suspend fun setLoudnessNormalization(enabled: Boolean) = update(Keys.LOUDNESS_NORM, enabled)
    suspend fun setLoudnessBoostEnabled(enabled: Boolean) = update(Keys.LOUDNESS_BOOST, enabled)
    suspend fun setBitPerfectUsbDac(enabled: Boolean) = update(Keys.BIT_PERFECT_DAC, enabled)
    suspend fun setKeepScreenOnLyrics(enabled: Boolean) = update(Keys.KEEP_SCREEN_ON, enabled)
    suspend fun setDynamicLockscreenWallpaper(enabled: Boolean) = update(Keys.DYNAMIC_LOCKSCREEN_WALLPAPER, enabled)
    suspend fun setSleepTimerIndex(index: Int) = update(Keys.SLEEP_TIMER, index)
    suspend fun setSyncChordsWithWorshipHim(enabled: Boolean) = update(Keys.SYNC_CHORDS, enabled)
    suspend fun setOnboardingCompleted(completed: Boolean) = update(Keys.ONBOARDING_DONE, completed)
    suspend fun setEqualizerEnabled(enabled: Boolean) = update(Keys.EQ_ENABLED, enabled)
    suspend fun setEqualizerPreset(preset: String) = update(Keys.EQ_PRESET, preset)
    suspend fun setEqualizerBands(bands: String) = update(Keys.EQ_BANDS, bands)
    suspend fun setHideShortAudioUnder60s(enabled: Boolean) = update(Keys.HIDE_SHORT_AUDIO_60S, enabled)
    suspend fun setLastSeenVersionCode(versionCode: Int) = update(Keys.LAST_SEEN_VERSION_CODE, versionCode)

    suspend fun setMinusOneServerConfig(serverUrl: String, apiKey: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MINUS_ONE_SERVER_URL] = serverUrl.trim().trimEnd('/')
            prefs[Keys.MINUS_ONE_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setActiveLocalFolder(displayPath: String, treeUri: String?) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LOCAL_FOLDER_PATH] = displayPath.ifBlank { "/storage/emulated/0/Music" }
            if (treeUri.isNullOrBlank()) prefs.remove(Keys.ACTIVE_LOCAL_FOLDER_URI)
            else prefs[Keys.ACTIVE_LOCAL_FOLDER_URI] = treeUri
        }
    }

    suspend fun setDownloadDirectory(uri: String, displayLabel: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DOWNLOAD_DIR_URI] = uri
            prefs[Keys.DOWNLOAD_DIR_LABEL] = displayLabel
        }
    }

    private suspend fun <T> update(key: Preferences.Key<T>, value: T) {
        context.settingsDataStore.edit { prefs -> prefs[key] = value }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
