package com.casipong.worshiphim.music.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.data.WorshipMusicRepository
import com.casipong.worshiphim.music.core.data.download.WorshipDownloadManager
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsStorageState(
    val settings: UserSettings = UserSettings(),
    val cacheBytes: Long = 0L,
    val downloadedBytes: Long = 0L
)

class SettingsViewModel(
    val settingsRepository: SettingsRepository,
    val musicRepository: WorshipMusicRepository,
    private val downloadManager: WorshipDownloadManager
) : ViewModel() {

    private val _storageState = MutableStateFlow(SettingsStorageState())
    val storageState: StateFlow<SettingsStorageState> = _storageState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collectLatest { prefs ->
                _storageState.update { it.copy(settings = prefs) }
            }
        }
        viewModelScope.launch {
            musicRepository.totalDownloadedBytes.collectLatest { bytes ->
                _storageState.update { it.copy(downloadedBytes = bytes) }
            }
        }
        refreshStorageMetrics()
    }

    fun refreshStorageMetrics() {
        viewModelScope.launch {
            val cache = musicRepository.calculateCacheBytes()
            val downloaded = downloadManager.getTotalDownloadedBytes()
            _storageState.update { it.copy(cacheBytes = cache, downloadedBytes = downloaded) }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val remaining = musicRepository.clearCache()
            _storageState.update { it.copy(cacheBytes = remaining) }
        }
    }

    fun removeAllDownloads() {
        viewModelScope.launch {
            downloadManager.clearAllDownloads()
            _storageState.update { it.copy(downloadedBytes = 0L) }
        }
    }

    fun setDownloadDirectory(uri: String, label: String) {
        viewModelScope.launch { settingsRepository.setDownloadDirectory(uri, label) }
    }

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            musicRepository: WorshipMusicRepository,
            downloadManager: WorshipDownloadManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(settingsRepository, musicRepository, downloadManager) as T
        }
    }
}
