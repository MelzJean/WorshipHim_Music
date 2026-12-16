package com.casipong.worshiphim.music.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_lyrics")
data class CachedLyricsEntity(
    @PrimaryKey val trackKey: String,
    val rawLyrics: String,
    val isSynced: Boolean,
    val sourceLabel: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)
