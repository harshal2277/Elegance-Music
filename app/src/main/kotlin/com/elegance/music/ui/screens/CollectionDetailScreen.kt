package com.elegance.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadStatus
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.SectionHeader
import com.elegance.music.ui.components.ShimmerBox
import com.elegance.music.ui.components.SongListRow
import com.elegance.music.ui.components.TrackListSkeleton
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale
import com.elegance.music.ui.viewmodels.CollectionUiState

@Composable
fun CollectionDetailScreen(
    state: CollectionUiState,
    currentSongId: String?,
    downloadStates: Map<String, DownloadProgress> = emptyMap(),
    onBack: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onPlayQueue: (List<SongItem>, Int) -> Unit,
    onPlayNext: (SongItem) -> Unit,
    onAddToPlaylist: (SongItem) -> Unit,
    onToggleDownload: ((SongItem) -> Unit)? = null,
    onDownloadAll: ((List<SongItem>) -> Unit)? = null,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.15f)

    when (state) {
        is CollectionUiState.Loading -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(top = 6.dp, bottom = bottomClearance),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = mono.inkPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                ShimmerBox(modifier = Modifier.size(148.dp * scale), cornerRadius = 14.dp)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.5f).height(18.dp), cornerRadius = 6.dp)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.32f).height(12.dp), cornerRadius = 6.dp)
                Spacer(Modifier.height(4.dp))
                TrackListSkeleton(rowCount = 5)
            }
        }
        is CollectionUiState.Error -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.6.dp, mono.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Couldn't load",
                            style = MaterialTheme.typography.titleMedium,
                            color = mono.inkPrimary,
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonochromePillButton("Back", filled = onRetry == null, onClick = onBack)
                            if (onRetry != null) {
                                MonochromePillButton("Retry", filled = true, onClick = onRetry)
                            }
                        }
                    }
                }
            }
        }
        is CollectionUiState.PlaylistLoaded -> {
            val songs = state.page.songs
            CollectionSongsView(
                title = state.page.playlist.title,
                subtitle = state.page.playlist.author?.name ?: state.page.playlist.songCountText ?: "Playlist",
                artwork = state.page.playlist.thumbnail,
                songs = songs,
                currentSongId = currentSongId,
                downloadStates = downloadStates,
                onBack = onBack,
                onPlayQueue = onPlayQueue,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleDownload = onToggleDownload,
                onDownloadAll = onDownloadAll,
            )
        }
        is CollectionUiState.AlbumLoaded -> {
            CollectionSongsView(
                title = state.page.album.title,
                subtitle = state.page.album.artists?.joinToString(", ") { it.name } ?: "Album",
                artwork = state.page.album.thumbnail,
                songs = state.page.songs,
                currentSongId = currentSongId,
                downloadStates = downloadStates,
                onBack = onBack,
                onPlayQueue = onPlayQueue,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleDownload = onToggleDownload,
                onDownloadAll = onDownloadAll,
            )
        }
        is CollectionUiState.ArtistLoaded -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = mono.inkPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val artistSize = 120.dp * scale
                        MonochromeArtwork(state.page.artist.thumbnail, state.page.artist.title, size = artistSize, cornerRadius = artistSize / 2)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = state.page.artist.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = mono.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        state.page.description?.takeIf { it.isNotBlank() }?.let { desc ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                state.page.sections.forEach { sec ->
                    item { SectionHeader(sec.title) }
                    val songs = sec.items.filterIsInstance<SongItem>()
                    itemsIndexed(sec.items, key = { idx, item -> "${sec.title}_${idx}_${item.id}" }) { _, item ->
                        when (item) {
                            is SongItem -> SongListRow(
                                song = item,
                                isPlaying = item.id == currentSongId,
                                downloadProgress = downloadStates[item.id],
                                onClick = { onPlayQueue(songs, songs.indexOf(item).coerceAtLeast(0)) },
                                onPlayNext = { onPlayNext(item) },
                                onAddToPlaylist = { onAddToPlaylist(item) },
                                onToggleDownload = onToggleDownload?.let { cb -> { cb(item) } },
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            is AlbumItem -> CollectionRow(item.title, "Album", item.thumbnail) { onOpenAlbum(item.browseId) }
                            is PlaylistItem -> CollectionRow(item.title, "Playlist", item.thumbnail) { onOpenPlaylist(item.id) }
                            is ArtistItem -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionSongsView(
    title: String,
    subtitle: String,
    artwork: String?,
    songs: List<SongItem>,
    currentSongId: String?,
    downloadStates: Map<String, DownloadProgress>,
    onBack: () -> Unit,
    onPlayQueue: (List<SongItem>, Int) -> Unit,
    onPlayNext: (SongItem) -> Unit,
    onAddToPlaylist: (SongItem) -> Unit,
    onToggleDownload: ((SongItem) -> Unit)?,
    onDownloadAll: ((List<SongItem>) -> Unit)?,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.15f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            IconButton(onClick = onBack, modifier = Modifier.padding(horizontal = 8.dp).size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = mono.inkPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MonochromeArtwork(artwork, title, size = 148.dp * scale, cornerRadius = 14.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = mono.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonochromePillButton("Play All", filled = true) {
                        if (songs.isNotEmpty()) onPlayQueue(songs, 0)
                    }
                    MonochromePillButton("Shuffle", filled = false) {
                        if (songs.isNotEmpty()) onPlayQueue(songs.shuffled(), 0)
                    }
                    if (onDownloadAll != null && songs.isNotEmpty()) {
                        val allDownloaded = songs.all { downloadStates[it.id]?.status == DownloadStatus.DOWNLOADED }
                        val anyDownloading = songs.any { downloadStates[it.id]?.status == DownloadStatus.DOWNLOADING }
                        val downloadLabel =
                            when {
                                allDownloaded -> "Downloaded"
                                anyDownloading -> "Downloading…"
                                else -> "Download All"
                            }
                        MonochromePillButton(downloadLabel, filled = false) {
                            onDownloadAll(songs)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        itemsIndexed(songs, key = { idx, s -> "col_${idx}_${s.id}" }) { idx, song ->
            SongListRow(
                song = song,
                isPlaying = song.id == currentSongId,
                downloadProgress = downloadStates[song.id],
                onClick = { onPlayQueue(songs, idx) },
                onPlayNext = { onPlayNext(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                onToggleDownload = onToggleDownload?.let { cb -> { cb(song) } },
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun CollectionRow(
    title: String,
    subtitle: String,
    thumbnail: String?,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onClick,
            color = mono.surfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.6.dp, mono.hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MonochromeArtwork(thumbnail, title, size = 40.dp, cornerRadius = 8.dp)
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
                    )
                }
            }
        }
    }
}
