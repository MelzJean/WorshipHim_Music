package com.casipong.worshiphim.music.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface HomeFeedCacheDao {
    @Query("SELECT * FROM home_feed_cache WHERE category = :categoryKey LIMIT 1")
    suspend fun getFeed(categoryKey: String): HomeFeedCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeed(entity: HomeFeedCacheEntity)
}
