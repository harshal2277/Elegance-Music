package com.elegance.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.elegance.music.data.preferences.AppSettings
import com.elegance.music.data.preferences.AudioQuality
import com.elegance.music.data.preferences.ThemeMode
import com.elegance.music.data.preferences.UserSession
import com.elegance.music.ui.components.GenreSelectorGrid
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.components.UiScaleControl
import com.elegance.music.ui.components.rememberBottomBarClearance
import com.elegance.music.ui.theme.LocalMonochrome

@Composable
fun SettingsScreen(
    settings: AppSettings,
    session: UserSession,
    onSetDisplayName: (String) -> Unit,
    onSetPreferredGenres: (Set<String>) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetAudioQuality: (AudioQuality) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onOpenAccount: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onReplayCoachTour: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val mono = LocalMonochrome.current
    val bottomClearance = rememberBottomBarClearance()
    var cacheCleared by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(settings.displayName) }
    LaunchedEffect(settings.displayName) {
        nameDraft = settings.displayName
    }
    val activeGreetingName = settings.displayName.ifBlank { session.accountName }.trim()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = bottomClearance, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = mono.inkPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text("Settings", style = MaterialTheme.typography.displaySmall, color = mono.inkPrimary)
                        if (activeGreetingName.isNotBlank()) {
                            Text(
                                text = "Signed in profile · $activeGreetingName",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.6.dp, mono.hairline),
                ) {
                    Text(
                        text = "ALPHA RELEASE",
                        style = MaterialTheme.typography.labelSmall,
                        color = mono.inkSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }

        item {
            SettingsCard("Profile & Music Taste") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Display Name", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = mono.inkPrimary),
                            placeholder = {
                                Text("Your name", style = MaterialTheme.typography.bodyLarge, color = mono.inkMuted)
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onSetDisplayName(nameDraft.trim()) }),
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = mono.inkPrimary,
                                    unfocusedBorderColor = mono.hairline,
                                    cursorColor = mono.inkPrimary,
                                ),
                            modifier = Modifier.weight(1f),
                        )
                        if (nameDraft.trim() != settings.displayName) {
                            Spacer(Modifier.width(8.dp))
                            MonochromePillButton("Save", filled = true) {
                                onSetDisplayName(nameDraft.trim())
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = mono.hairline)

                    Text("Favorite Genres", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                    GenreSelectorGrid(
                        selectedGenres = settings.preferredGenres,
                        onToggleGenre = { genre ->
                            val updated =
                                if (genre in settings.preferredGenres) settings.preferredGenres - genre
                                else settings.preferredGenres + genre
                            onSetPreferredGenres(updated)
                        },
                    )
                }
            }
        }

        item {
            SettingsCard("YouTube Account") {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAccount),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (session.isLoggedIn) session.accountName.ifBlank { "Connected" } else "Not signed in",
                            style = MaterialTheme.typography.titleMedium,
                            color = mono.inkPrimary,
                        )
                        Text(
                            text = if (session.isLoggedIn) session.accountEmail.ifBlank { "Tap to manage account" } else "Sign in to sync your YouTube Music library",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mono.inkSecondary,
                        )
                    }
                    MonochromePillButton(
                        text = if (session.isLoggedIn) "Manage" else "Sign In",
                        filled = !session.isLoggedIn,
                        onClick = onOpenAccount,
                    )
                }
            }
        }

        item {
            SettingsCard("Appearance · Monochrome") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        MonochromePillButton(
                            text = mode.label,
                            filled = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard("UI & Font Size") {
                UiScaleControl(
                    uiScale = settings.uiScale,
                    onScaleChange = onSetUiScale,
                )
            }
        }

        item {
            SettingsCard("Playback") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Stream Quality", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AudioQuality.entries.forEach { quality ->
                            MonochromePillButton(
                                text = quality.name.lowercase().replaceFirstChar { it.uppercase() },
                                filled = settings.audioQuality == quality,
                                onClick = { onSetAudioQuality(quality) },
                            )
                        }
                    }
                    ToggleRow(
                        title = "Skip silence",
                        subtitle = "Trim silent gaps between audio segments",
                        checked = settings.skipSilence,
                        onCheckedChange = onSetSkipSilence,
                    )
                }
            }
        }

        item {
            SettingsCard("Downloads & Storage") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Offline downloads save audio-only (M4A / Opus) streams rather than full MP4 video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.inkSecondary,
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = mono.hairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Media & Artwork Cache", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                            Text(
                                text = if (cacheCleared) "Cache cleared" else "Free up cached streams and thumbnails",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                            )
                        }
                        MonochromePillButton("Clear", filled = false) {
                            onClearCache()
                            cacheCleared = true
                        }
                    }
                }
            }
        }

        item {
            SettingsCard("Welcome & Spotlight Tour") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Onboarding & Genres", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                            Text(
                                text = "Revisit sign-in, genres, theme, and UI scale setup",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                            )
                        }
                        MonochromePillButton("Open Guide", filled = false, onClick = onReplayOnboarding)
                    }
                    if (onReplayCoachTour != null) {
                        HorizontalDivider(thickness = 0.6.dp, color = mono.hairline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("UI Spotlight Tour", style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
                                Text(
                                    text = "Highlight Search, Downloads, and bottom bar on Home",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mono.inkSecondary,
                                )
                            }
                            MonochromePillButton("Show Tour", filled = false, onClick = onReplayCoachTour)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val mono = LocalMonochrome.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = mono.surfaceElevated,
        border = BorderStroke(0.6.dp, mono.hairline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = mono.inkSecondary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val mono = LocalMonochrome.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = mono.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = mono.inkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = mono.accentFg,
                    checkedTrackColor = mono.accentBg,
                    uncheckedThumbColor = mono.inkSecondary,
                    uncheckedTrackColor = mono.surface,
                    uncheckedBorderColor = mono.hairline,
                ),
        )
    }
}
