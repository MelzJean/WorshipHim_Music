package com.casipong.worshiphim.music.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedTrackEntity::class, PlaylistEntity::class, PlaylistTrackCrossRef::class, PlaybackHistoryEntity::class],
    version = 4,
    exportSchema = false
)
abstract class WorshipDatabase : RoomDatabase() {
    abstract fun savedTrackDao(): SavedTrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao

    companion object {
        fun create(context: Context): WorshipDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                WorshipDatabase::class.java,
                "worshiphim_music.db"
            ).fallbackToDestructiveMigration().build()
    }
}
