package com.casipong.worshiphim.music.feature.lyrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.domain.LyricLine
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.WorshipLyricsRepository
import com.casipong.worshiphim.music.core.network.WorshipLyricsResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SyncedLyricsUiState(
    val isLoading: Boolean = true,
    val isSynced: Boolean = false,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: List<String> = emptyList(),
    val rawLyrics: String = "",
    val sourceLabel: String = "",
    val error: String? = null
)

class SyncedLyricsViewModel(
    private val track: WorshipTrack,
    private val lyricsRepository: WorshipLyricsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncedLyricsUiState())
    val uiState: StateFlow<SyncedLyricsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = SyncedLyricsUiState(isLoading = true)
            val result = runCatching { lyricsRepository.fetchLyrics(track) }
                .getOrDefault(WorshipLyricsResult.Empty)
            publishResult(result)
        }
    }

    fun saveCustomLyrics(rawText: String) {
        viewModelScope.launch {
            val result = runCatching { lyricsRepository.saveManualLyrics(track, rawText) }
                .getOrDefault(WorshipLyricsResult.Empty)
            publishResult(result)
        }
    }

    private fun publishResult(result: WorshipLyricsResult) {
        _uiState.value = if (result.hasLyrics) {
            SyncedLyricsUiState(
                isLoading = false,
                isSynced = result.isSynced,
                lines = result.syncedLines,
                plainLyrics = result.plainLines,
                rawLyrics = result.rawLyrics,
                sourceLabel = result.sourceLabel,
                error = null
            )
        } else {
            SyncedLyricsUiState(
                isLoading = false,
                isSynced = false,
                rawLyrics = "",
                sourceLabel = "",
                error = EMPTY_LYRICS_MESSAGE
            )
        }
    }

    companion object {
        const val EMPTY_LYRICS_MESSAGE = "No synced lyrics available for this song"

        fun factory(
            track: WorshipTrack,
            lyricsRepository: WorshipLyricsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SyncedLyricsViewModel(track, lyricsRepository) as T
        }
    }
}
