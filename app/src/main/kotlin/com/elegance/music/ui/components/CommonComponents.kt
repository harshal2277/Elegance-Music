package com.elegance.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.elegance.innertube.models.Artist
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

private val GOOGLE_USER_CONTENT_REGEX = Regex("(googleusercontent\\.com|ggpht\\.com)", RegexOption.IGNORE_CASE)
private val GOOGLE_SIZE_WH_REGEX = Regex("=w\\d+-h\\d+[^&?]*")
private val GOOGLE_SIZE_S_REGEX = Regex("=s\\d+[^&?]*")
private val YTIMG_THUMB_REGEX = Regex("(/vi/[^/]+/)(?:default|mqdefault)(\\.jpg(?:[?#].*)?)$", RegexOption.IGNORE_CASE)

/**
 * Rewrites low-resolution YouTube Music / Google thumbnail URLs to crisp high-resolution
 * equivalents appropriate for the target display size in pixels.
 */
fun highResArtworkUrl(url: String?, minPx: Int): String? {
    if (url.isNullOrBlank()) return url
    if (GOOGLE_USER_CONTENT_REGEX.containsMatchIn(url)) {
        val target =
            when {
                minPx >= 400 -> "=w1080-h1080-l90-rj"
                minPx >= 160 -> "=w544-h544-l90-rj"
                else -> return url
            }
        return when {
            GOOGLE_SIZE_WH_REGEX.containsMatchIn(url) -> GOOGLE_SIZE_WH_REGEX.replace(url, target)
            GOOGLE_SIZE_S_REGEX.containsMatchIn(url) -> GOOGLE_SIZE_S_REGEX.replace(url, target)
            else -> url
        }
    }
    if (minPx >= 160 && url.contains("i.ytimg.com/vi/", ignoreCase = true)) {
        return YTIMG_THUMB_REGEX.replace(url, "$1hqdefault$2")
    }
    return url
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx =
        remember(size, density) {
            val raw = with(density) { size.roundToPx() }
            when {
                size >= 140.dp -> raw.coerceAtLeast(480)
                size >= 44.dp -> raw.coerceAtLeast(180)
                else -> raw
            }
        }
    val upgradedUrl = remember(url, targetPx) { highResArtworkUrl(url, targetPx) }
    var useFallback by remember(url, upgradedUrl) { mutableStateOf(false) }
    val activeUrl = if (useFallback) url else upgradedUrl
    val request =
        remember(activeUrl, context) {
            activeUrl?.takeIf { it.isNotBlank() }?.let { data ->
                ImageRequest.Builder(context)
                    .data(data)
                    .crossfade(true)
                    .build()
            }
        }

    Box(
        modifier =
            modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(mono.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                onError = {
                    if (!useFallback && upgradedUrl != url) {
                        useFallback = true
                    }
                },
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

fun artistNavigationArg(artist: Artist): String? {
    val cleanId = artist.id?.trim()?.takeIf { it.isNotBlank() }
    if (cleanId != null) return cleanId
    val cleanName =
        artist.name.trim().takeIf {
            it.isNotBlank() &&
                !it.equals("YouTube Music", ignoreCase = true) &&
                !it.equals("Unknown Artist", ignoreCase = true)
        }
    return cleanName?.let { "name:$it" }
}

fun navigableArtists(artists: List<Artist>): List<Artist> =
    artists.filter { artistNavigationArg(it) != null }

fun triggerArtistNavigation(
    artists: List<Artist>,
    onOpenArtist: (String) -> Unit,
    onShowPicker: () -> Unit,
) {
    val valid = navigableArtists(artists)
    when {
        valid.size == 1 -> artistNavigationArg(valid.first())?.let(onOpenArtist)
        valid.size > 1 -> onShowPicker()
    }
}

@Composable
fun ArtistPickerDialog(
    artists: List<Artist>,
    onDismiss: () -> Unit,
    onSelectArtist: (String) -> Unit,
) {
    val mono = LocalMonochrome.current
    val valid = remember(artists) { navigableArtists(artists) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = mono.surfaceElevated,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Artists",
                style = MaterialTheme.typography.titleLarge,
                color = mono.inkPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                valid.forEach { artist ->
                    val arg = artistNavigationArg(artist) ?: return@forEach
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mono.surface,
                        border = BorderStroke(0.6.dp, mono.hairline),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDismiss()
                                    onSelectArtist(arg)
                                },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = mono.inkPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = mono.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = mono.inkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", style = MaterialTheme.typography.labelLarge, color = mono.inkSecondary)
            }
        },
    )
}

@Composable
fun SongListRow(
    song: SongItem,
    isPlaying: Boolean,
    isLiked: Boolean = false,
    badgeText: String? = null,
    downloadProgress: DownloadProgress? = null,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.2f)
    var menuExpanded by remember { mutableStateOf(false) }
    var showArtistPicker by remember { mutableStateOf(false) }
    val validArtists = remember(song.artists) { navigableArtists(song.artists) }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenArtist != null && validArtists.isNotEmpty()) {
                        Text(
                            text = artistLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        triggerArtistNavigation(
                                            artists = validArtists,
                                            onOpenArtist = onOpenArtist,
                                            onShowPicker = { showArtistPicker = true },
                                        )
                                    },
                        )
                    } else {
                        Text(
                            text = artistLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (durationLabel.isNotEmpty()) {
                        Text(
                            text = durationLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkMuted,
                            maxLines = 1,
                        )
                    }
                }
                if (!badgeText.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Surface(
                        shape = CircleShape,
                        color = mono.surfaceElevated,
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

            if (onPlayNext != null || onAddToPlaylist != null || (onOpenArtist != null && validArtists.isNotEmpty())) {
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
                        if (onOpenArtist != null && validArtists.isNotEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (validArtists.size > 1) "View artists" else "Go to artist",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mono.inkPrimary,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = mono.inkPrimary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    triggerArtistNavigation(
                                        artists = validArtists,
                                        onOpenArtist = onOpenArtist,
                                        onShowPicker = { showArtistPicker = true },
                                    )
                                },
                            )
                        }
                    }
                }
            }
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

