package com.elegance.music.data.repository

import com.elegance.innertube.YouTube
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.LyricsEntity
import com.elegance.music.data.db.MusicDao
import com.elegance.music.data.db.PlaylistEntity
import com.elegance.music.data.db.PlaylistSongMap
import com.elegance.music.data.db.PlaylistWithSongs
import com.elegance.music.data.db.SearchHistoryEntity
import com.elegance.music.data.db.SongEntity
import com.elegance.music.data.remote.LyricsDocument
import com.elegance.music.data.remote.LyricsRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class MusicRepository @Inject constructor(
    private val dao: MusicDao,
    private val lyricsRepository: LyricsRepository,
) {
    fun observeLikedSongs(): Flow<List<SongEntity>> = dao.observeLikedSongs()

    fun observeRecentSongs(): Flow<List<SongEntity>> = dao.observeRecentSongs()

    fun observeDownloadedSongs(): Flow<List<SongEntity>> = dao.observeDownloadedSongs()

    fun observePlaylistsWithSongs(): Flow<List<PlaylistWithSongs>> = dao.observePlaylistsWithSongs()

    fun observePlaylistSongs(playlistId: String): Flow<List<SongEntity>> = dao.observePlaylistSongs(playlistId)

    fun observeSong(songId: String): Flow<SongEntity?> = dao.observeSong(songId)

    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()

    suspend fun recordSongPlay(song: SongItem) {
        dao.upsertSongMetadata(SongEntity.fromSongItem(song))
        dao.recordPlay(song.id)
    }

    suspend fun toggleLike(song: SongItem): Boolean {
        val existing = dao.getSong(song.id)
        val newLiked = !(existing?.liked ?: false)
        dao.upsertSongMetadata(SongEntity.fromSongItem(song))
        dao.setLiked(song.id, newLiked)
        if (!YouTube.cookie.isNullOrBlank()) {
            YouTube.likeVideo(song.id, newLiked)
        }
        return newLiked
    }

    suspend fun createPlaylist(name: String, firstSong: SongItem? = null): PlaylistEntity {
        val playlist =
            PlaylistEntity(
                id = "local_${UUID.randomUUID()}",
                name = name.trim().ifBlank { "Untitled Playlist" },
            )
        dao.upsertPlaylist(playlist)
        if (firstSong != null) {
            addSongToPlaylist(playlist.id, firstSong)
        }
        return playlist
    }

    suspend fun addSongToPlaylist(playlistId: String, song: SongItem) {
        dao.upsertSongMetadata(SongEntity.fromSongItem(song))
        val nextPos = dao.maxPositionInPlaylist(playlistId) + 1
        dao.insertPlaylistSongMap(
            PlaylistSongMap(
                playlistId = playlistId,
                songId = song.id,
                position = nextPos,
            ),
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) dao.renamePlaylist(playlistId, clean)
    }

    suspend fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            dao.insertSearchHistory(SearchHistoryEntity(query = clean))
        }
    }

    suspend fun removeSearchQuery(query: String) = dao.deleteSearchHistory(query)

    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun getOrFetchLyrics(song: SongItem): LyricsDocument? {
        dao.getLyrics(song.id)?.let { cached ->
            return lyricsRepository.parseDocument(cached.rawLyrics, source = cached.source)
        }
        val fetched =
            lyricsRepository.fetchLyrics(
                videoId = song.id,
                title = song.title,
                artist = song.artists.joinToString(", ") { it.name },
                durationSeconds = song.duration ?: 0,
            )
        if (fetched != null) {
            dao.saveLyrics(
                LyricsEntity(
                    songId = song.id,
                    rawLyrics = fetched.raw,
                    source = fetched.source,
                ),
            )
        }
        return fetched
    }
}
