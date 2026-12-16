package com.elegance.music.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.pages.AlbumPage
import com.elegance.innertube.pages.ArtistPage
import com.elegance.innertube.pages.PlaylistPage
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CollectionUiState {
    data object Loading : CollectionUiState
    data class PlaylistLoaded(val page: PlaylistPage) : CollectionUiState
    data class AlbumLoaded(val page: AlbumPage) : CollectionUiState
    data class ArtistLoaded(
        val page: ArtistPage,
        val expandingSectionTitle: String? = null,
    ) : CollectionUiState
    data class Error(val message: String) : CollectionUiState
}

@HiltViewModel
class CollectionViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    val downloadStates: StateFlow<Map<String, DownloadProgress>> = downloadRepository.downloadStates

    private val _state = MutableStateFlow<CollectionUiState>(CollectionUiState.Loading)
    val state: StateFlow<CollectionUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var expandJob: Job? = null

    private suspend fun ensureVisitorData() {
        if (YouTube.visitorData.isNullOrBlank()) {
            YouTube.refreshVisitorData().onFailure { err ->
                if (err is CancellationException) throw err
            }
        }
    }

    fun loadPlaylist(playlistId: String) {
        loadJob?.cancel()
        expandJob?.cancel()
        loadJob =
            viewModelScope.launch {
                _state.value = CollectionUiState.Loading
                ensureVisitorData()
                YouTube.playlist(playlistId)
                    .onSuccess { page ->
                        val allSongs = page.songs.toMutableList()
                        var cont = page.songsContinuation
                        var guard = 0
                        while (cont != null && guard < 5) {
                            guard++
                            val nextResult = YouTube.playlistContinuation(cont)
                            nextResult.exceptionOrNull()?.let { err ->
                                if (err is CancellationException) throw err
                            }
                            val next = nextResult.getOrNull() ?: break
                            allSongs += next.first
                            cont = next.second
                        }
                        _state.value = CollectionUiState.PlaylistLoaded(page.copy(songs = allSongs))
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        _state.value = CollectionUiState.Error(err.message ?: "Failed to load playlist")
                    }
            }
    }

    fun loadAlbum(browseId: String) {
        loadJob?.cancel()
        expandJob?.cancel()
        loadJob =
            viewModelScope.launch {
                _state.value = CollectionUiState.Loading
                ensureVisitorData()
                YouTube.album(browseId)
                    .onSuccess { _state.value = CollectionUiState.AlbumLoaded(it) }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        _state.value = CollectionUiState.Error(err.message ?: "Failed to load album")
                    }
            }
    }

    /**
     * Loads an artist profile from either a direct YouTube `browseId` (e.g. `UC...`)
     * or a `"name:<Artist Name>"` fallback when a track lacked a channel `browseId`.
     */
    fun loadArtist(browseId: String) {
        loadJob?.cancel()
        expandJob?.cancel()
        loadJob =
            viewModelScope.launch {
                _state.value = CollectionUiState.Loading
                val arg = browseId.trim()
                if (arg.isEmpty()) {
                    _state.value = CollectionUiState.Error("Artist unavailable")
                    return@launch
                }
                ensureVisitorData()

                if (arg.startsWith("name:", ignoreCase = true)) {
                    val artistName = arg.substringAfter(":").trim()
                    if (artistName.isEmpty()) {
                        _state.value = CollectionUiState.Error("Artist unavailable")
                        return@launch
                    }
                    val resolvedId = resolveArtistBrowseIdByName(artistName)
                    if (resolvedId.isNullOrBlank()) {
                        _state.value = CollectionUiState.Error("Couldn't find artist \"$artistName\"")
                        return@launch
                    }
                    YouTube.artist(resolvedId)
                        .onSuccess { _state.value = CollectionUiState.ArtistLoaded(it) }
                        .onFailure { err ->
                            if (err is CancellationException) throw err
                            _state.value = CollectionUiState.Error(err.message ?: "Failed to load artist")
                        }
                    return@launch
                }

                val directResult = YouTube.artist(arg)
                directResult.onSuccess {
                    _state.value = CollectionUiState.ArtistLoaded(it)
                    return@launch
                }
                val directErr = directResult.exceptionOrNull()
                if (directErr is CancellationException) throw directErr

                if (!arg.startsWith("UC") || arg.contains(' ')) {
                    val resolvedId = resolveArtistBrowseIdByName(arg)
                    if (!resolvedId.isNullOrBlank()) {
                        YouTube.artist(resolvedId)
                            .onSuccess { _state.value = CollectionUiState.ArtistLoaded(it) }
                            .onFailure { err ->
                                if (err is CancellationException) throw err
                                _state.value = CollectionUiState.Error(err.message ?: "Failed to load artist")
                            }
                        return@launch
                    }
                }
                _state.value = CollectionUiState.Error(directErr?.message ?: "Failed to load artist")
            }
    }

    fun expandArtistSection(section: ArtistPage.ArtistSection) {
        val endpoint = section.moreEndpoint ?: return
        val current = _state.value as? CollectionUiState.ArtistLoaded ?: return
        if (current.expandingSectionTitle != null) return

        expandJob?.cancel()
        expandJob =
            viewModelScope.launch {
                _state.value = current.copy(expandingSectionTitle = section.title)
                val result =
                    if (endpoint.isPlaylistEndpoint || endpoint.browseId.startsWith("VL")) {
                        YouTube.playlist(endpoint.browseId).map { it.songs }
                    } else {
                        YouTube.browseItems(endpoint.browseId, endpoint.params)
                    }
                result
                    .onSuccess { fetched ->
                        val latestState = _state.value as? CollectionUiState.ArtistLoaded ?: return@onSuccess
                        if (latestState.page.artist.id != current.page.artist.id) return@onSuccess
                        val merged =
                            if (fetched.isNotEmpty()) {
                                (section.items + fetched).distinctBy { it.id }
                            } else {
                                section.items
                            }
                        val updatedSections =
                            latestState.page.sections.map { sec ->
                                if (sec.title == section.title && sec.kind == section.kind) {
                                    sec.copy(items = merged, moreEndpoint = null)
                                } else {
                                    sec
                                }
                            }
                        _state.value =
                            latestState.copy(
                                page = latestState.page.copy(sections = updatedSections),
                                expandingSectionTitle = null,
                            )
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        val latestState = _state.value as? CollectionUiState.ArtistLoaded ?: return@onFailure
                        if (latestState.page.artist.id == current.page.artist.id) {
                            _state.value = latestState.copy(expandingSectionTitle = null)
                        }
                    }
            }
    }

    private suspend fun resolveArtistBrowseIdByName(rawName: String): String? {
        val clean = rawName.trim()
        if (clean.isEmpty()) return null
        val primary =
            clean.split(Regex("\\s*(?:,|&|feat\\.?|ft\\.?|\\bx\\b)\\s*", RegexOption.IGNORE_CASE))
                .firstOrNull()?.trim().orEmpty()
        val candidates = listOf(clean, primary).filter { it.isNotEmpty() }.distinct()

        for (query in candidates) {
            val artistSearch = YouTube.search(query, YouTube.SearchFilter.ARTIST)
            artistSearch.exceptionOrNull()?.let { err ->
                if (err is CancellationException) throw err
            }
            val artists = artistSearch.getOrNull()?.items?.filterIsInstance<ArtistItem>().orEmpty()
            val matched =
                artists.firstOrNull { it.title.equals(query, ignoreCase = true) }
                    ?: artists.firstOrNull()
            if (matched != null && matched.id.isNotBlank()) {
                return matched.id
            }

            val summarySearch = YouTube.searchSummary(query)
            summarySearch.exceptionOrNull()?.let { err ->
                if (err is CancellationException) throw err
            }
            val summaryItems = summarySearch.getOrNull()?.summaries.orEmpty().flatMap { it.items }
            val summaryArtists = summaryItems.filterIsInstance<ArtistItem>()
            val matchedSummaryArtist =
                summaryArtists.firstOrNull { it.title.equals(query, ignoreCase = true) }
                    ?: summaryArtists.firstOrNull()
            if (matchedSummaryArtist != null && matchedSummaryArtist.id.isNotBlank()) {
                return matchedSummaryArtist.id
            }

            val embeddedArtistId =
                summaryItems.firstNotNullOfOrNull { item ->
                    val list =
                        when (item) {
                            is SongItem -> item.artists
                            is AlbumItem -> item.artists.orEmpty()
                            else -> emptyList()
                        }
                    list.firstOrNull { !it.id.isNullOrBlank() && it.name.equals(query, ignoreCase = true) }?.id
                        ?: list.firstOrNull { !it.id.isNullOrBlank() }?.id
                }
            if (!embeddedArtistId.isNullOrBlank()) {
                return embeddedArtistId
            }
        }
        return null
    }

    fun toggleDownload(song: SongItem) {
        downloadRepository.toggleDownload(song)
    }

    fun downloadAll(songs: List<SongItem>) {
        downloadRepository.enqueueDownloads(songs)
    }
}
