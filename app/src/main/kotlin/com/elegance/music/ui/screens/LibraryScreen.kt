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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.PlaylistWithSongs
import com.elegance.music.data.db.SongEntity
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadStatus
import com.elegance.music.ui.components.CircularHeaderIconButton
import com.elegance.music.ui.components.CreatePlaylistDialog
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.SongListRow
import com.elegance.music.ui.components.formatAudioFormatBadge
import com.elegance.music.ui.components.formatFileSize
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.viewmodels.RemoteLibraryState

@Composable
fun LibraryScreen(
    likedSongs: List<SongEntity>,
    recentSongs: List<SongEntity>,
    localPlaylists: List<PlaylistWithSongs>,
    downloadedSongs: List<SongEntity> = emptyList(),
    downloadStates: Map<String, DownloadProgress> = emptyMap(),
    remote: RemoteLibraryState,
    isLoggedIn: Boolean,
    currentSongId: String?,
    initialTab: Int = 0,
    onSyncYouTube: () -> Unit,
    onPlayQueue: (List<SongItem>, Int) -> Unit,
    onToggleLike: (SongItem) -> Unit,
    onToggleDownload: (SongItem) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {},
    onDownloadAll: (List<SongItem>) -> Unit = {},
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenRemotePlaylist: (String) -> Unit,
    onOpenRemoteAlbum: (String) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    val tabs = listOf("Liked", "Recent", "Playlists", "Downloads", "YouTube")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        when (tab) {
                            2 -> "Playlists"
                            3 -> "Downloads"
                            else -> "Library"
                        },
                    style = MaterialTheme.typography.displaySmall,
                    color = mono.inkPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (tab == 2) {
                        MonochromePillButton(
                            text = "+ New",
                            filled = true,
                            onClick = { showCreatePlaylist = true },
                        )
                    } else if (isLoggedIn) {
                        if (remote.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(horizontal = 6.dp).size(18.dp),
                                strokeWidth = 1.8.dp,
                                color = mono.inkPrimary,
                            )
                        } else {
                            CircularHeaderIconButton(
                                icon = Icons.Rounded.Sync,
                                contentDescription = "Sync YouTube",
                                onClick = onSyncYouTube,
                            )
                        }
                    }
                    CircularHeaderIconButton(
                        icon = Icons.Rounded.AccountCircle,
                        contentDescription = if (isLoggedIn) "Account" else "Sign In",
                        highlighted = isLoggedIn,
                        onClick = onOpenLogin,
                    )
                    CircularHeaderIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                    )
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(tabs) { idx, label ->
                    MonochromePillButton(
                        text = label,
                        filled = tab == idx,
                        onClick = { tab = idx },
                    )
                }
            }
        }

        when (tab) {
            0 -> {
                if (likedSongs.isEmpty() && remote.likedSongs.isEmpty()) {
                    item { EmptyPlaceholder("No liked tracks yet") }
                } else {
                    val combined =
                        (likedSongs.map { it.toSongItem() } + remote.likedSongs).distinctBy { it.id }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${combined.size} liked tracks",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                            )
                            MonochromePillButton(
                                text = "Download All",
                                filled = false,
                                onClick = { onDownloadAll(combined) },
                            )
                        }
                    }
                    itemsIndexed(combined, key = { _, s -> "like_${s.id}" }) { idx, song ->
                        SongListRow(
                            song = song,
                            isPlaying = song.id == currentSongId,
                            isLiked = true,
                            downloadProgress = downloadStates[song.id],
                            onClick = { onPlayQueue(combined, idx) },
                            onToggleLike = { onToggleLike(song) },
                            onToggleDownload = { onToggleDownload(song) },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }

            1 -> {
                if (recentSongs.isEmpty()) {
                    item { EmptyPlaceholder("Your listening history will appear here") }
                } else {
                    val songs = recentSongs.map { it.toSongItem() }
                    itemsIndexed(songs, key = { _, s -> "rec_${s.id}" }) { idx, song ->
                        SongListRow(
                            song = song,
                            isPlaying = song.id == currentSongId,
                            isLiked = recentSongs[idx].liked,
                            downloadProgress = downloadStates[song.id],
                            onClick = { onPlayQueue(songs, idx) },
                            onToggleLike = { onToggleLike(song) },
                            onToggleDownload = { onToggleDownload(song) },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }

            2 -> {
                if (localPlaylists.isEmpty() && remote.playlists.isEmpty()) {
                    item { EmptyPlaceholder("Create a playlist or sign in to sync YouTube playlists") }
                }
                items(localPlaylists, key = { it.playlist.id }) { entry ->
                    val list = entry.songs.map { it.toSongItem() }
                    LibraryCollectionCard(
                        title = entry.playlist.name,
                        subtitle = "${entry.songs.size} tracks",
                        badgeText = "Local",
                        thumbnailUrl = entry.songs.firstOrNull()?.thumbnailUrl ?: entry.playlist.thumbnailUrl,
                        onClick = {
                            if (list.isNotEmpty()) onPlayQueue(list, 0)
                        },
                        onQuickPlay = if (list.isNotEmpty()) ({ onPlayQueue(list, 0) }) else null,
                        onDelete = { onDeletePlaylist(entry.playlist.id) },
                    )
                }
                items(remote.playlists, key = { "ytp_${it.id}" }) { yt ->
                    LibraryCollectionCard(
                        title = yt.title,
                        subtitle = yt.songCountText ?: "YouTube Playlist",
                        badgeText = "YouTube",
                        thumbnailUrl = yt.thumbnail,
                        onClick = { onOpenRemotePlaylist(yt.id) },
                    )
                }
            }

            3 -> {
                if (downloadedSongs.isEmpty()) {
                    item {
                        EmptyPlaceholder("No offline downloads yet.\nTap the download icon on any song to save it.")
                    }
                } else {
                    val songs = downloadedSongs.map { it.toSongItem() }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${downloadedSongs.size} audio-only tracks",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                            )
                            MonochromePillButton(
                                text = "Play All",
                                filled = true,
                                onClick = { onPlayQueue(songs, 0) },
                            )
                        }
                    }
                    itemsIndexed(songs, key = { _, s -> "dl_${s.id}" }) { idx, song ->
                        val entity = downloadedSongs[idx]
                        val audioBadge =
                            listOf(
                                formatAudioFormatBadge(entity.audioMimeType),
                                formatFileSize(entity.fileSizeBytes),
                            ).filter { it.isNotBlank() }.joinToString(" · ")
                        SongListRow(
                            song = song,
                            isPlaying = song.id == currentSongId,
                            isLiked = entity.liked,
                            badgeText = audioBadge,
                            downloadProgress = downloadStates[song.id] ?: DownloadProgress(DownloadStatus.DOWNLOADED, 1f),
                            onClick = { onPlayQueue(songs, idx) },
                            onToggleLike = { onToggleLike(song) },
                            onToggleDownload = { onRemoveDownload(song.id) },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }

            4 -> {
                if (!isLoggedIn) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Sign in with your YouTube account to access cloud playlists, liked songs, and saved albums.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                                textAlign = TextAlign.Center,
                            )
                            MonochromePillButton(text = "Sign In to YouTube", filled = true, onClick = onOpenLogin)
                        }
                    }
                } else {
                    items(remote.albums, key = { "yta_${it.browseId}" }) { album ->
                        LibraryCollectionCard(
                            title = album.title,
                            subtitle = album.artists?.joinToString(", ") { it.name } ?: "Album",
                            badgeText = "YouTube",
                            thumbnailUrl = album.thumbnail,
                            onClick = { onOpenRemoteAlbum(album.browseId) },
                        )
                    }
                    items(remote.playlists, key = { "ytr_${it.id}" }) { yt ->
                        LibraryCollectionCard(
                            title = yt.title,
                            subtitle = yt.songCountText ?: "YouTube Playlist",
                            badgeText = "YouTube",
                            thumbnailUrl = yt.thumbnail,
                            onClick = { onOpenRemotePlaylist(yt.id) },
                        )
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            hasCurrentSong = false,
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name, _ ->
                onCreatePlaylist(name)
                showCreatePlaylist = false
            },
        )
    }
}

@Composable
private fun LibraryCollectionCard(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onQuickPlay: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(13.dp),
        color = mono.surfaceElevated,
        border = BorderStroke(0.6.dp, mono.hairline),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonochromeArtwork(
                url = thumbnailUrl,
                contentDescription = title,
                size = 48.dp,
                cornerRadius = 10.dp,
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
                )
                if (!badgeText.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Surface(
                        shape = CircleShape,
                        color = mono.surface,
                        border = BorderStroke(0.5.dp, mono.hairline),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = mono.inkSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (onQuickPlay != null) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onQuickPlay),
                    shape = CircleShape,
                    color = mono.accentBg,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play all",
                            tint = mono.accentFg,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = mono.inkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPlaceholder(message: String) {
    val mono = LocalMonochrome.current
    Box(
        modifier = Modifier.fillMaxWidth().height(160.dp).padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = mono.inkSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
