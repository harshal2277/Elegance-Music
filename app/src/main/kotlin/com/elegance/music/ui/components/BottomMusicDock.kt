package com.elegance.music.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.music.playback.PlaybackUiState
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale

/**
 * Persistent Apple-style Now Playing mini-player capsule paired with quick access
 * to the Queue, Playlists & Downloads sheet.
 */
@Composable
fun BottomMusicDock(
    playback: PlaybackUiState,
    playlistCount: Int,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenBottomPlaylists: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.18f)
    val song = playback.currentSong

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = mono.surfaceGlass,
        border = BorderStroke(0.6.dp, mono.hairline),
        shadowElevation = 10.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (song != null && playback.durationMs > 0L) {
                val fraction = (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(mono.hairline),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(1.5.dp)
                                .background(mono.inkPrimary),
                    )
                }
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = song != null, onClick = onOpenPlayer)
                        .padding(horizontal = 10.dp, vertical = 7.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (song != null) {
                    MonochromeArtwork(
                        url = song.thumbnail,
                        contentDescription = song.title,
                        size = 36.dp * scale,
                        cornerRadius = 8.dp,
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = mono.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (playback.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(6.dp).size(16.dp * scale),
                            strokeWidth = 1.5.dp,
                            color = mono.inkPrimary,
                        )
                    } else {
                        Surface(
                            modifier =
                                Modifier
                                    .size(28.dp * scale)
                                    .clip(CircleShape)
                                    .clickable(onClick = onTogglePlayPause),
                            shape = CircleShape,
                            color = mono.accentBg,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                    tint = mono.accentFg,
                                    modifier = Modifier.size(16.dp * scale),
                                )
                            }
                        }
                    }

                    IconButton(onClick = onSkipNext, modifier = Modifier.size(28.dp * scale)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = mono.inkPrimary,
                            modifier = Modifier.size(18.dp * scale),
                        )
                    }
                } else {
                    MonochromeArtwork(
                        url = null,
                        contentDescription = null,
                        size = 36.dp * scale,
                        cornerRadius = 8.dp,
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Not Playing",
                            style = MaterialTheme.typography.titleMedium,
                            color = mono.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Tap any song or open queue",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                Surface(
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenBottomPlaylists),
                    shape = CircleShape,
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.6.dp, mono.hairline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Playlists & Queue",
                            tint = mono.inkPrimary,
                            modifier = Modifier.size(14.dp * scale),
                        )
                        Text(
                            text = if (playback.queue.isNotEmpty()) "${playback.queue.size}" else "$playlistCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = mono.inkPrimary,
                        )
                    }
                }
            }
        }
    }
}
