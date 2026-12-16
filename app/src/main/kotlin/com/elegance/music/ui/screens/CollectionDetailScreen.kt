package com.elegance.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.Artist
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.YTItem
import com.elegance.innertube.pages.ArtistPage
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadStatus
import com.elegance.music.ui.components.ArtistPickerDialog
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.SectionHeader
import com.elegance.music.ui.components.ShimmerBox
import com.elegance.music.ui.components.SongListRow
import com.elegance.music.ui.components.TrackListSkeleton
import com.elegance.music.ui.components.navigableArtists
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.components.triggerArtistNavigation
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
    onExpandSection: ((ArtistPage.ArtistSection) -> Unit)? = null,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: ((String) -> Unit)? = null,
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
                subtitleArtists = listOfNotNull(state.page.playlist.author),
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
                onOpenArtist = onOpenArtist,
            )
        }
        is CollectionUiState.AlbumLoaded -> {
            CollectionSongsView(
                title = state.page.album.title,
                subtitle = state.page.album.artists?.joinToString(", ") { it.name } ?: "Album",
                subtitleArtists = state.page.album.artists.orEmpty(),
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
                onOpenArtist = onOpenArtist,
            )
        }
        is CollectionUiState.ArtistLoaded -> {
            ArtistProfileView(
                page = state.page,
                expandingSectionTitle = state.expandingSectionTitle,
                currentSongId = currentSongId,
                downloadStates = downloadStates,
                onBack = onBack,
                onPlayQueue = onPlayQueue,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleDownload = onToggleDownload,
                onDownloadAll = onDownloadAll,
                onExpandSection = onExpandSection,
                onOpenAlbum = onOpenAlbum,
                onOpenPlaylist = onOpenPlaylist,
                onOpenArtist = onOpenArtist,
            )
        }
    }
}

