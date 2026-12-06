package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.BrowseEndpoint
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.pages.HomePage
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import com.elegance.music.data.preferences.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val chips: List<HomePage.Chip> = emptyList(),
    val selectedChipTitle: String? = null,
    val sections: List<HomePage.Section> = emptyList(),
    val youtubePlaylists: List<PlaylistItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            userPreferences.sessionFlow
                .map { it.isLoggedIn }
                .distinctUntilChanged()
                .collect { loggedIn ->
                    if (loggedIn) {
                        loadYouTubePlaylists()
                        refresh()
                    } else {
                        _state.update { it.copy(youtubePlaylists = emptyList()) }
                    }
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            if (YouTube.visitorData.isNullOrBlank()) {
                YouTube.refreshVisitorData()
            }
            YouTube.home()
                .onSuccess { page ->
                    _state.update {
                        it.copy(
                            chips = page.chips.orEmpty(),
                            selectedChipTitle = null,
                            sections = page.sections,
                            isLoading = false,
                            error = null,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = err.message ?: "Unable to load Home feed",
                        )
                    }
                }
        }
    }

    fun selectChip(chip: HomePage.Chip) {
        val isDeselect = _state.value.selectedChipTitle == chip.title
        val endpoint: BrowseEndpoint =
            if (isDeselect) chip.deselectEndpoint ?: return
            else chip.endpoint ?: return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    selectedChipTitle = if (isDeselect) null else chip.title,
                    error = null,
                )
            }
            YouTube.home(browseId = endpoint.browseId, params = endpoint.params)
                .onSuccess { page ->
                    _state.update {
                        it.copy(
                            chips = page.chips ?: it.chips,
                            sections = page.sections,
                            isLoading = false,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = err.message ?: "Failed to filter feed",
                        )
                    }
                }
        }
    }

    fun loadYouTubePlaylists() {
        if (YouTube.cookie.isNullOrBlank()) return
        viewModelScope.launch {
            YouTube.library("FEmusic_liked_playlists").onSuccess { page ->
                _state.update {
                    it.copy(youtubePlaylists = page.items.filterIsInstance<PlaylistItem>())
                }
            }
        }
    }

    fun toggleDownload(song: SongItem) {
        downloadRepository.toggleDownload(song)
    }
}
