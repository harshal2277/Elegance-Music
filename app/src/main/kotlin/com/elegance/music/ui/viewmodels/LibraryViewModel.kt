package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.PlaylistWithSongs
import com.elegance.music.data.db.SongEntity
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RemoteLibraryState(
    val playlists: List<PlaylistItem> = emptyList(),
    val likedSongs: List<SongItem> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val artists: List<ArtistItem> = emptyList(),
    val isSyncing: Boolean = false,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val userPreferences: UserPreferences,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    val downloadedSongs: StateFlow<List<SongEntity>> =
        repository
            .observeDownloadedSongs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val localPlaylists: StateFlow<List<PlaylistWithSongs>> =
        repository
            .observePlaylistsWithSongs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedSongs: StateFlow<List<SongEntity>> =
        repository
            .observeLikedSongs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentSongs: StateFlow<List<SongEntity>> =
        repository
            .observeRecentSongs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _remote = MutableStateFlow(RemoteLibraryState())
    val remote: StateFlow<RemoteLibraryState> = _remote.asStateFlow()

    init {
        viewModelScope.launch {
            userPreferences.sessionFlow
                .map { it.isLoggedIn }
                .distinctUntilChanged()
                .collect { loggedIn ->
                    if (loggedIn) syncYouTubeLibrary()
                    else _remote.value = RemoteLibraryState()
                }
        }
    }

    fun syncYouTubeLibrary() {
        if (YouTube.cookie.isNullOrBlank()) return
        viewModelScope.launch {
            _remote.update { it.copy(isSyncing = true) }
            val playlists = YouTube.library("FEmusic_liked_playlists").getOrNull()?.items.orEmpty()
                .filterIsInstance<PlaylistItem>()
            val albums = YouTube.library("FEmusic_liked_albums").getOrNull()?.items.orEmpty()
                .filterIsInstance<AlbumItem>()
            val artists = YouTube.library("FEmusic_library_corpus_track_artists").getOrNull()?.items.orEmpty()
                .filterIsInstance<ArtistItem>()
            val liked = YouTube.playlist("LM").getOrNull()?.songs.orEmpty()

            _remote.value =
                RemoteLibraryState(
                    playlists = playlists,
                    likedSongs = liked,
                    albums = albums,
                    artists = artists,
                    isSyncing = false,
                )
        }
    }

    fun createPlaylist(name: String, firstSong: SongItem? = null) {
        viewModelScope.launch { repository.createPlaylist(name, firstSong) }
    }

    fun addSongToPlaylist(playlistId: String, song: SongItem) {
        viewModelScope.launch { repository.addSongToPlaylist(playlistId, song) }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch { repository.renamePlaylist(playlistId, newName) }
    }

    fun toggleLike(song: SongItem) {
        viewModelScope.launch { repository.toggleLike(song) }
    }

    fun toggleDownload(song: SongItem) {
        downloadRepository.toggleDownload(song)
    }

    fun downloadAll(songs: List<SongItem>) {
        downloadRepository.enqueueDownloads(songs)
    }

    fun removeDownload(songId: String) {
        viewModelScope.launch { downloadRepository.removeDownload(songId) }
    }
}
