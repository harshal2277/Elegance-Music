package com.elegance.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import com.elegance.music.ui.components.artistNavigationArg
import com.elegance.music.ui.components.formatDuration
import com.elegance.music.ui.components.navigableArtists
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale
import kotlinx.coroutines.delay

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
    onOpenArtist: ((String) -> Unit)? = null,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.88f, 1.1f)
    val song = playback.currentSong ?: return
    var showLyrics by remember { mutableStateOf(false) }
    var manualArtworkForSongId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(song.id) {
        if (manualArtworkForSongId != null && manualArtworkForSongId != song.id) {
            manualArtworkForSongId = null
        }
    }

    LaunchedEffect(song.id, showLyrics, playback.isPlaying, lyricsLoading, lyrics) {
        if (
            !showLyrics &&
            playback.isPlaying &&
            !lyricsLoading &&
            lyrics != null &&
            lyrics.lines.isNotEmpty() &&
            manualArtworkForSongId != song.id
        ) {
            delay(10_000L)
            showLyrics = true
        }
    }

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
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .clickable {
                                val nextState = !showLyrics
                                manualArtworkForSongId = if (!nextState) song.id else null
                                showLyrics = nextState
                            },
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
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(950, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.95f,
                                animationSpec = tween(950, easing = FastOutSlowInEasing),
                            )) togetherWith
                            (fadeOut(animationSpec = tween(800, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 1.03f,
                                    animationSpec = tween(800, easing = FastOutSlowInEasing),
                                ))
                    },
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
                            isPlaying = playback.isPlaying,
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
                    val validArtists = remember(song.artists) { navigableArtists(song.artists) }
                    if (onOpenArtist != null && validArtists.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            validArtists.forEachIndexed { idx, artist ->
                                if (idx > 0) {
                                    Text(
                                        text = ", ",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mono.inkMuted,
                                    )
                                }
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = mono.inkSecondary,
                                    maxLines = 1,
                                    modifier =
                                        Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable {
                                                artistNavigationArg(artist)?.let { arg ->
                                                    onClose()
                                                    onOpenArtist(arg)
                                                }
                                            }
                                            .padding(vertical = 1.dp),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "View artist",
                                tint = mono.inkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        Text(
                            text = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" },
                            style = MaterialTheme.typography.bodyLarge,
                            color = mono.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
    isPlaying: Boolean,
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
    val showIntroDots =
        lyrics.isSynced &&
            lyrics.lines.isNotEmpty() &&
            positionMs < (lyrics.lines.first().timeMs - 1500L)

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lyrics.isSynced) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(mono.inkPrimary.copy(alpha = 0.06f), Color.Transparent),
                    ),
                ),
    ) {
        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.10f to Color.Black,
                                    0.86f to Color.Black,
                                    1f to Color.Transparent,
                                ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            contentPadding = PaddingValues(top = 42.dp, bottom = 64.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (showIntroDots) {
                item(key = "intro_pulse") {
                    LyricsPulseDots(isPlaying = isPlaying)
                }
            }

            itemsIndexed(lyrics.lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { index, line ->
                val isActive = lyrics.isSynced && index == activeIndex
                val isPast = lyrics.isSynced && index < activeIndex
                val targetAlpha =
                    when {
                        !lyrics.isSynced -> 0.90f
                        isActive -> 1.0f
                        isPast -> 0.30f
                        else -> 0.48f
                    }
                val targetScale =
                    when {
                        !lyrics.isSynced -> 1.0f
                        isActive -> 1.08f
                        else -> 0.97f
                    }

                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "lyricAlpha",
                )
                val animatedScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec =
                        spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    label = "lyricScale",
                )

                val bgAlpha by animateFloatAsState(
                    targetValue = if (isActive) 0.08f else 0f,
                    animationSpec = tween(durationMillis = 420),
                    label = "lyricBgAlpha",
                )

                Text(
                    text = line.text,
                    style =
                        if (isActive) MaterialTheme.typography.headlineMedium
                        else MaterialTheme.typography.titleLarge,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    color = mono.inkPrimary,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(mono.inkPrimary.copy(alpha = bgAlpha))
                            .clickable(enabled = lyrics.isSynced) { onSeekTo(line.timeMs) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .graphicsLayer {
                                alpha = animatedAlpha
                                scaleX = animatedScale
                                scaleY = animatedScale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            },
                )
            }

            item(key = "lyrics_source") {
                Text(
                    text = "Source · ${lyrics.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkMuted,
                    modifier = Modifier.padding(top = 10.dp, start = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun LyricsPulseDots(isPlaying: Boolean) {
    val mono = LocalMonochrome.current
    val transition = rememberInfiniteTransition(label = "lyricsIntroPulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 1500),
                repeatMode = RepeatMode.Restart,
            ),
        label = "pulsePhase",
    )

    Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { idx ->
            val distance = kotlin.math.abs(phase - idx.toFloat()).coerceIn(0f, 1f)
            val dotAlpha = if (isPlaying) 0.35f + (1f - distance) * 0.65f else 0.35f
            val dotScale = if (isPlaying) 0.85f + (1f - distance) * 0.3f else 0.85f
            Box(
                modifier =
                    Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            alpha = dotAlpha
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(mono.inkPrimary),
            )
        }
    }
}
