package com.elegance.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class SpotlightStep(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val isRoundCutout: Boolean,
) {
    SEARCH(
        title = "Search Music & Podcasts",
        description = "Tap the Search button anytime to find songs, albums, artists, or podcasts.",
        icon = Icons.Rounded.Search,
        isRoundCutout = true,
    ),
    DOWNLOAD(
        title = "Download Music Offline",
        description = "Tap here for saved offline tracks, or tap ↓ next to any song or playlist to download audio-only (M4A/Opus).",
        icon = Icons.Rounded.Download,
        isRoundCutout = true,
    ),
    BOTTOM_NAV(
        title = "Always-Visible Bottom Bar",
        description = "Switch between Home, Library, and your Queue & Playlists right at the bottom without hidden menus.",
        icon = Icons.Rounded.Home,
        isRoundCutout = false,
    ),
}

/**
 * Interactive coach-mark overlay that darkens the live Home screen while punching a crisp
 * transparent spotlight cutout over each highlighted control, with a compact bottom Skip button.
 */
@Composable
fun SpotlightCoachOverlay(
    step: SpotlightStep,
    targetBounds: Map<SpotlightStep, Rect>,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val density = LocalDensity.current
    val steps = SpotlightStep.entries
    val stepIndex = steps.indexOf(step)
    val isLastStep = stepIndex == steps.lastIndex

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 8.dp.toPx() }

        val rawRect =
            targetBounds[step]
                ?: when (step) {
                    SpotlightStep.SEARCH ->
                        Rect(
                            left = screenWidthPx - with(density) { 74.dp.toPx() },
                            top = screenHeightPx - with(density) { 84.dp.toPx() },
                            right = screenWidthPx - with(density) { 12.dp.toPx() },
                            bottom = screenHeightPx - with(density) { 22.dp.toPx() },
                        )
                    SpotlightStep.DOWNLOAD ->
                        Rect(
                            left = screenWidthPx - with(density) { 142.dp.toPx() },
                            top = with(density) { 42.dp.toPx() },
                            right = screenWidthPx - with(density) { 98.dp.toPx() },
                            bottom = with(density) { 86.dp.toPx() },
                        )
                    SpotlightStep.BOTTOM_NAV ->
                        Rect(
                            left = with(density) { 12.dp.toPx() },
                            top = screenHeightPx - with(density) { 84.dp.toPx() },
                            right = screenWidthPx - with(density) { 82.dp.toPx() },
                            bottom = screenHeightPx - with(density) { 20.dp.toPx() },
                        )
                }

        val targetLeft = (rawRect.left - padPx).coerceAtLeast(0f)
        val targetTop = (rawRect.top - padPx).coerceAtLeast(0f)
        val targetRight = (rawRect.right + padPx).coerceAtMost(screenWidthPx)
        val targetBottom = (rawRect.bottom + padPx).coerceAtMost(screenHeightPx)
        val targetCorner =
            if (step.isRoundCutout) maxOf(targetRight - targetLeft, targetBottom - targetTop) / 2f
            else with(density) { 28.dp.toPx() }

        val animSpec = tween<Float>(durationMillis = 360, easing = FastOutSlowInEasing)
        val animLeft by animateFloatAsState(targetValue = targetLeft, animationSpec = animSpec, label = "spotLeft")
        val animTop by animateFloatAsState(targetValue = targetTop, animationSpec = animSpec, label = "spotTop")
        val animRight by animateFloatAsState(targetValue = targetRight, animationSpec = animSpec, label = "spotRight")
        val animBottom by animateFloatAsState(targetValue = targetBottom, animationSpec = animSpec, label = "spotBottom")
        val animCorner by animateFloatAsState(targetValue = targetCorner, animationSpec = animSpec, label = "spotCorner")

        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.80f))
            val cutoutW = (animRight - animLeft).coerceAtLeast(1f)
            val cutoutH = (animBottom - animTop).coerceAtLeast(1f)
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(animLeft, animTop),
                size = Size(cutoutW, cutoutH),
                cornerRadius = CornerRadius(animCorner, animCorner),
                blendMode = BlendMode.Clear,
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.88f),
                topLeft = Offset(animLeft, animTop),
                size = Size(cutoutW, cutoutH),
                cornerRadius = CornerRadius(animCorner, animCorner),
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }

        val isBottomTarget = rawRect.center.y > screenHeightPx * 0.5f
        val topCardOffsetDp = with(density) { (targetBottom + with(density) { 16.dp.toPx() }).toDp() }
        val bottomSpotReserveDp by animateDpAsState(
            targetValue =
                if (isBottomTarget) {
                    (with(density) { (screenHeightPx - targetTop).toDp() } + 16.dp).coerceAtLeast(92.dp)
                } else {
                    18.dp
                },
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "bottomSpotReserve",
        )

        val cardModifier =
            if (isBottomTarget) {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = bottomSpotReserveDp + 44.dp)
            } else {
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp)
                    .padding(top = topCardOffsetDp)
            }

        AnimatedContent(
            targetState = step,
            modifier = cardModifier,
            transitionSpec = {
                fadeIn(tween(240)) togetherWith fadeOut(tween(180))
            },
            label = "spotlightCard",
        ) { activeStep ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF141416),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                shadowElevation = 16.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(30.dp),
                            shape = CircleShape,
                            color = Color.White,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = activeStep.icon,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeStep.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text(
                                text = "${steps.indexOf(activeStep) + 1} of ${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA0A0A4),
                            )
                        }
                    }

                    Text(
                        text = activeStep.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFD8D8DC),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable(onClick = onNext),
                            shape = CircleShape,
                            color = Color.White,
                        ) {
                            Text(
                                text = if (isLastStep) "Done" else "Next",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        // Compact Skip button docked near the bottom, shifted cleanly clear of bottom spotlight targets
        Surface(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isBottomTarget) bottomSpotReserveDp else 18.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkip),
            shape = CircleShape,
            color = Color(0xCC1C1C1E),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f)),
        ) {
            Text(
                text = "Skip",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}
