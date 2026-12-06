package com.elegance.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.remote.LyricsDocument
import com.elegance.music.playback.PlaybackUiState
import com.elegance.music.ui.components.DownloadActionButton
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.formatDuration
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale

@Composable
fun PlayerSheet(
    playback: PlaybackUiState,
    isLiked: Boolean,
    downloadProgress: DownloadProgress? = null,
    lyrics: LyricsDocument?,
    lyricsLoading: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: (() -> Unit)? = null,
    onAddToPlaylist: (SongItem) -> Unit,
    onOpenQueuePlaylists: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.88f, 1.1f)
    val song = playback.currentSong ?: return
    var showLyrics by remember { mutableStateOf(false) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }

    val duration = playback.durationMs.coerceAtLeast(1L)
    val sliderValue =
        if (isScrubbing) scrubProgress
        else (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = mono.background,
        contentColor = mono.inkPrimary,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(mono.hairline),
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Text(
                    text = if (showLyrics) "LYRICS" else "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                )

                Surface(
                    modifier = Modifier.clip(CircleShape).clickable { showLyrics = !showLyrics },
                    shape = CircleShape,
                    color = if (showLyrics) mono.accentBg else mono.surfaceElevated,
                    border = if (showLyrics) null else BorderStroke(0.6.dp, mono.hairline),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Toggle lyrics",
                        tint = if (showLyrics) mono.accentFg else mono.inkPrimary,
                        modifier = Modifier.padding(7.dp).size(15.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "artworkOrLyrics",
                ) { lyricsVisible ->
                    if (!lyricsVisible) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.6.dp, mono.hairline),
                                shadowElevation = 14.dp,
                                color = mono.surfaceElevated,
                            ) {
                                MonochromeArtwork(
                                    url = song.thumbnail,
                                    contentDescription = song.title,
                                    size = 240.dp * scale,
                                    cornerRadius = 18.dp,
                                )
                            }
                        }
                    } else {
                        SyncedLyricsPane(
                            lyrics = lyrics,
                            loading = lyricsLoading,
                            positionMs = playback.positionMs,
                            onSeekTo = onSeekTo,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = mono.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = mono.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (onToggleDownload != null) {
                    DownloadActionButton(
                        progress = downloadProgress,
                        onClick = onToggleDownload,
                        buttonSize = 36.dp,
                        iconSize = 19.dp,
                    )
                }

                IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) mono.inkPrimary else mono.inkSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }

                IconButton(onClick = { onAddToPlaylist(song) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Slider(
                value = sliderValue,
                onValueChange = {
                    isScrubbing = true
                    scrubProgress = it
                },
                onValueChangeFinished = {
                    val targetMs = (scrubProgress * duration).toLong()
                    isScrubbing = false
                    onSeekTo(targetMs)
                },
                colors =
                    SliderDefaults.colors(
                        thumbColor = mono.inkPrimary,
                        activeTrackColor = mono.inkPrimary,
                        inactiveTrackColor = mono.hairline,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val displayedMs = if (isScrubbing) (scrubProgress * duration).toLong() else playback.positionMs
                Text(
                    text = formatDuration(displayedMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                )
                Text(
                    text = formatDuration(playback.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) mono.inkPrimary else mono.inkMuted,
                        modifier = Modifier.size(19.dp),
                    )
                }

                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Surface(
                    modifier =
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause),
                    shape = CircleShape,
                    color = mono.accentBg,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (playback.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = mono.accentFg,
                            )
                        } else {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                tint = mono.accentFg,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                IconButton(onClick = onSkipNext, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector =
                            if (playback.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
                            else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) mono.inkPrimary else mono.inkMuted,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenQueuePlaylists),
                shape = CircleShape,
                color = mono.surfaceElevated,
                border = BorderStroke(0.6.dp, mono.hairline),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Queue & Playlists",
                        style = MaterialTheme.typography.labelLarge,
                        color = mono.inkPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsPane(
    lyrics: LyricsDocument?,
    loading: Boolean,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
) {
    val mono = LocalMonochrome.current
    val listState = rememberLazyListState()

    if (loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = mono.inkPrimary, strokeWidth = 2.dp)
        }
        return
    }

    if (lyrics == null || lyrics.lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No lyrics available for this track",
                style = MaterialTheme.typography.bodyLarge,
                color = mono.inkSecondary,
            )
        }
        return
    }

    val activeIndex =
        if (lyrics.isSynced) {
            lyrics.lines.indexOfLast { it.timeMs <= positionMs + 150L }.coerceAtLeast(0)
        } else {
            -1
        }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lyrics.isSynced) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val isActive = index == activeIndex
            Text(
                text = line.text,
                style = if (isActive) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color =
                    when {
                        !lyrics.isSynced -> mono.inkPrimary
                        isActive -> mono.inkPrimary
                        index < activeIndex -> mono.inkMuted
                        else -> mono.inkSecondary
                    },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = lyrics.isSynced) { onSeekTo(line.timeMs) }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
        item {
            Text(
                text = "Source · ${lyrics.source}",
                style = MaterialTheme.typography.labelSmall,
                color = mono.inkMuted,
                modifier = Modifier.padding(top = 8.dp, start = 6.dp),
            )
        }
    }
}
