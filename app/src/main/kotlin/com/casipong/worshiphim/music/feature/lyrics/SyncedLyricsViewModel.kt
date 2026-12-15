package com.casipong.worshiphim.music.feature.lyrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.casipong.worshiphim.music.core.data.local.SavedTrackDao
import com.casipong.worshiphim.music.core.data.local.SavedTrackEntity
import com.casipong.worshiphim.music.core.domain.LrcParser
import com.casipong.worshiphim.music.core.domain.LyricLine
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import com.casipong.worshiphim.music.core.network.LrcLibDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SyncedLyricsUiState(
    val isLoading: Boolean = true,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: List<String> = emptyList(),
    val sourceLabel: String = "LRCLIB",
    val error: String? = null
)

class SyncedLyricsViewModel(
    private val track: WorshipTrack,
    private val savedTrackDao: SavedTrackDao,
    private val lrcLibDataSource: LrcLibDataSource
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncedLyricsUiState())
    val uiState: StateFlow<SyncedLyricsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = SyncedLyricsUiState(isLoading = true)
            val cached = savedTrackDao.getById(track.id)
            val cachedSynced = cached?.lyricsLrc?.takeIf { it.isNotBlank() }
            val cachedPlain = cached?.lyricsPlain?.takeIf { it.isNotBlank() }
            if (cachedSynced != null || cachedPlain != null) {
                publish(cachedSynced, cachedPlain, "Saved offline")
                return@launch
            }
            val fetched = runCatching { lrcLibDataSource.fetchLyrics(track.artist, track.title) }.getOrNull()
            if (fetched != null && fetched.hasContent) {
                persist(fetched.syncedLyrics.orEmpty(), fetched.plainLyrics.orEmpty())
                publish(fetched.syncedLyrics, fetched.plainLyrics, "LRCLIB")
            } else {
                _uiState.value = SyncedLyricsUiState(
                    isLoading = false,
                    error = "No lyrics found for this song yet."
                )
            }
        }
    }

    private fun publish(synced: String?, plain: String?, source: String) {
        val parsed = LrcParser.parse(synced)
        val plainLines = LrcParser.plainLines(plain)
        _uiState.value = SyncedLyricsUiState(
            isLoading = false,
            lines = parsed,
            plainLyrics = if (parsed.isEmpty()) plainLines else emptyList(),
            sourceLabel = source,
            error = if (parsed.isEmpty() && plainLines.isEmpty()) "No lyrics found for this song yet." else null
        )
    }

    private suspend fun persist(synced: String, plain: String) {
        if (savedTrackDao.getById(track.id) == null) {
            savedTrackDao.upsert(SavedTrackEntity.fromDomain(track))
        }
        savedTrackDao.updateLyrics(track.id, synced, plain)
    }

    companion object {
        fun factory(
            track: WorshipTrack,
            savedTrackDao: SavedTrackDao,
            lrcLibDataSource: LrcLibDataSource
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SyncedLyricsViewModel(track, savedTrackDao, lrcLibDataSource) as T
        }
    }
}
