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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.YTItem
import com.elegance.music.data.preferences.UserSession
import com.elegance.music.ui.components.CircularHeaderIconButton
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.SectionHeader
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale
import com.elegance.music.ui.viewmodels.HomeUiState

@Composable
fun HomeScreen(
    state: HomeUiState,
    session: UserSession,
    currentSongId: String?,
    onSelectChip: (com.elegance.innertube.pages.HomePage.Chip) -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (SongItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Listen Now",
                        style = MaterialTheme.typography.displaySmall,
                        color = mono.inkPrimary,
                    )
                    Text(
                        text = if (session.isLoggedIn) "Signed in · ${session.accountName.ifBlank { "YouTube" }}" else "Minimal YouTube Music",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularHeaderIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        onClick = onRefresh,
                    )
                    CircularHeaderIconButton(
                        icon = Icons.Rounded.AccountCircle,
                        contentDescription = if (session.isLoggedIn) "Account" else "Sign In",
                        highlighted = session.isLoggedIn,
                        onClick = onOpenAccount,
                    )
                    CircularHeaderIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                    )
                }
            }
        }

        if (state.chips.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(state.chips, key = { it.title }) { chip ->
                        val selected = state.selectedChipTitle == chip.title
                        MonochromePillButton(
                            text = chip.title,
                            filled = selected,
                            onClick = { onSelectChip(chip) },
                        )
                    }
                }
            }
        }

        if (state.isLoading && state.sections.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = mono.inkPrimary, strokeWidth = 1.8.dp, modifier = Modifier.size(26.dp))
                }
            }
        } else if (state.error != null && state.sections.isEmpty()) {
            val errorMsg = state.error
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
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
                    MonochromePillButton(text = "Retry", filled = true, onClick = onRefresh)
                }
            }
        } else {
            items(state.sections, key = { it.title }) { section ->
                Column {
                    SectionHeader(title = section.title)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(section.items, key = { "${section.title}_${it.id}" }) { item ->
                            MediaCard(
                                item = item,
                                isPlaying = item is SongItem && item.id == currentSongId,
                                onClick = {
                                    when (item) {
                                        is SongItem -> onPlaySong(item)
                                        is AlbumItem -> onOpenAlbum(item.browseId)
                                        is PlaylistItem -> onOpenPlaylist(item.id)
                                        is ArtistItem -> onOpenArtist(item.id)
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

@Composable
private fun MediaCard(
    item: YTItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val cardScale = LocalUiScale.current.coerceIn(0.92f, 1.2f)
    val cardWidth = 116.dp * cardScale
    val artSize = 112.dp * cardScale
    val subtitle =
        when (item) {
            is SongItem -> item.artists.joinToString(", ") { it.name }
            is AlbumItem -> item.artists?.joinToString(", ") { it.name } ?: "Album"
            is PlaylistItem -> item.author?.name ?: "Playlist"
            is ArtistItem -> "Artist"
        }

    Column(
        modifier =
            Modifier
                .width(cardWidth)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(2.dp),
    ) {
        Surface(
            shape = if (item is ArtistItem) CircleShape else RoundedCornerShape(12.dp),
            border =
                BorderStroke(
                    width = if (isPlaying) 1.2.dp else 0.6.dp,
                    color = if (isPlaying) mono.inkPrimary else mono.hairline,
                ),
            color = mono.surfaceElevated,
        ) {
            MonochromeArtwork(
                url = item.thumbnail,
                contentDescription = item.title,
                size = artSize,
                cornerRadius = if (item is ArtistItem) artSize / 2 else 12.dp,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = mono.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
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
