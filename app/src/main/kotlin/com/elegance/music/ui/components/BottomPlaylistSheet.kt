package com.elegance.music.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.elegance.innertube.models.Artist
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.PlaylistWithSongs
import com.elegance.music.data.db.SongEntity
import com.elegance.music.playback.PlaybackUiState
import com.elegance.music.ui.theme.LocalMonochrome

@Composable
fun BottomPlaylistSheet(
    playback: PlaybackUiState,
    localPlaylists: List<PlaylistWithSongs>,
    youtubePlaylists: List<PlaylistItem>,
    downloadedSongs: List<SongEntity> = emptyList(),
    initialTab: Int? = null,
    onDismiss: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPlayLocalPlaylist: (PlaylistWithSongs) -> Unit,
    onOpenRemotePlaylist: (String) -> Unit,
    onCreatePlaylist: (String, SongItem?) -> Unit,
    onAddCurrentSongToPlaylist: (String) -> Unit,
    onPlayDownloadedQueue: (List<SongItem>, Int) -> Unit = { _, _ -> },
    onRemoveDownload: (String) -> Unit = {},
    onOpenArtist: ((String) -> Unit)? = null,
) {
    val mono = LocalMonochrome.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultTab = initialTab ?: if (playback.queue.isNotEmpty()) 0 else 1
    var selectedTab by remember(defaultTab) { mutableIntStateOf(defaultTab) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pickerArtists by remember { mutableStateOf<List<Artist>>(emptyList()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = mono.surface,
        contentColor = mono.inkPrimary,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).padding(bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TabPill(
                        label = "Up Next (${playback.queue.size})",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                    )
                    TabPill(
                        label = "Playlists",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                    )
                    TabPill(
                        label = "Downloads (${downloadedSongs.size})",
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                    )
                }

                when (selectedTab) {
                    0 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = onToggleShuffle, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (playback.shuffleEnabled) mono.inkPrimary else mono.inkMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(onClick = onCycleRepeat, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector =
                                        if (playback.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
                                        else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat",
                                    tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) mono.inkPrimary else mono.inkMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    1 -> {
                        MonochromePillButton(
                            text = "+ New",
                            filled = true,
                            onClick = { showCreateDialog = true },
                        )
                    }

                    else -> {
                        if (downloadedSongs.isNotEmpty()) {
                            MonochromePillButton(
                                text = "Play All",
                                filled = true,
                                onClick = {
                                    onPlayDownloadedQueue(downloadedSongs.map { it.toSongItem() }, 0)
                                    onDismiss()
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            when (selectedTab) {
                0 -> {
                    if (playback.queue.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(140.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Queue is empty", style = MaterialTheme.typography.bodyMedium, color = mono.inkSecondary)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(playback.queue, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                                val isActive = index == playback.currentIndex
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isActive) mono.surfaceElevated else mono.surface,
                                    border = if (isActive) BorderStroke(0.6.dp, mono.inkPrimary.copy(alpha = 0.3f)) else null,
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectQueueIndex(index) }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        MonochromeArtwork(item.thumbnail, item.title, size = 38.dp, cornerRadius = 7.dp)
                                        Spacer(Modifier.width(9.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                color = mono.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val validArtists = remember(item.artists) { navigableArtists(item.artists) }
                                            val artistLabel = item.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
                                            Text(
                                                text = artistLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = mono.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier =
                                                    if (onOpenArtist != null && validArtists.isNotEmpty()) {
                                                        Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .clickable {
                                                                triggerArtistNavigation(
                                                                    artists = validArtists,
                                                                    onOpenArtist = { arg ->
                                                                        onDismiss()
                                                                        onOpenArtist(arg)
                                                                    },
                                                                    onShowPicker = { pickerArtists = validArtists },
                                                                )
                                                            }
                                                    } else {
                                                        Modifier
                                                    },
                                            )
                                        }
                                        IconButton(onClick = { onRemoveQueueIndex(index) }, modifier = Modifier.size(28.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove",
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

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (localPlaylists.isEmpty() && youtubePlaylists.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(130.dp).padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Create your first playlist or sign in to YouTube",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mono.inkSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }

                        items(localPlaylists, key = { it.playlist.id }) { entry ->
                            SheetPlaylistRow(
                                title = entry.playlist.name,
                                subtitle = "${entry.songs.size} tracks",
                                badgeText = "Local",
                                thumbnailUrl = entry.songs.firstOrNull()?.thumbnailUrl ?: entry.playlist.thumbnailUrl,
                                onClick = {
                                    onPlayLocalPlaylist(entry)
                                    onDismiss()
                                },
                                onQuickPlay =
                                    if (entry.songs.isNotEmpty()) {
                                        {
                                            onPlayLocalPlaylist(entry)
                                            onDismiss()
                                        }
                                    } else null,
                                trailingAction =
                                    if (playback.currentSong != null) {
                                        {
                                            IconButton(
                                                onClick = { onAddCurrentSongToPlaylist(entry.playlist.id) },
                                                modifier = Modifier.size(30.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                    contentDescription = "Add current song",
                                                    tint = mono.inkPrimary,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                        }
                                    } else null,
                            )
                        }

                        if (youtubePlaylists.isNotEmpty()) {
                            item {
                                Text(
                                    text = "YouTube Account Playlists",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.inkSecondary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp),
                                )
                            }
                            items(youtubePlaylists, key = { "yt_${it.id}" }) { yt ->
                                SheetPlaylistRow(
                                    title = yt.title,
                                    subtitle = yt.songCountText ?: "YouTube Playlist",
                                    badgeText = "YouTube",
                                    thumbnailUrl = yt.thumbnail,
                                    onClick = {
                                        onOpenRemotePlaylist(yt.id)
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (downloadedSongs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(140.dp).padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No offline downloads yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        val songs = downloadedSongs.map { it.toSongItem() }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(downloadedSongs, key = { _, e -> "dl_${e.id}" }) { idx, entity ->
                                val audioBadge =
                                    listOf(
                                        formatAudioFormatBadge(entity.audioMimeType),
                                        formatFileSize(entity.fileSizeBytes),
                                    ).filter { it.isNotBlank() }.joinToString(" · ")
                                val artistArg =
                                    remember(entity.artistText, entity.artistId) {
                                        artistNavigationArg(Artist(name = entity.artistText, id = entity.artistId))
                                    }
                                SheetPlaylistRow(
                                    title = entity.title,
                                    subtitle = entity.artistText,
                                    badgeText = audioBadge,
                                    thumbnailUrl = entity.thumbnailUrl,
                                    onClick = {
                                        onPlayDownloadedQueue(songs, idx)
                                        onDismiss()
                                    },
                                    onSubtitleClick =
                                        if (onOpenArtist != null && artistArg != null) {
                                            {
                                                onDismiss()
                                                onOpenArtist(artistArg)
                                            }
                                        } else null,
                                    trailingAction = {
                                        IconButton(
                                            onClick = { onRemoveDownload(entity.id) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove download",
                                                tint = mono.inkMuted,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickerArtists.isNotEmpty() && onOpenArtist != null) {
        ArtistPickerDialog(
            artists = pickerArtists,
            onDismiss = { pickerArtists = emptyList() },
            onSelectArtist = { arg ->
                pickerArtists = emptyList()
                onDismiss()
                onOpenArtist(arg)
            },
        )
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            hasCurrentSong = playback.currentSong != null,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, includeCurrent ->
                onCreatePlaylist(name, if (includeCurrent) playback.currentSong else null)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun SheetPlaylistRow(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onSubtitleClick: (() -> Unit)? = null,
    onQuickPlay: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val mono = LocalMonochrome.current
    Surface(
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
                    modifier =
                        if (onSubtitleClick != null) {
                            Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onSubtitleClick)
                        } else {
                            Modifier
                        },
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
                            overflow = TextOverflow.Ellipsis,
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
            trailingAction?.invoke()
        }
    }
}

@Composable
private fun TabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) mono.accentBg else mono.surfaceElevated,
        border = if (selected) null else BorderStroke(0.6.dp, mono.hairline),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) mono.accentFg else mono.inkPrimary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun CreatePlaylistDialog(
    hasCurrentSong: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, Boolean) -> Unit,
) {
    val mono = LocalMonochrome.current
    var name by remember { mutableStateOf("") }
    var includeCurrent by remember { mutableStateOf(hasCurrentSong) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = mono.surfaceElevated,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text("New Playlist", style = MaterialTheme.typography.titleLarge, color = mono.inkPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = mono.inkPrimary),
                    placeholder = {
                        Text("Playlist name", style = MaterialTheme.typography.bodyLarge, color = mono.inkMuted)
                    },
                )
                if (hasCurrentSong) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { includeCurrent = !includeCurrent },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (includeCurrent) mono.inkPrimary else mono.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (includeCurrent) "Includes current track" else "Start empty",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, includeCurrent) }) {
                Text("Create", style = MaterialTheme.typography.labelLarge, color = mono.inkPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge, color = mono.inkSecondary)
            }
        },
    )
}
