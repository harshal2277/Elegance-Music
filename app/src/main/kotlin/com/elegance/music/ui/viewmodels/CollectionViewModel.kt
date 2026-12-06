package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.pages.AlbumPage
import com.elegance.innertube.pages.ArtistPage
import com.elegance.innertube.pages.PlaylistPage
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CollectionUiState {
    data object Loading : CollectionUiState
    data class PlaylistLoaded(val page: PlaylistPage) : CollectionUiState
    data class AlbumLoaded(val page: AlbumPage) : CollectionUiState
    data class ArtistLoaded(val page: ArtistPage) : CollectionUiState
    data class Error(val message: String) : CollectionUiState
}

@HiltViewModel
class CollectionViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    private val _state = MutableStateFlow<CollectionUiState>(CollectionUiState.Loading)
    val state: StateFlow<CollectionUiState> = _state.asStateFlow()

    fun loadPlaylist(playlistId: String) {
        viewModelScope.launch {
            _state.value = CollectionUiState.Loading
            YouTube.playlist(playlistId)
                .onSuccess { page ->
                    val allSongs = page.songs.toMutableList()
                    var cont = page.songsContinuation
                    var guard = 0
                    while (cont != null && guard < 5) {
                        guard++
                        val next = YouTube.playlistContinuation(cont).getOrNull() ?: break
                        allSongs += next.first
                        cont = next.second
                    }
                    _state.value = CollectionUiState.PlaylistLoaded(page.copy(songs = allSongs))
                }
                .onFailure { err ->
                    _state.value = CollectionUiState.Error(err.message ?: "Failed to load playlist")
                }
        }
    }

    fun loadAlbum(browseId: String) {
        viewModelScope.launch {
            _state.value = CollectionUiState.Loading
            YouTube.album(browseId)
                .onSuccess { _state.value = CollectionUiState.AlbumLoaded(it) }
                .onFailure { _state.value = CollectionUiState.Error(it.message ?: "Failed to load album") }
        }
    }

    fun loadArtist(browseId: String) {
        viewModelScope.launch {
            _state.value = CollectionUiState.Loading
            YouTube.artist(browseId)
                .onSuccess { _state.value = CollectionUiState.ArtistLoaded(it) }
                .onFailure { _state.value = CollectionUiState.Error(it.message ?: "Failed to load artist") }
        }
    }

    fun toggleDownload(song: SongItem) {
        downloadRepository.toggleDownload(song)
    }

    fun downloadAll(songs: List<SongItem>) {
        downloadRepository.enqueueDownloads(songs)
    }
}
