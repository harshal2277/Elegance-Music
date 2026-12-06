package com.elegance.music.ui.screens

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.music.data.preferences.ThemeMode
import com.elegance.music.ui.components.UiScaleControl
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.theme.LocalUiScale

@Composable
fun OnboardingScreen(
    selectedTheme: ThemeMode,
    selectedUiScale: Float,
    onSelectTheme: (ThemeMode) -> Unit,
    onChangeUiScale: (Float) -> Unit,
    onContinue: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val scale = LocalUiScale.current.coerceIn(0.9f, 1.2f)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(mono.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = mono.accentBg,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = mono.accentFg,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = "Welcome to Elegance",
                    style = MaterialTheme.typography.displaySmall,
                    color = mono.inkPrimary,
                )
                Text(
                    text = "Pick your monochrome look and comfortable text size. Everything updates live.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = mono.inkSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "APPEARANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.inkSecondary,
                )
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

        HorizontalDivider(thickness = 0.6.dp, color = mono.hairline)

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(mono.background)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().clip(CircleShape).clickable(onClick = onContinue),
                shape = CircleShape,
                color = mono.accentBg,
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp * scale),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Continue",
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
