package com.casipong.worshiphim.music.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedTrackDao {
    @Query("SELECT * FROM saved_tracks WHERE isFavorite = 1 ORDER BY title ASC")
    fun observeFavorites(): Flow<List<SavedTrackEntity>>

    @Query("SELECT * FROM saved_tracks WHERE localUri != '' OR isLocal = 1 ORDER BY downloadedAt DESC, title ASC")
    fun observeOfflineDownloads(): Flow<List<SavedTrackEntity>>

    @Query("SELECT * FROM saved_tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 30")
    fun observeRecentlyPlayed(): Flow<List<SavedTrackEntity>>

    @Query("SELECT * FROM saved_tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    suspend fun getRecentlyPlayed(limit: Int = 10): List<SavedTrackEntity>

    @Query("SELECT * FROM saved_tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 100")
    suspend fun getAllRecentlyPlayed(): List<SavedTrackEntity>

    @Query("UPDATE saved_tracks SET lastPlayedAt = 0 WHERE lastPlayedAt > 0")
    suspend fun clearRecentlyPlayed()

    @Query("SELECT * FROM saved_tracks WHERE isFavorite = 1 ORDER BY lastPlayedAt DESC, title ASC LIMIT :limit")
    suspend fun getFavoriteTracks(limit: Int = 10): List<SavedTrackEntity>

    @Query("SELECT * FROM saved_tracks WHERE isFavorite = 1 ORDER BY title ASC")
    suspend fun getAllFavorites(): List<SavedTrackEntity>

    @Query("SELECT * FROM saved_tracks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedTrackEntity?

    @Query("SELECT * FROM saved_tracks WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SavedTrackEntity?>

    @Query("SELECT * FROM saved_tracks WHERE localUri != ''")
    suspend fun getAllDownloaded(): List<SavedTrackEntity>

    @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM saved_tracks WHERE localUri != ''")
    fun observeTotalDownloadedBytes(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: SavedTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<SavedTrackEntity>)

    @Query("UPDATE saved_tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE saved_tracks SET localUri = :localUri, downloadedAt = :downloadedAt, fileSizeBytes = :fileSizeBytes WHERE id = :id")
    suspend fun updateDownload(id: String, localUri: String, downloadedAt: Long, fileSizeBytes: Long)

    @Query("UPDATE saved_tracks SET localUri = '', downloadedAt = 0, fileSizeBytes = 0, isLocal = 0 WHERE id = :id")
    suspend fun clearDownload(id: String)

    @Query("UPDATE saved_tracks SET localUri = '', downloadedAt = 0, fileSizeBytes = 0, isLocal = 0 WHERE localUri != '' OR isLocal = 1")
    suspend fun clearAllDownloads()

    @Query("UPDATE saved_tracks SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun updateLastPlayed(id: String, timestamp: Long)

    @Query("UPDATE saved_tracks SET lyricsLrc = :lyricsLrc, lyricsPlain = :lyricsPlain WHERE id = :id")
    suspend fun updateLyrics(id: String, lyricsLrc: String, lyricsPlain: String)
}

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    suspend fun getAllPlaylistsWithTracks(): List<PlaylistWithTracks>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_track_cross_ref WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)
}

@Dao
interface PlaybackHistoryDao {
    @Query("SELECT * FROM playback_history WHERE monthKey = :monthKey ORDER BY playCount DESC, totalListenedMs DESC")
    fun observeByMonth(monthKey: String): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAt DESC LIMIT :limit")
    suspend fun getRecentHistory(limit: Int = 10): List<PlaybackHistoryEntity>

    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAt DESC")
    suspend fun getAllHistory(): List<PlaybackHistoryEntity>

    @Query("SELECT * FROM playback_history WHERE trackId = :trackId AND monthKey = :monthKey LIMIT 1")
    suspend fun get(trackId: String, monthKey: String): PlaybackHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PlaybackHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<PlaybackHistoryEntity>)
}

@Dao
interface DailyPlaybackDao {
    @Query("SELECT * FROM daily_playback WHERE dayKey = :dayKey ORDER BY playCount DESC, totalListenedMs DESC")
    suspend fun getByDay(dayKey: String): List<DailyPlaybackEntity>

    @Query("SELECT * FROM daily_playback ORDER BY lastPlayedAt DESC")
    suspend fun getAll(): List<DailyPlaybackEntity>

    @Query("SELECT * FROM daily_playback WHERE trackId = :trackId AND dayKey = :dayKey LIMIT 1")
    suspend fun get(trackId: String, dayKey: String): DailyPlaybackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DailyPlaybackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<DailyPlaybackEntity>)
}
