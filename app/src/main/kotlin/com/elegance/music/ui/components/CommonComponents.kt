package com.elegance.music.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.download.DownloadProgress
import com.elegance.music.data.download.DownloadStatus
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun rememberBottomBarClearance(): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scale = LocalUiScale.current.coerceIn(1.0f, 1.25f)
    return navBottom + (136.dp * scale)
}

@Composable
fun CircularHeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.18f)
    Surface(
        modifier = modifier.size(32.dp * scale).clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (highlighted) mono.accentBg else mono.surfaceElevated,
        border = if (highlighted) null else BorderStroke(0.6.dp, mono.hairline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) mono.accentFg else mono.inkPrimary,
                modifier = Modifier.size(16.dp * scale),
            )
        }
    }
}

@Composable
fun DownloadActionButton(
    progress: DownloadProgress?,
    onClick: () -> Unit,
    buttonSize: Dp = 30.dp,
    iconSize: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val status = progress?.status ?: DownloadStatus.IDLE

    IconButton(onClick = onClick, modifier = modifier.size(buttonSize)) {
        when (status) {
            DownloadStatus.DOWNLOADED -> {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Downloaded",
                    tint = mono.inkPrimary,
                    modifier = Modifier.size(iconSize),
                )
            }

            DownloadStatus.DOWNLOADING -> {
                Box(contentAlignment = Alignment.Center) {
                    val fraction = progress?.progress ?: -1f
                    if (fraction >= 0f) {
                        CircularProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.size(iconSize),
                            strokeWidth = 1.8.dp,
                            color = mono.inkPrimary,
                            trackColor = mono.hairline,
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(iconSize),
                            strokeWidth = 1.8.dp,
                            color = mono.inkPrimary,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(mono.inkPrimary),
                    )
                }
            }

            DownloadStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Retry download",
                    tint = mono.inkSecondary,
                    modifier = Modifier.size(iconSize),
                )
            }

            DownloadStatus.IDLE -> {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download",
                    tint = mono.inkSecondary,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@Composable
fun MonochromeArtwork(
    url: String?,
    contentDescription: String?,
    size: Dp,
    cornerRadius: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    Box(
        modifier =
            modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(mono.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = mono.inkMuted,
                modifier = Modifier.size(size * 0.40f),
            )
        }
    }
}

@Composable
fun SongListRow(
    song: SongItem,
    isPlaying: Boolean,
    isLiked: Boolean = false,
    downloadProgress: DownloadProgress? = null,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.2f)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isPlaying) mono.surfaceElevated else mono.background,
        border = if (isPlaying) BorderStroke(0.6.dp, mono.inkPrimary.copy(alpha = 0.25f)) else null,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonochromeArtwork(
                url = song.thumbnail,
                contentDescription = song.title,
                size = 40.dp * scale,
                cornerRadius = 8.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                    color = mono.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val artistLine = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
                val durationLabel = song.duration?.let { " · ${formatDuration(it * 1000L)}" }.orEmpty()
                Text(
                    text = "$artistLine$durationLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onToggleDownload != null) {
                DownloadActionButton(
                    progress = downloadProgress,
                    onClick = onToggleDownload,
                    buttonSize = 30.dp * scale,
                    iconSize = 15.dp * scale,
                )
            }

            if (onToggleLike != null) {
                IconButton(onClick = onToggleLike, modifier = Modifier.size(30.dp * scale)) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) mono.inkPrimary else mono.inkMuted,
                        modifier = Modifier.size(15.dp * scale),
                    )
                }
            }

            if (onPlayNext != null || onAddToPlaylist != null) {
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(30.dp * scale)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = mono.inkSecondary,
                            modifier = Modifier.size(16.dp * scale),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = mono.surfaceElevated,
                    ) {
                        if (onPlayNext != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Play next",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mono.inkPrimary,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = mono.inkPrimary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onPlayNext()
                                },
                            )
                        }
                        if (onAddToPlaylist != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Add to playlist",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mono.inkPrimary,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                        contentDescription = null,
                                        tint = mono.inkPrimary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAddToPlaylist()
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
fun MonochromePillButton(
    text: String,
    filled: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.15f)
    Surface(
        modifier = modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (filled) mono.accentBg else mono.surfaceElevated,
        border = if (filled) null else BorderStroke(0.6.dp, mono.hairline),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) mono.accentFg else mono.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp * scale, vertical = 6.dp * scale),
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = mono.inkPrimary,
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = mono.inkSecondary,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

private val UiScalePresets =
    listOf(
        "Compact 0.85x" to 0.85f,
        "Default 1.0x" to 1.0f,
        "Large 1.15x" to 1.15f,
        "Extra Large 1.30x" to 1.30f,
    )

@Composable
fun UiScaleControl(
    uiScale: Float,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Display & Font Scale",
                style = MaterialTheme.typography.titleMedium,
                color = mono.inkPrimary,
            )
            Text(
                text = "${(uiScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = mono.inkSecondary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            UiScalePresets.forEach { (label, value) ->
                MonochromePillButton(
                    text = label,
                    filled = abs(uiScale - value) < 0.02f,
                    onClick = { onScaleChange(value) },
                )
            }
        }

        Slider(
            value = uiScale.coerceIn(0.85f, 1.35f),
            onValueChange = { raw ->
                val snapped = (raw * 20f).roundToInt() / 20f
                onScaleChange(snapped.coerceIn(0.85f, 1.35f))
            },
            valueRange = 0.85f..1.35f,
            colors =
                SliderDefaults.colors(
                    thumbColor = mono.inkPrimary,
                    activeTrackColor = mono.inkPrimary,
                    inactiveTrackColor = mono.hairline,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
