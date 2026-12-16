package com.elegance.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.YTItem
import com.elegance.innertube.pages.HomePage
import com.elegance.music.data.preferences.UserSession
import com.elegance.music.ui.components.ArtistPickerDialog
import com.elegance.music.ui.components.CircularHeaderIconButton
import com.elegance.music.ui.components.HomeLoadingSkeleton
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.SectionHeader
import com.elegance.music.ui.components.navigableArtists
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.components.triggerArtistNavigation
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale
import com.elegance.music.ui.viewmodels.CategoryShare
import com.elegance.music.ui.viewmodels.HomeUiState

@Composable
fun HomeScreen(
    state: HomeUiState,
    session: UserSession,
    displayName: String = "",
    currentSongId: String?,
    onSelectChip: (HomePage.Chip) -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (SongItem) -> Unit,
    onPlayFavorites: ((List<SongItem>, Int) -> Unit)? = null,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onReportDownloadBounds: (Rect) -> Unit = {},
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    val greetingName = displayName.trim().ifBlank { session.accountName.trim() }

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
                        text = if (greetingName.isNotBlank()) "Hey, $greetingName" else "Listen Now",
                        style = MaterialTheme.typography.displaySmall,
                        color = mono.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            if (session.isLoggedIn) "YouTube Linked · Alpha"
                            else "Elegance Alpha · Free Streaming",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularHeaderIconButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = "Offline Downloads",
                        onClick = onOpenDownloads,
                        modifier =
                            Modifier.onGloballyPositioned { coords ->
                                onReportDownloadBounds(coords.boundsInRoot())
                            },
                    )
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

        if (state.categoryDistribution.isNotEmpty()) {
            item(key = "category_distribution") {
                CategoryDistributionCard(shares = state.categoryDistribution)
            }
        }

        if (state.userFavorites.isNotEmpty()) {
            item(key = "user_favorites") {
                Column {
                    SectionHeader(title = "Your Favourites")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(state.userFavorites, key = { idx, s -> "fav_${idx}_${s.id}" }) { idx, song ->
                            MediaCard(
                                item = song,
                                isPlaying = song.id == currentSongId,
                                onOpenArtist = onOpenArtist,
                                onClick = {
                                    if (onPlayFavorites != null) onPlayFavorites(state.userFavorites, idx)
                                    else onPlaySong(song)
                                },
                            )
                        }
                    }
                }
            }
        }

        if (state.genreStarterSections.isNotEmpty()) {
            item(key = "picked_label") {
                Text(
                    text = "PICKED FOR YOU",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            itemsIndexed(state.genreStarterSections, key = { idx, s -> "starter_${idx}_${s.title}" }) { idx, section ->
                HomeSectionStrip(
                    section = section,
                    keyPrefix = "starter_$idx",
                    currentSongId = currentSongId,
                    onPlaySong = onPlaySong,
                    onOpenAlbum = onOpenAlbum,
                    onOpenPlaylist = onOpenPlaylist,
                    onOpenArtist = onOpenArtist,
                )
            }
        }

        if (state.chartsSections.isNotEmpty()) {
            item(key = "charts_label") {
                Text(
                    text = "TOP CHARTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            itemsIndexed(state.chartsSections, key = { idx, s -> "chart_${idx}_${s.title}" }) { idx, section ->
                HomeSectionStrip(
                    section = section,
                    keyPrefix = "chart_$idx",
                    currentSongId = currentSongId,
                    onPlaySong = onPlaySong,
                    onOpenAlbum = onOpenAlbum,
                    onOpenPlaylist = onOpenPlaylist,
                    onOpenArtist = onOpenArtist,
                )
            }
        }

        if (state.isLoading && state.sections.isEmpty()) {
            item(key = "home_skeleton") {
                HomeLoadingSkeleton()
            }
        } else if (state.error != null && state.sections.isEmpty()) {
            val errorMsg = state.error
            item(key = "home_error") {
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
            itemsIndexed(state.sections, key = { idx, s -> "home_${idx}_${s.title}" }) { idx, section ->
                HomeSectionStrip(
                    section = section,
                    keyPrefix = "home_$idx",
                    currentSongId = currentSongId,
                    onPlaySong = onPlaySong,
                    onOpenAlbum = onOpenAlbum,
                    onOpenPlaylist = onOpenPlaylist,
                    onOpenArtist = onOpenArtist,
                )
            }
        }
    }
}

@Composable
private fun CategoryDistributionCard(shares: List<CategoryShare>) {
    val mono = LocalMonochrome.current
    val starterOnly = shares.all { it.fromSelectionOnly }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = mono.surfaceElevated,
        border = BorderStroke(0.6.dp, mono.hairline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TOP CATEGORIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                )
                Text(
                    text = if (starterOnly) "Starter taste" else "Listening mix",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkMuted,
                )
            }

            shares.take(5).forEach { share ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = share.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        val statText =
                            if (!share.fromSelectionOnly && share.listenedMinutes > 0) {
                                "${share.percent}% · ${share.listenedMinutes}m"
                            } else {
                                "${share.percent}%"
                            }
                        Text(
                            text = statText,
                            style = MaterialTheme.typography.labelSmall,
                            color = mono.inkSecondary,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(mono.hairline),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth((share.percent / 100f).coerceIn(0.04f, 1f))
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(mono.inkPrimary),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionStrip(
    section: HomePage.Section,
    keyPrefix: String,
    currentSongId: String?,
    onPlaySong: (SongItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    Column {
        SectionHeader(title = section.title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(section.items, key = { idx, item -> "${keyPrefix}_${idx}_${item.id}" }) { _, item ->
                MediaCard(
                    item = item,
                    isPlaying = item is SongItem && item.id == currentSongId,
                    onOpenArtist = onOpenArtist,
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

@Composable
private fun MediaCard(
    item: YTItem,
    isPlaying: Boolean,
    onOpenArtist: ((String) -> Unit)? = null,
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
    val cardArtists =
        when (item) {
            is SongItem -> item.artists
            is AlbumItem -> item.artists.orEmpty()
            is PlaylistItem -> listOfNotNull(item.author)
            is ArtistItem -> emptyList()
        }
    val validArtists = remember(cardArtists) { navigableArtists(cardArtists) }
    var showArtistPicker by remember { mutableStateOf(false) }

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
                modifier =
                    if (onOpenArtist != null && validArtists.isNotEmpty() && item !is ArtistItem) {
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
