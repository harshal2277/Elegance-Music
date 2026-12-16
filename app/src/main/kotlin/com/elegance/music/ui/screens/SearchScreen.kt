package com.elegance.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.Artist
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.YTItem
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.ui.components.ArtistPickerDialog
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.SectionHeader
import com.elegance.music.ui.components.SongListRow
import com.elegance.music.ui.components.TrackListSkeleton
import com.elegance.music.ui.components.navigableArtists
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.components.triggerArtistNavigation
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.viewmodels.SearchTab
import com.elegance.music.ui.viewmodels.SearchUiState

@Composable
fun SearchScreen(
    state: SearchUiState,
    history: List<String>,
    currentSongId: String?,
    downloadStates: Map<String, DownloadProgress> = emptyMap(),
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectTab: (SearchTab) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlaySong: (SongItem) -> Unit,
    onPlayNext: (SongItem) -> Unit,
    onAddToPlaylist: (SongItem) -> Unit,
    onToggleDownload: ((SongItem) -> Unit)? = null,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = "Search",
                style = MaterialTheme.typography.displaySmall,
                color = mono.inkPrimary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = CircleShape,
                color = mono.surfaceElevated,
                border = BorderStroke(0.6.dp, mono.hairline),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = mono.inkSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.query.isEmpty()) {
                            Text(
                                text = "Songs, artists, albums, playlists",
                                style = MaterialTheme.typography.bodyLarge,
                                color = mono.inkMuted,
                            )
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = mono.inkPrimary),
                            cursorBrush = SolidColor(mono.inkPrimary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(state.query) }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (state.query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = mono.inkSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        if (state.summarySections.isNotEmpty() || state.filteredItems.isNotEmpty() || state.isSearching) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(SearchTab.entries) { tab ->
                        MonochromePillButton(
                            text = tab.label,
                            filled = state.activeTab == tab,
                            onClick = { onSelectTab(tab) },
                        )
                    }
                }
            }
        }

        when {
            state.isSearching -> {
                item {
                    TrackListSkeleton(rowCount = 6, modifier = Modifier.padding(top = 4.dp))
                }
            }

            state.summarySections.isNotEmpty() -> {
                state.summarySections.forEach { section ->
                    item(key = "header_${section.title}") {
                        SectionHeader(title = section.title)
                    }
                    items(section.items, key = { "${section.title}_${it.id}" }) { item ->
                        SearchResultRow(
                            item = item,
                            currentSongId = currentSongId,
                            downloadStates = downloadStates,
                            onPlaySong = onPlaySong,
                            onPlayNext = onPlayNext,
                            onAddToPlaylist = onAddToPlaylist,
                            onToggleDownload = onToggleDownload,
                            onOpenAlbum = onOpenAlbum,
                            onOpenPlaylist = onOpenPlaylist,
                            onOpenArtist = onOpenArtist,
                        )
                    }
                }
            }

            state.filteredItems.isNotEmpty() -> {
                items(state.filteredItems, key = { "f_${it.id}" }) { item ->
                    SearchResultRow(
                        item = item,
                        currentSongId = currentSongId,
                        downloadStates = downloadStates,
                        onPlaySong = onPlaySong,
                        onPlayNext = onPlayNext,
                        onAddToPlaylist = onAddToPlaylist,
                        onToggleDownload = onToggleDownload,
                        onOpenAlbum = onOpenAlbum,
                        onOpenPlaylist = onOpenPlaylist,
                        onOpenArtist = onOpenArtist,
                    )
                }
            }

            state.error != null -> {
                val errorMsg = state.error
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (state.query.isNotBlank()) {
                            MonochromePillButton(text = "Retry", filled = true) {
                                onSubmitSearch(state.query)
                            }
                        }
                    }
                }
            }

            state.query.isNotBlank() && (state.suggestions.isNotEmpty() || state.suggestedItems.isNotEmpty()) -> {
                items(state.suggestedItems, key = { "sug_${it.id}" }) { item ->
                    SearchResultRow(
                        item = item,
                        currentSongId = currentSongId,
                        downloadStates = downloadStates,
                        onPlaySong = onPlaySong,
                        onPlayNext = onPlayNext,
                        onAddToPlaylist = onAddToPlaylist,
                        onToggleDownload = onToggleDownload,
                        onOpenAlbum = onOpenAlbum,
                        onOpenPlaylist = onOpenPlaylist,
                        onOpenArtist = onOpenArtist,
                    )
                }
                items(state.suggestions, key = { "q_$it" }) { suggestion ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSubmitSearch(suggestion) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = mono.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyLarge,
                            color = mono.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.NorthWest,
                            contentDescription = null,
                            tint = mono.inkMuted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            history.isNotEmpty() -> {
                item {
                    SectionHeader(
                        title = "Recent",
                        actionLabel = "Clear",
                        onAction = onClearHistory,
                    )
                }
                items(history, key = { "hist_$it" }) { q ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSubmitSearch(q) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = mono.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = q,
                            style = MaterialTheme.typography.bodyLarge,
                            color = mono.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDeleteHistory(q) }, modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete",
                                tint = mono.inkMuted,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: YTItem,
    currentSongId: String?,
    downloadStates: Map<String, DownloadProgress>,
    onPlaySong: (SongItem) -> Unit,
    onPlayNext: (SongItem) -> Unit,
    onAddToPlaylist: (SongItem) -> Unit,
    onToggleDownload: ((SongItem) -> Unit)?,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    when (item) {
        is SongItem ->
            SongListRow(
                song = item,
                isPlaying = item.id == currentSongId,
                downloadProgress = downloadStates[item.id],
                onClick = { onPlaySong(item) },
                onPlayNext = { onPlayNext(item) },
                onAddToPlaylist = { onAddToPlaylist(item) },
                onToggleDownload = onToggleDownload?.let { cb -> { cb(item) } },
                onOpenArtist = onOpenArtist,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

        is AlbumItem ->
            CollectionSearchRow(
                title = item.title,
                subtitle = "Album · ${item.artists?.joinToString(", ") { it.name }.orEmpty()}".trimEnd(' ', '·'),
                thumbnail = item.thumbnail,
                isArtist = false,
                artists = item.artists.orEmpty(),
                onOpenArtist = onOpenArtist,
                onClick = { onOpenAlbum(item.browseId) },
            )

        is PlaylistItem ->
            CollectionSearchRow(
                title = item.title,
                subtitle = "Playlist · ${item.author?.name.orEmpty()}".trimEnd(' ', '·'),
                thumbnail = item.thumbnail,
                isArtist = false,
                artists = listOfNotNull(item.author),
                onOpenArtist = onOpenArtist,
                onClick = { onOpenPlaylist(item.id) },
            )

        is ArtistItem ->
            CollectionSearchRow(
                title = item.title,
                subtitle = "Artist",
                thumbnail = item.thumbnail,
                isArtist = true,
                onClick = { onOpenArtist(item.id) },
            )
    }
}

@Composable
private fun CollectionSearchRow(
    title: String,
    subtitle: String,
    thumbnail: String?,
    isArtist: Boolean,
    artists: List<Artist> = emptyList(),
    onOpenArtist: ((String) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val validArtists = remember(artists) { navigableArtists(artists) }
    var showArtistPicker by remember { mutableStateOf(false) }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonochromeArtwork(
            url = thumbnail,
            contentDescription = title,
            size = 40.dp,
            cornerRadius = if (isArtist) 20.dp else 8.dp,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = mono.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = mono.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    if (onOpenArtist != null && validArtists.isNotEmpty() && !isArtist) {
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable {
                                triggerArtistNavigation(
                                    artists = validArtists,
                                    onOpenArtist = onOpenArtist,
                                    onShowPicker = { showArtistPicker = true },
                                )
                            }
                    } else {
                        Modifier
                    },
            )
        }
    }

    if (showArtistPicker && onOpenArtist != null) {
        ArtistPickerDialog(
            artists = validArtists,
            onDismiss = { showArtistPicker = false },
            onSelectArtist = onOpenArtist,
        )
    }
}
