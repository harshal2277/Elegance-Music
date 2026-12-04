package com.elegance.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elegance.music.ui.theme.LocalMonochrome

enum class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home),
    SEARCH("search", "Search", Icons.Rounded.Search),
    LIBRARY("library", "Library", Icons.Rounded.LibraryMusic),
    PLAYLISTS("playlists", "Playlists", Icons.AutoMirrored.Rounded.QueueMusic),
    ACCOUNT("login", "Account", Icons.Rounded.AccountCircle),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings),
}

/**
 * Detached floating capsule sidebar that smoothly collapses into an ultra-slim bottom-left
 * edge handle just above the dock so screen content and centered messages stay unobstructed.
 */
@Composable
fun FloatingSidebar(
    currentRoute: String,
    expanded: Boolean,
    isLoggedIn: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectDestination: (NavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    val leftCorner by animateDpAsState(
        targetValue = if (expanded) 16.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebarLeftCorner",
    )
    val rightCorner by animateDpAsState(
        targetValue = if (expanded) 16.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebarRightCorner",
    )

    Surface(
        modifier = modifier,
        shape =
            RoundedCornerShape(
                topStart = leftCorner,
                bottomStart = leftCorner,
                topEnd = rightCorner,
                bottomEnd = rightCorner,
            ),
        color = mono.surfaceGlass,
        border = BorderStroke(0.6.dp, mono.hairline),
        shadowElevation = 8.dp,
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "floatingSidebar",
        ) { isExpanded ->
            if (!isExpanded) {
                Box(
                    modifier =
                        Modifier
                            .clickable(onClick = onToggleExpanded)
                            .padding(start = 3.dp, end = 5.dp, top = 9.dp, bottom = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open navigation",
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.width(126.dp).padding(horizontal = 7.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleExpanded)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Hide sidebar",
                            tint = mono.inkSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Hide",
                            style = MaterialTheme.typography.labelSmall,
                            color = mono.inkSecondary,
                        )
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = mono.hairline,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )

                    NavDestination.entries.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label =
                            if (dest == NavDestination.ACCOUNT && isLoggedIn) "YT Linked"
                            else dest.label

                        Surface(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDestination(dest) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) mono.accentBg else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = label,
                                    tint = if (selected) mono.accentFg else mono.inkPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) mono.accentFg else mono.inkPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
