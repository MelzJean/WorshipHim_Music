package com.casipong.worshiphim.music.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CachedLyricsDao {

    @Query("SELECT * FROM cached_lyrics WHERE trackKey = :trackKey LIMIT 1")
    suspend fun getLyrics(trackKey: String): CachedLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(entity: CachedLyricsEntity)

    @Query("DELETE FROM cached_lyrics WHERE trackKey = :trackKey")
    suspend fun deleteLyrics(trackKey: String)

    @Query("DELETE FROM cached_lyrics WHERE sourceLabel != 'Custom' AND trackKey NOT LIKE 'v2|%'")
    suspend fun purgeUnverifiedCache()
}