val PresetGenres =
    listOf(
        "Pop",
        "Hip-Hop / Rap",
        "R&B / Soul",
        "Rock",
        "Lo-Fi & Chill",
        "Electronic",
        "Indie",
        "Bollywood",
        "Classical",
        "Jazz",
        "Acoustic",
        "Workout",
    )

@Composable
fun GenreSelectorGrid(
    selectedGenres: Set<String>,
    onToggleGenre: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        PresetGenres.forEach { genre ->
            val selected = genre in selectedGenres
            MonochromePillButton(
                text = genre,
                filled = selected,
                onClick = { onToggleGenre(genre) },
            )
        }
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
) {
    val mono = LocalMonochrome.current
    val transition = rememberInfiniteTransition(label = "monoShimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "shimmerShift",
    )
    val highlight = mono.inkPrimary.copy(alpha = if (mono.isDark) 0.10f else 0.07f)
    val brush =
        Brush.linearGradient(
            colors = listOf(mono.surfaceElevated, highlight, mono.surfaceElevated),
            start = Offset(shift, 0f),
            end = Offset(shift + 320f, 180f),
        )
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(brush),
    )
}

@Composable
fun HomeLoadingSkeleton(modifier: Modifier = Modifier) {
    val cardScale = LocalUiScale.current.coerceIn(0.92f, 1.2f)
    val artSize = 112.dp * cardScale
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(2) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerBox(
                    modifier = Modifier.padding(horizontal = 16.dp).width(140.dp).height(16.dp),
                    cornerRadius = 6.dp,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    userScrollEnabled = false,
                ) {
                    items(4) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerBox(modifier = Modifier.size(artSize), cornerRadius = 12.dp)
                            ShimmerBox(modifier = Modifier.width(artSize * 0.85f).height(12.dp), cornerRadius = 5.dp)
                            ShimmerBox(modifier = Modifier.width(artSize * 0.55f).height(10.dp), cornerRadius = 5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrackListSkeleton(
    rowCount: Int = 6,
    modifier: Modifier = Modifier,
) {
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.2f)
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(rowCount) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(modifier = Modifier.size(40.dp * scale), cornerRadius = 8.dp)
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.72f).height(13.dp), cornerRadius = 5.dp)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(10.dp), cornerRadius = 5.dp)
                }
            }
        }
    }
}

fun formatAudioFormatBadge(mimeType: String): String {
    val lower = mimeType.lowercase()
    return when {
        lower.contains("mp4") || lower.contains("m4a") || lower.contains("aac") -> "M4A Audio"
        lower.contains("webm") || lower.contains("opus") -> "Opus Audio"
        lower.contains("ogg") -> "Ogg Audio"
        lower.contains("flac") -> "FLAC Audio"
        lower.isNotBlank() -> "Audio"
        else -> "Offline Audio"
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}
