package com.elegance.music.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale

object AppRoute {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val PLAYLISTS = "playlists"
    const val ACCOUNT = "login"
    const val SETTINGS = "settings"
}

/**
 * Always-visible Apple Music / iOS style floating bottom tab capsule paired beside a
 * prominent detached Search orb so navigation and search are never hidden.
 */
@Composable
fun AppleBottomBar(
    currentRoute: String,
    playlistsActive: Boolean = false,
    onSelectHome: () -> Unit,
    onSelectLibrary: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenSearch: () -> Unit,
    onReportNavBounds: (Rect) -> Unit = {},
    onReportSearchBounds: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.88f, 1.18f)
    val searchSelected = currentRoute == AppRoute.SEARCH

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier =
                Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords -> onReportNavBounds(coords.boundsInRoot()) },
            shape = CircleShape,
            color = mono.surfaceGlass,
            border = BorderStroke(0.6.dp, mono.hairline),
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppleTabItem(
                    label = "Home",
                    icon = Icons.Rounded.Home,
                    selected = !playlistsActive && currentRoute == AppRoute.HOME,
                    scale = scale,
                    onClick = onSelectHome,
                    modifier = Modifier.weight(1f),
                )
                AppleTabItem(
                    label = "Library",
                    icon = Icons.Rounded.LibraryMusic,
                    selected = !playlistsActive && currentRoute == AppRoute.LIBRARY,
                    scale = scale,
                    onClick = onSelectLibrary,
                    modifier = Modifier.weight(1f),
                )
                AppleTabItem(
                    label = "Playlists",
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    selected = playlistsActive || currentRoute == AppRoute.PLAYLISTS,
                    scale = scale,
                    onClick = onOpenPlaylists,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Surface(
            modifier =
                Modifier
                    .size(52.dp * scale)
                    .onGloballyPositioned { coords -> onReportSearchBounds(coords.boundsInRoot()) }
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSearch),
            shape = CircleShape,
            color = if (searchSelected) mono.accentBg else mono.surfaceGlass,
            border = if (searchSelected) null else BorderStroke(0.6.dp, mono.hairline),
            shadowElevation = 12.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (searchSelected) mono.accentFg else mono.inkPrimary,
                    modifier = Modifier.size(21.dp * scale),
                )
            }
        }
    }
}

@Composable
private fun AppleTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) mono.accentBg else Color.Transparent,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp * scale, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) mono.accentFg else mono.inkPrimary,
                modifier = Modifier.size(18.dp * scale),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) mono.accentFg else mono.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
