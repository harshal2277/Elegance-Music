package com.elegance.music.data.repository

import com.elegance.innertube.YouTube
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.CategoryListenStat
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
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

object MusicCategoryClassifier {
    private val categoryKeywords: List<Pair<String, List<String>>> =
        listOf(
            "Lo-Fi & Chill" to listOf("lofi", "lo-fi", "chill", "study", "ambient", "sleep", "rain"),
            "Bollywood" to listOf("bollywood", "hindi", "punjabi", "arijit", "pritam", "shreya", "rahman", "t-series", "desi", "bhangra"),
            "Hip-Hop / Rap" to listOf("hip hop", "hip-hop", "rap", "trap", "drill", "freestyle", "kendrick", "drake", "eminem", "travis", "kanye"),
            "R&B / Soul" to listOf("r&b", "rnb", "soul", "weeknd", "sza", "frank ocean", "bruno mars", "usher", "alicia"),
            "Rock" to listOf("rock", "metal", "punk", "grunge", "guitar", "nirvana", "linkin park", "queen", "metallica", "coldplay", "imagine dragons"),
            "Electronic" to listOf("edm", "electronic", "techno", "house", "trance", "dubstep", "synth", "remix", "alan walker", "avicii", "daft punk", "calvin harris"),
            "Indie" to listOf("indie", "alternative", "tame impala", "arctic monkeys", "lana del rey", "mitski", "phoebe"),
            "Classical" to listOf("classical", "symphony", "concerto", "sonata", "piano", "violin", "orchestra", "mozart", "beethoven", "chopin", "bach"),
            "Jazz" to listOf("jazz", "saxophone", "blues", "swing", "miles davis", "coltrane", "sinatra", "bossa"),
            "Acoustic" to listOf("acoustic", "unplugged", "live session", "folk", "singer-songwriter"),
            "Workout" to listOf("workout", "gym", "fitness", "running", "pump", "phonk", "cardio"),
            "Pop" to listOf("pop", "taylor swift", "dua lipa", "ariana", "billie eilish", "ed sheeran", "justin bieber", "olivia rodrigo", "harry styles", "sabrina"),
        )

    fun inferCategory(song: SongItem, hintedCategory: String? = null): String {
        val hint = hintedCategory?.trim().orEmpty()
        if (hint.isNotEmpty()) return hint

        val haystack =
            buildString {
                append(song.title)
                append(' ')
                song.artists.forEach {
                    append(it.name)
                    append(' ')
                }
                song.album?.name?.let {
                    append(it)
                    append(' ')
                }
            }.lowercase()

        for ((category, keywords) in categoryKeywords) {
            if (keywords.any { keyword -> haystack.contains(keyword) }) {
                return category
            }
        }
        return "General"
    }
}

@Singleton
class MusicRepository @Inject constructor(
    private val dao: MusicDao,
    private val lyricsRepository: LyricsRepository,
) {
    private val songCategoryHints = ConcurrentHashMap<String, String>()

    fun observeLikedSongs(): Flow<List<SongEntity>> = dao.observeLikedSongs()

    fun observeRecentSongs(): Flow<List<SongEntity>> = dao.observeRecentSongs()

    fun observeDownloadedSongs(): Flow<List<SongEntity>> = dao.observeDownloadedSongs()

    fun observeFavoriteSongs(limit: Int = 20): Flow<List<SongEntity>> = dao.observeFavoriteSongs(limit)

    fun observeCategoryStats(): Flow<List<CategoryListenStat>> = dao.observeCategoryStats()

    fun rememberSongCategory(songId: String, category: String) {
        val clean = category.trim()
        if (songId.isNotBlank() && clean.isNotEmpty()) {
            songCategoryHints[songId] = clean
        }
    }

    fun inferSongCategory(song: SongItem): String =
        MusicCategoryClassifier.inferCategory(song, hintedCategory = songCategoryHints[song.id])

    suspend fun recordListenTime(song: SongItem, deltaMs: Long, category: String) {
        if (song.id.isBlank() || deltaMs <= 0L) return
        val resolvedCategory = category.trim().ifBlank { inferSongCategory(song) }
        dao.upsertSongMetadata(SongEntity.fromSongItem(song))
        dao.addListeningTime(songId = song.id, deltaMs = deltaMs, category = resolvedCategory)
    }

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
