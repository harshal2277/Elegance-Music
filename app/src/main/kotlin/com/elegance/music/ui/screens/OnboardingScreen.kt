package com.elegance.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.music.data.preferences.ThemeMode
import com.elegance.music.data.preferences.UserSession
import com.elegance.music.ui.components.GenreSelectorGrid
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.UiScaleControl
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale

@Composable
fun OnboardingScreen(
    session: UserSession,
    displayName: String,
    preferredGenres: Set<String>,
    selectedTheme: ThemeMode,
    selectedUiScale: Float,
    onDisplayNameChange: (String) -> Unit,
    onToggleGenre: (String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onChangeUiScale: (Float) -> Unit,
    onOpenGoogleSignIn: () -> Unit,
    onComplete: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.2f)
    var step by rememberSaveable { mutableIntStateOf(0) }
    var highlightedGuideIndex by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(mono.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (idx <= step) mono.inkPrimary else mono.hairline),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Step ${step + 1} of 4",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                )
                Surface(
                    shape = CircleShape,
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.6.dp, mono.hairline),
                ) {
                    Text(
                        text = "ALPHA RELEASE",
                        style = MaterialTheme.typography.labelSmall,
                        color = mono.inkSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 5 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 5 } + fadeOut())
                }
            },
            label = "onboardingStep",
        ) { currentStep ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (currentStep) {
                    0 -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = mono.accentBg,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = mono.accentFg,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Elegance Alpha",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = mono.inkPrimary,
                                )
                                Text(
                                    text = "Minimal OLED YouTube Music",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mono.inkSecondary,
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = mono.surfaceElevated,
                            border = BorderStroke(0.6.dp, mono.hairline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "YOUR NAME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.inkSecondary,
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = onDisplayNameChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = mono.inkPrimary),
                                    placeholder = {
                                        Text(
                                            text = "How should we greet you?",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = mono.inkMuted,
                                        )
                                    },
                                    colors =
                                        OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = mono.inkPrimary,
                                            unfocusedBorderColor = mono.hairline,
                                            cursorColor = mono.inkPrimary,
                                        ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = mono.surfaceElevated,
                            border = BorderStroke(0.6.dp, mono.hairline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (session.isLoggedIn && session.avatarUrl.isNotBlank()) {
                                        MonochromeArtwork(
                                            url = session.avatarUrl,
                                            contentDescription = session.accountName,
                                            size = 36.dp,
                                            cornerRadius = 18.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            tint = mono.inkPrimary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text =
                                                if (session.isLoggedIn) {
                                                    session.accountName.ifBlank { "Google Account Linked" }
                                                } else {
                                                    "Optional Google Sign-In"
                                                },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = mono.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text =
                                                if (session.isLoggedIn && session.accountEmail.isNotBlank()) {
                                                    session.accountEmail
                                                } else {
                                                    "Streams free without paid subscription"
                                                },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mono.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Text(
                                    text = "YouTube Music plays free with no paid subscription required. Signing in unlocks your name, personal feed, and synced playlists.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mono.inkSecondary,
                                )

                                MonochromePillButton(
                                    text =
                                        if (session.isLoggedIn) "Switch Google Account"
                                        else "Sign in with Google / YouTube",
                                    filled = !session.isLoggedIn,
                                    onClick = onOpenGoogleSignIn,
                                )
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Pick your music taste",
                                style = MaterialTheme.typography.displaySmall,
                                color = mono.inkPrimary,
                            )
                            Text(
                                text = "Your Home starter feed and category distribution begin from these genres and adapt automatically as you listen.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = mono.inkSecondary,
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = mono.surfaceElevated,
                            border = BorderStroke(0.6.dp, mono.hairline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GenreSelectorGrid(
                                    selectedGenres = preferredGenres,
                                    onToggleGenre = onToggleGenre,
                                )
                                Text(
                                    text =
                                        if (preferredGenres.isEmpty()) "Select one or more genres, or skip for general charts."
                                        else "${preferredGenres.size} selected · ${preferredGenres.take(3).joinToString(", ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mono.inkSecondary,
                                )
                            }
                        }
                    }

                    2 -> {
                        val effectiveName = displayName.trim().ifBlank { session.accountName.trim() }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text =
                                    if (effectiveName.isNotBlank()) "Customize your app, $effectiveName"
                                    else "Customize your app",
                                style = MaterialTheme.typography.displaySmall,
                                color = mono.inkPrimary,
                            )
                            Text(
                                text = "Switch between pure OLED black and crisp white, and dial in your comfortable text scale.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = mono.inkSecondary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ThemeChoiceCard(
                                title = "Dark Mode",
                                subtitle = "Pure Black #000000",
                                previewBg = Color(0xFF000000),
                                previewCard = Color(0xFF141416),
                                previewInk = Color(0xFFFFFFFF),
                                selected = selectedTheme == ThemeMode.PURE_BLACK,
                                onClick = { onSelectTheme(ThemeMode.PURE_BLACK) },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeChoiceCard(
                                title = "White Mode",
                                subtitle = "Crisp White #FFFFFF",
                                previewBg = Color(0xFFFFFFFF),
                                previewCard = Color(0xFFF2F2F5),
                                previewInk = Color(0xFF000000),
                                selected = selectedTheme == ThemeMode.CRISP_WHITE,
                                onClick = { onSelectTheme(ThemeMode.CRISP_WHITE) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = mono.surfaceElevated,
                            border = BorderStroke(0.6.dp, mono.hairline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UiScaleControl(
                                    uiScale = selectedUiScale,
                                    onScaleChange = onChangeUiScale,
                                )
                                HorizontalDivider(thickness = 0.6.dp, color = mono.hairline)
                                Text(
                                    text = "LIVE PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.inkSecondary,
                                )
                                SamplePreviewRow(scale = scale)
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Quick UI guide",
                                style = MaterialTheme.typography.displaySmall,
                                color = mono.inkPrimary,
                            )
                            Text(
                                text = "Tap any card to highlight how navigation, search, lyrics, and audio-only downloads work.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = mono.inkSecondary,
                            )
                        }

                        val guideItems =
                            listOf(
                                Triple(
                                    Icons.Rounded.Home,
                                    "Bottom Tab Capsule (Home · Library · Playlists)",
                                    "Always docked at the bottom. Tap Playlists anytime to open your queue, playlists, and offline downloads.",
                                ),
                                Triple(
                                    Icons.Rounded.Search,
                                    "Detached Always-Visible Search Orb",
                                    "1-tap circular Search button right beside the bottom tabs so finding tracks never hides behind menus.",
                                ),
                                Triple(
                                    Icons.Rounded.Lyrics,
                                    "Mini-Player & Full-Screen Lyrics",
                                    "Tap the floating Now Playing capsule for crisp high-res artwork, tap-to-seek lyrics, and queue controls.",
                                ),
                                Triple(
                                    Icons.Rounded.Download,
                                    "Audio-Only Offline Downloads (↓)",
                                    "Saves lightweight M4A / Opus audio streams (never bulky MP4 video) with live progress rings.",
                                ),
                            )

                        guideItems.forEachIndexed { idx, (icon, title, detail) ->
                            GuideFeatureCard(
                                icon = icon,
                                title = title,
                                detail = detail,
                                selected = highlightedGuideIndex == idx,
                                onClick = { highlightedGuideIndex = idx },
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = mono.hairline)

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(mono.background)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                Surface(
                    modifier = Modifier.clip(CircleShape).clickable { step-- },
                    shape = CircleShape,
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.6.dp, mono.hairline),
                ) {
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.titleMedium,
                        color = mono.inkPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp * scale),
                    )
                }
            }

            val primaryLabel =
                when (step) {
                    0 -> "Get Started"
                    1 -> if (preferredGenres.isEmpty()) "Skip for Now" else "Continue"
                    2 -> "Continue"
                    else -> "Start Listening"
                }

            Surface(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable {
                            if (step < 3) step++
                            else onComplete()
                        },
                shape = CircleShape,
                color = mono.accentBg,
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp * scale),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = mono.accentFg,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideFeatureCard(
    icon: ImageVector,
    title: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = mono.surfaceElevated,
        border =
            BorderStroke(
                width = if (selected) 1.4.dp else 0.6.dp,
                color = if (selected) mono.inkPrimary else mono.hairline,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = if (selected) mono.accentBg else mono.surface,
                border = if (selected) null else BorderStroke(0.6.dp, mono.hairline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) mono.accentFg else mono.inkPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = mono.inkPrimary,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.inkSecondary,
                )
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    title: String,
    subtitle: String,
    previewBg: Color,
    previewCard: Color,
    previewInk: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = mono.surfaceElevated,
        border =
            BorderStroke(
                width = if (selected) 1.5.dp else 0.6.dp,
                color = if (selected) mono.inkPrimary else mono.hairline,
            ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(9.dp),
                color = previewBg,
                border = BorderStroke(0.6.dp, mono.hairline),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .width(34.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(previewInk),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(previewInk),
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(18.dp),
                        shape = RoundedCornerShape(5.dp),
                        color = previewCard,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(previewInk.copy(alpha = 0.7f)),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .width(42.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(previewInk.copy(alpha = 0.45f)),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = title,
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
                if (selected) {
                    Surface(
                        modifier = Modifier.size(18.dp),
                        shape = CircleShape,
                        color = mono.accentBg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = mono.accentFg,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SamplePreviewRow(scale: Float) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = mono.surface,
        border = BorderStroke(0.6.dp, mono.hairline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(40.dp * scale),
                shape = RoundedCornerShape(8.dp),
                color = mono.surfaceElevated,
                border = BorderStroke(0.6.dp, mono.hairline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = mono.inkPrimary,
                        modifier = Modifier.size(18.dp * scale),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Midnight Echoes",
                    style = MaterialTheme.typography.titleMedium,
                    color = mono.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Studio Session · 3:42",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = mono.inkPrimary,
                modifier = Modifier.size(15.dp * scale),
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                modifier = Modifier.size(26.dp * scale),
                shape = CircleShape,
                color = mono.accentBg,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = mono.accentFg,
                        modifier = Modifier.size(15.dp * scale),
                    )
                }
            }
        }
    }
}
