@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import com.elegance.music.data.remote.LyricsDocument
import com.elegance.music.data.repository.MusicRepository
import com.elegance.music.playback.PlaybackController
import com.elegance.music.playback.PlaybackUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PlayerViewModel @Inject constructor(
    val playbackController: PlaybackController,
    private val repository: MusicRepository,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    val isCurrentLiked: StateFlow<Boolean> =
        playbackState
            .map { it.currentSong?.id }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id == null) flowOf(false)
                else repository.observeSong(id).map { it?.liked == true }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _lyrics = MutableStateFlow<LyricsDocument?>(null)
    val lyrics: StateFlow<LyricsDocument?> = _lyrics.asStateFlow()

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    private var loadedLyricsForId: String? = null

    init {
        viewModelScope.launch {
            playbackState
                .map { it.currentSong }
                .distinctUntilChanged { old, new -> old?.id == new?.id }
                .collect { song ->
                    if (song == null) {
                        _lyrics.value = null
                        loadedLyricsForId = null
                    } else if (loadedLyricsForId != song.id) {
                        loadLyrics(song)
                    }
                }
        }
    }

    fun loadLyrics(song: SongItem) {
        loadedLyricsForId = song.id
        viewModelScope.launch {
            _lyricsLoading.value = true
            _lyrics.value = repository.getOrFetchLyrics(song)
            _lyricsLoading.value = false
        }
    }

    fun toggleCurrentLike() {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch { repository.toggleLike(song) }
    }

    fun toggleDownload(song: SongItem) {
        downloadRepository.toggleDownload(song)
    }
}
