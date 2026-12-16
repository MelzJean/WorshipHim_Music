package com.casipong.worshiphim.music.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface HomeFeedCacheDao {
    @Query("SELECT * FROM home_feed_cache WHERE category = :category LIMIT 1")
    suspend fun getCachedFeed(category: String): HomeFeedCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedFeed(entity: HomeFeedCacheEntity)
}