@Composable
private fun ArtistProfileView(
    page: ArtistPage,
    expandingSectionTitle: String?,
    currentSongId: String?,
    downloadStates: Map<String, DownloadProgress>,
    onBack: () -> Unit,
    onPlayQueue: (List<SongItem>, Int) -> Unit,
    onPlayNext: (SongItem) -> Unit,
    onAddToPlaylist: (SongItem) -> Unit,
    onToggleDownload: ((SongItem) -> Unit)?,
    onDownloadAll: ((List<SongItem>) -> Unit)?,
    onExpandSection: ((ArtistPage.ArtistSection) -> Unit)?,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: ((String) -> Unit)?,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.15f)
    var bioExpanded by remember(page.artist.id) { mutableStateOf(false) }
    var topSongsExpandedLocally by remember(page.artist.id) { mutableStateOf(false) }

    val topSongs =
        remember(page.sections) {
            page.sections
                .firstOrNull { it.kind == ArtistPage.SectionKind.TOP_SONGS }
                ?.items?.filterIsInstance<SongItem>()
                ?.takeIf { it.isNotEmpty() }
                ?: page.sections.flatMap { it.items.filterIsInstance<SongItem>() }.distinctBy { it.id }
        }
    val audienceSubtitle =
        remember(page.subscriberCountText, page.monthlyAudienceText) {
            listOfNotNull(
                page.subscriberCountText?.takeIf { it.isNotBlank() },
                page.monthlyAudienceText?.takeIf { it.isNotBlank() },
            ).distinct().joinToString(" · ")
        }

    val openItem: (YTItem) -> Unit = { item ->
        when (item) {
            is SongItem -> onPlayQueue(listOf(item), 0)
            is AlbumItem -> onOpenAlbum(item.browseId)
            is PlaylistItem -> onOpenPlaylist(item.id)
            is ArtistItem -> onOpenArtist?.invoke(item.id)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "artist_back") {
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

        item(key = "artist_hero") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val portraitSize = 128.dp * scale
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.8.dp, mono.hairline),
                    shadowElevation = 10.dp,
                ) {
                    MonochromeArtwork(
                        url = page.artist.thumbnail ?: page.bannerThumbnail,
                        contentDescription = page.artist.title,
                        size = portraitSize,
                        cornerRadius = 26.dp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = page.artist.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = mono.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (audienceSubtitle.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = audienceSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                page.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Spacer(Modifier.height(6.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { bioExpanded = !bioExpanded }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = if (bioExpanded) 12 else 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (desc.length > 90) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (bioExpanded) "Less" else "About",
                                style = MaterialTheme.typography.labelSmall,
                                color = mono.inkPrimary,
                            )
                        }
                    }
                }
                if (topSongs.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MonochromePillButton("Play Top", filled = true) {
                            onPlayQueue(topSongs, 0)
                        }
                        MonochromePillButton("Shuffle", filled = false) {
                            onPlayQueue(topSongs.shuffled(), 0)
                        }
                        if (onDownloadAll != null) {
                            val allDownloaded = topSongs.all { downloadStates[it.id]?.status == DownloadStatus.DOWNLOADED }
                            val anyDownloading = topSongs.any { downloadStates[it.id]?.status == DownloadStatus.DOWNLOADING }
                            val downloadLabel =
                                when {
                                    allDownloaded -> "Downloaded"
                                    anyDownloading -> "Downloading…"
                                    else -> "Download Top"
                                }
                            MonochromePillButton(downloadLabel, filled = false) {
                                onDownloadAll(topSongs)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        page.latestRelease?.let { latest ->
            item(key = "artist_latest_release") {
                LatestReleaseCard(
                    item = latest,
                    onClick = { openItem(latest) },
                )
            }
        }

        page.sections.forEachIndexed { secIdx, sec ->
            if (sec.items.isEmpty()) return@forEachIndexed
            if (sec.kind == ArtistPage.SectionKind.LATEST_RELEASE &&
                sec.items.size == 1 &&
                sec.items.first().id == page.latestRelease?.id
            ) {
                return@forEachIndexed
            }

            val moreEndpoint = sec.moreEndpoint
            val isExpanding = expandingSectionTitle == sec.title
            val actionLabel =
                when {
                    isExpanding -> "Loading…"
                    moreEndpoint != null && onExpandSection != null -> "See All"
                    moreEndpoint != null &&
                        (moreEndpoint.isPlaylistEndpoint || moreEndpoint.browseId.startsWith("VL")) -> "See All"
                    else -> null
                }
            val onSectionAction: (() -> Unit)? =
                when {
                    moreEndpoint != null && onExpandSection != null -> ({ onExpandSection(sec) })
                    moreEndpoint != null &&
                        (moreEndpoint.isPlaylistEndpoint || moreEndpoint.browseId.startsWith("VL")) ->
                        ({ onOpenPlaylist(moreEndpoint.browseId.removePrefix("VL")) })
                    else -> null
                }

            val allSongs = sec.items.all { it is SongItem }
            if (allSongs) {
                val sectionSongs = sec.items.filterIsInstance<SongItem>()
                val isTopSection = sec.kind == ArtistPage.SectionKind.TOP_SONGS
                val visibleSongs =
                    if (isTopSection && !topSongsExpandedLocally && sectionSongs.size > 5) {
                        sectionSongs.take(5)
                    } else {
                        sectionSongs
                    }

                item(key = "sec_hdr_${secIdx}_${sec.title}") {
                    SectionHeader(
                        title = sec.title,
                        actionLabel = actionLabel,
                        onAction = onSectionAction,
                    )
                }

                itemsIndexed(
                    items = visibleSongs,
                    key = { idx, s -> "artist_song_${secIdx}_${idx}_${s.id}" },
                ) { idx, song ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isTopSection) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = mono.inkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(24.dp),
                            )
                        }
                        SongListRow(
                            song = song,
                            isPlaying = song.id == currentSongId,
                            downloadProgress = downloadStates[song.id],
                            onClick = { onPlayQueue(sectionSongs, idx) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onToggleDownload = onToggleDownload?.let { cb -> { cb(song) } },
                            onOpenArtist = onOpenArtist,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (isTopSection && !topSongsExpandedLocally && sectionSongs.size > 5) {
                    item(key = "top_songs_more_$secIdx") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.Start,
                        ) {
                            MonochromePillButton(
                                text = "Show All (${sectionSongs.size})",
                                filled = false,
                                onClick = { topSongsExpandedLocally = true },
                            )
                        }
                    }
                }
            } else {
                item(key = "sec_shelf_${secIdx}_${sec.title}") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionHeader(
                            title = sec.title,
                            actionLabel = actionLabel,
                            onAction = onSectionAction,
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(
                                items = sec.items,
                                key = { idx, item -> "artist_item_${secIdx}_${idx}_${item.id}" },
                            ) { _, item ->
                                ArtistReleaseCard(
                                    item = item,
                                    isPlaying = item is SongItem && item.id == currentSongId,
                                    onClick = { openItem(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestReleaseCard(
    item: YTItem,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val subtitle =
        when (item) {
            is AlbumItem ->
                listOfNotNull(
                    "Album",
                    item.year?.toString(),
                    item.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
            is PlaylistItem -> item.songCountText ?: item.author?.name ?: "Release"
            is SongItem ->
                listOfNotNull(
                    "Track",
                    item.artists.joinToString(", ") { it.name }.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
            is ArtistItem -> "Artist"
        }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "LATEST RELEASE",
            style = MaterialTheme.typography.labelSmall,
            color = mono.inkSecondary,
        )
        Surface(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            color = mono.surfaceElevated,
            border = BorderStroke(0.6.dp, mono.hairline),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MonochromeArtwork(
                    url = item.thumbnail,
                    contentDescription = item.title,
                    size = 70.dp,
                    cornerRadius = 11.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = mono.inkPrimary,
                        maxLines = 2,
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
                if (item is SongItem) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = mono.accentBg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play",
                                tint = mono.accentFg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = mono.inkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistReleaseCard(
    item: YTItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.92f, 1.18f)
    val cardWidth = 120.dp * scale
    val artSize = 116.dp * scale
    val subtitle =
        when (item) {
            is AlbumItem ->
                listOfNotNull(
                    item.year?.toString(),
                    item.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() },
                ).joinToString(" · ").ifBlank { "Album" }
            is PlaylistItem -> item.songCountText ?: item.author?.name ?: "Playlist"
            is SongItem -> item.artists.joinToString(", ") { it.name }.ifBlank { "Track" }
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
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = mono.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CollectionSongsView(
    title: String,
    subtitle: String,
    subtitleArtists: List<Artist> = emptyList(),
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
    onOpenArtist: ((String) -> Unit)?,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.15f)
    val validSubtitleArtists = remember(subtitleArtists) { navigableArtists(subtitleArtists) }
    var showArtistPicker by remember { mutableStateOf(false) }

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
                    modifier =
                        if (onOpenArtist != null && validSubtitleArtists.isNotEmpty()) {
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    triggerArtistNavigation(
                                        artists = validSubtitleArtists,
                                        onOpenArtist = onOpenArtist,
                                        onShowPicker = { showArtistPicker = true },
                                    )
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        } else {
                            Modifier
                        },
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
                onOpenArtist = onOpenArtist,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }

    if (showArtistPicker && onOpenArtist != null) {
        ArtistPickerDialog(
            artists = validSubtitleArtists,
            onDismiss = { showArtistPicker = false },
            onSelectArtist = onOpenArtist,
        )
    }
}
