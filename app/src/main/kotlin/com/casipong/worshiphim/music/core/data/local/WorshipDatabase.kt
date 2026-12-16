package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.casipong.worshiphim.music.core.database.CachedLyricsDao
import com.casipong.worshiphim.music.core.database.CachedLyricsEntity
import com.casipong.worshiphim.music.core.database.HomeFeedCacheDao
import com.casipong.worshiphim.music.core.database.HomeFeedCacheEntity

@Database(
    entities = [
        SavedTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        PlaybackHistoryEntity::class,
        HomeFeedCacheEntity::class,
        CachedLyricsEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class WorshipDatabase : RoomDatabase() {
    abstract fun savedTrackDao(): SavedTrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun homeFeedCacheDao(): HomeFeedCacheDao
    abstract fun cachedLyricsDao(): CachedLyricsDao

    companion object {
        fun create(context: Context): WorshipDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                WorshipDatabase::class.java,
                "worshiphim_music.db"
            ).fallbackToDestructiveMigration().build()
    }
}
