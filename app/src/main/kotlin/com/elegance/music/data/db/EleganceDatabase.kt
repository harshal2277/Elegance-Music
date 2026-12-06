package com.elegance.music.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

data class CategoryListenStat(
    val category: String,
    val totalMs: Long,
    val songCount: Int,
)

@Dao
interface MusicDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSongIgnore(song: SongEntity): Long

    @Query(
        """
        UPDATE songs SET
            title = :title,
            artistText = :artistText,
            thumbnailUrl = :thumbnailUrl,
            durationSeconds = CASE WHEN :durationSeconds > 0 THEN :durationSeconds ELSE durationSeconds END
        WHERE id = :id
        """,
    )
    suspend fun updateSongMetadata(id: String, title: String, artistText: String, thumbnailUrl: String, durationSeconds: Int)

    @Transaction
    suspend fun upsertSongMetadata(song: SongEntity) {
        val rowId = insertSongIgnore(song)
        if (rowId == -1L) {
            updateSongMetadata(song.id, song.title, song.artistText, song.thumbnailUrl, song.durationSeconds)
        }
    }

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getSong(id: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id = :id")
    fun observeSong(id: String): Flow<SongEntity?>

    @Query("SELECT * FROM songs WHERE liked = 1 ORDER BY addedAt DESC")
    fun observeLikedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 50")
    fun observeRecentSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE localFilePath IS NOT NULL AND localFilePath != '' ORDER BY downloadedAt DESC")
    fun observeDownloadedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE listenedMs > 0 OR playCount > 0 ORDER BY listenedMs DESC, playCount DESC LIMIT :limit")
    fun observeFavoriteSongs(limit: Int = 20): Flow<List<SongEntity>>

    @Query(
        """
        SELECT category AS category,
               SUM(listenedMs) AS totalMs,
               COUNT(*) AS songCount
        FROM songs
        WHERE category != '' AND listenedMs > 0
        GROUP BY category
        ORDER BY totalMs DESC
        """,
    )
    fun observeCategoryStats(): Flow<List<CategoryListenStat>>

    @Query("UPDATE songs SET liked = :liked WHERE id = :songId")
    suspend fun setLiked(songId: String, liked: Boolean)

    @Query(
        """
        UPDATE songs SET
            localFilePath = :localFilePath,
            downloadedAt = :downloadedAt,
            audioMimeType = :audioMimeType,
            fileSizeBytes = :fileSizeBytes
        WHERE id = :songId
        """,
    )
    suspend fun markDownloaded(
        songId: String,
        localFilePath: String,
        downloadedAt: Long,
        audioMimeType: String = "",
        fileSizeBytes: Long = 0L,
    )

    @Query("UPDATE songs SET localFilePath = NULL, downloadedAt = 0, audioMimeType = '', fileSizeBytes = 0 WHERE id = :songId")
    suspend fun clearDownload(songId: String)

    @Query(
        """
        UPDATE songs SET
            listenedMs = listenedMs + :deltaMs,
            category = CASE WHEN :category != '' THEN :category ELSE category END
        WHERE id = :songId
        """,
    )
    suspend fun addListeningTime(songId: String, deltaMs: Long, category: String)

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE id = :songId")
    suspend fun recordPlay(songId: String, timestamp: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: String, name: String)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylistsWithSongs(): Flow<List<PlaylistWithSongs>>

    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN playlist_song_map m ON s.id = m.songId
        WHERE m.playlistId = :playlistId
        ORDER BY m.position ASC
        """,
    )
    fun observePlaylistSongs(playlistId: String): Flow<List<SongEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_song_map WHERE playlistId = :playlistId")
    suspend fun maxPositionInPlaylist(playlistId: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSongMap(map: PlaylistSongMap)

    @Query("DELETE FROM playlist_song_map WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity)

    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 20")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun deleteSearchHistory(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM lyrics WHERE songId = :songId")
    suspend fun getLyrics(songId: String): LyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(lyrics: LyricsEntity)
}

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongMap::class,
        SearchHistoryEntity::class,
        LyricsEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class EleganceDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao

    companion object {
        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE songs ADD COLUMN localFilePath TEXT")
                    db.execSQL("ALTER TABLE songs ADD COLUMN downloadedAt INTEGER NOT NULL DEFAULT 0")
                }
            }

        val MIGRATION_2_3 =
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE songs ADD COLUMN listenedMs INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE songs ADD COLUMN category TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE songs ADD COLUMN audioMimeType TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE songs ADD COLUMN fileSizeBytes INTEGER NOT NULL DEFAULT 0")
                }
            }
    }
}
