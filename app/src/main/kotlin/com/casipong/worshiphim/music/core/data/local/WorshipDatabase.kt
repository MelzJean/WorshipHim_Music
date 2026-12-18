package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
        DailyPlaybackEntity::class,
        HomeFeedCacheEntity::class,
        CachedLyricsEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class WorshipDatabase : RoomDatabase() {
    abstract fun savedTrackDao(): SavedTrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun dailyPlaybackDao(): DailyPlaybackDao
    abstract fun homeFeedCacheDao(): HomeFeedCacheDao
    abstract fun cachedLyricsDao(): CachedLyricsDao

    companion object {
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `daily_playback` (" +
                        "`trackId` TEXT NOT NULL, `dayKey` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`artist` TEXT NOT NULL, `artworkUrl` TEXT NOT NULL, `genreName` TEXT NOT NULL, " +
                        "`playCount` INTEGER NOT NULL, `totalListenedMs` INTEGER NOT NULL, " +
                        "`lastPlayedAt` INTEGER NOT NULL, PRIMARY KEY(`trackId`, `dayKey`))"
                )
            }
        }

        fun create(context: Context): WorshipDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                WorshipDatabase::class.java,
                "worshiphim_music.db"
            ).addMigrations(MIGRATION_7_8).fallbackToDestructiveMigration(dropAllTables = true).build()
    }
}
