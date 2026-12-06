package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.YTItem
import com.elegance.innertube.pages.SearchSummary
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import com.elegance.music.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchTab(val label: String, val filter: YouTube.SearchFilter?) {
    ALL("All", null),
    SONGS("Songs", YouTube.SearchFilter.SONG),
    ALBUMS("Albums", YouTube.SearchFilter.ALBUM),
    ARTISTS("Artists", YouTube.SearchFilter.ARTIST),
    PLAYLISTS("Playlists", YouTube.SearchFilter.PLAYLIST),
}

data class SearchUiState(
    val query: String = "",
    val activeTab: SearchTab = SearchTab.ALL,
    val suggestions: List<String> = emptyList(),
    val suggestedItems: List<YTItem> = emptyList(),
    val summarySections: List<SearchSummary> = emptyList(),
    val filteredItems: List<YTItem> = emptyList(),
    val continuation: String? = null,
    val isSearching: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    val searchHistory: StateFlow<List<String>> =
        repository
            .observeSearchHistory()
            .map { list -> list.map { it.query } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null

    fun onQueryChanged(newQuery: String) {
        _state.update { it.copy(query = newQuery) }
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            _state.update {
                it.copy(
                    suggestions = emptyList(),
                    suggestedItems = emptyList(),
                    summarySections = emptyList(),
                    filteredItems = emptyList(),
                    error = null,
                )
            }
            return
        }
        suggestionJob =
            viewModelScope.launch {
                delay(220L)
                YouTube.searchSuggestions(newQuery.trim()).onSuccess { res ->
                    _state.update {
                        it.copy(suggestions = res.queries, suggestedItems = res.recommendedItems)
                    }
                }
            }
    }

    fun selectTab(tab: SearchTab) {
        _state.update { it.copy(activeTab = tab) }
        val q = _state.value.query.trim()
        if (q.isNotEmpty()) submitSearch(q, saveHistory = false)
    }

    fun submitSearch(rawQuery: String = _state.value.query, saveHistory: Boolean = true) {
        val q = rawQuery.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        searchJob =
            viewModelScope.launch {
                _state.update { it.copy(query = q, isSearching = true, error = null) }
                if (saveHistory) repository.addSearchQuery(q)

                val filter = _state.value.activeTab.filter
                if (filter == null) {
                    YouTube.searchSummary(q)
                        .onSuccess { page ->
                            _state.update {
                                it.copy(
                                    summarySections = page.summaries,
                                    filteredItems = emptyList(),
                                    continuation = null,
                                    isSearching = false,
                                )
                            }
                        }
                        .onFailure { err ->
                            _state.update { it.copy(isSearching = false, error = err.message) }
                        }
                } else {
                    YouTube.search(q, filter)
                        .onSuccess { res ->
                            _state.update {
                                it.copy(
                                    filteredItems = res.items,
                                    summarySections = emptyList(),
                                    continuation = res.continuation,
                                    isSearching = false,
                                )
                            }
                        }
                        .onFailure { err ->
                            _state.update { it.copy(isSearching = false, error = err.message) }
                        }
                }
            }
    }

    fun deleteHistoryQuery(query: String) {
        viewModelScope.launch { repository.removeSearchQuery(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun toggleDownload(song: SongItem) {
        downloadRepository.toggleDownload(song)
    }
}
