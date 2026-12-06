package com.elegance.music.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.elegance.innertube.models.Album
import com.elegance.innertube.models.Artist
import com.elegance.innertube.models.SongItem

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistText: String,
    val artistId: String? = null,
    val albumTitle: String? = null,
    val albumId: String? = null,
    val thumbnailUrl: String,
    val durationSeconds: Int = 0,
    val liked: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val localFilePath: String? = null,
    val downloadedAt: Long = 0L,
    val listenedMs: Long = 0L,
    val category: String = "",
    val audioMimeType: String = "",
    val fileSizeBytes: Long = 0L,
) {
    fun toSongItem(): SongItem =
        SongItem(
            id = id,
            title = title,
            artists = listOf(Artist(name = artistText, id = artistId)),
            album = if (!albumTitle.isNullOrBlank() && !albumId.isNullOrBlank()) Album(albumTitle, albumId) else null,
            duration = durationSeconds.takeIf { it > 0 },
            thumbnail = thumbnailUrl,
        )

    companion object {
        fun fromSongItem(item: SongItem): SongEntity =
            SongEntity(
                id = item.id,
                title = item.title,
                artistText = item.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
                artistId = item.artists.firstOrNull()?.id,
                albumTitle = item.album?.name,
                albumId = item.album?.id,
                thumbnailUrl = item.thumbnail,
                durationSeconds = item.duration ?: 0,
            )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val browseId: String? = null,
    val thumbnailUrl: String? = null,
    val isYouTubeSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_song_map",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId"), Index("songId")],
)
data class PlaylistSongMap(
    val playlistId: String,
    val songId: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis(),
)

data class PlaylistWithSongs(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistSongMap::class,
            parentColumn = "playlistId",
            entityColumn = "songId",
        ),
    )
    val songs: List<SongEntity>,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val songId: String,
    val rawLyrics: String,
    val source: String,
    val updatedAt: Long = System.currentTimeMillis(),
)
