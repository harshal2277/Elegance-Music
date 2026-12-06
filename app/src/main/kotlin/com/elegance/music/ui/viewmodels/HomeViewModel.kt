package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.BrowseEndpoint
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.pages.HomePage
import com.elegance.music.data.db.CategoryListenStat
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.floor
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryShare(
    val name: String,
    val percent: Int,
    val listenedMinutes: Int,
    val fromSelectionOnly: Boolean,
)

data class HomeUiState(
    val chips: List<HomePage.Chip> = emptyList(),
    val selectedChipTitle: String? = null,
    val sections: List<HomePage.Section> = emptyList(),
    val chartsSections: List<HomePage.Section> = emptyList(),
    val genreStarterSections: List<HomePage.Section> = emptyList(),
    val userFavorites: List<SongItem> = emptyList(),
    val categoryDistribution: List<CategoryShare> = emptyList(),
    val youtubePlaylists: List<PlaylistItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val downloadRepository: DownloadRepository,
    private val musicRepository: MusicRepository,
) : ViewModel() {

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var chartsJob: Job? = null
    private var genreStarterJob: Job? = null

    init {
        refresh()

        viewModelScope.launch {
            musicRepository.observeFavoriteSongs(limit = 20).collect { entities ->
                _state.update { it.copy(userFavorites = entities.map { entity -> entity.toSongItem() }) }
            }
        }

        viewModelScope.launch {
            combine(
                musicRepository.observeCategoryStats(),
                userPreferences.settingsFlow.map { it.preferredGenres }.distinctUntilChanged(),
            ) { stats, genres ->
                computeCategoryDistribution(stats = stats, preferredGenres = genres)
            }.collect { distribution ->
                _state.update { it.copy(categoryDistribution = distribution) }
            }
        }

        viewModelScope.launch {
            userPreferences.settingsFlow
                .map { it.preferredGenres }
                .distinctUntilChanged()
                .collect { genres ->
                    loadGenreStarterSections(genres)
                }
        }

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
            loadCharts()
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

    private fun loadCharts() {
        chartsJob?.cancel()
        chartsJob =
            viewModelScope.launch {
                if (YouTube.visitorData.isNullOrBlank()) {
                    YouTube.refreshVisitorData()
                }
                YouTube.charts().onSuccess { page ->
                    _state.update { it.copy(chartsSections = page.sections) }
                }
            }
    }

    private fun loadGenreStarterSections(genres: Set<String>) {
        genreStarterJob?.cancel()
        val topGenres = genres.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_STARTER_GENRE_SECTIONS)
        if (topGenres.isEmpty()) {
            _state.update { it.copy(genreStarterSections = emptyList()) }
            return
        }
        genreStarterJob =
            viewModelScope.launch {
                if (YouTube.visitorData.isNullOrBlank()) {
                    YouTube.refreshVisitorData()
                }
                val sections =
                    coroutineScope {
                        topGenres.map { genre ->
                            async {
                                val items =
                                    YouTube.search("$genre music", YouTube.SearchFilter.SONG)
                                        .getOrNull()
                                        ?.items
                                        ?.filterIsInstance<SongItem>()
                                        ?.take(MAX_STARTER_SONGS_PER_GENRE)
                                        .orEmpty()
                                if (items.isEmpty()) {
                                    null
                                } else {
                                    items.forEach { song ->
                                        musicRepository.rememberSongCategory(song.id, genre)
                                    }
                                    HomePage.Section(
                                        title = genre,
                                        label = "Picked For You",
                                        endpoint = null,
                                        items = items,
                                    )
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                _state.update { it.copy(genreStarterSections = sections) }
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

    companion object {
        private const val MAX_DISTRIBUTION_CATEGORIES = 6
        private const val MAX_STARTER_GENRE_SECTIONS = 3
        private const val MAX_STARTER_SONGS_PER_GENRE = 10

        fun computeCategoryDistribution(
            stats: List<CategoryListenStat>,
            preferredGenres: Set<String>,
        ): List<CategoryShare> {
            val active =
                stats
                    .filter { it.category.isNotBlank() && it.totalMs > 0L }
                    .sortedWith(compareByDescending<CategoryListenStat> { it.totalMs }.thenBy { it.category })
                    .take(MAX_DISTRIBUTION_CATEGORIES)

            if (active.isNotEmpty()) {
                val totalMs = active.sumOf { it.totalMs }.coerceAtLeast(1L)
                val rawPercents = active.map { (it.totalMs.toDouble() / totalMs.toDouble()) * 100.0 }
                val floors = rawPercents.map { floor(it).toInt() }.toMutableList()
                var remainder = (100 - floors.sum()).coerceAtLeast(0)
                val remainderOrder = rawPercents.indices.sortedByDescending { rawPercents[it] - floors[it] }
                for (index in remainderOrder) {
                    if (remainder <= 0) break
                    floors[index] += 1
                    remainder -= 1
                }
                return active.mapIndexed { idx, stat ->
                    CategoryShare(
                        name = stat.category,
                        percent = floors[idx],
                        listenedMinutes = ((stat.totalMs + 30_000L) / 60_000L).toInt(),
                        fromSelectionOnly = false,
                    )
                }
            }

            val starterGenres =
                preferredGenres
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(MAX_DISTRIBUTION_CATEGORIES)
            if (starterGenres.isEmpty()) return emptyList()

            val base = 100 / starterGenres.size
            val extra = 100 % starterGenres.size
            return starterGenres.mapIndexed { idx, genre ->
                CategoryShare(
                    name = genre,
                    percent = base + if (idx < extra) 1 else 0,
                    listenedMinutes = 0,
                    fromSelectionOnly = true,
                )
            }
        }
    }
}
