package com.elegance.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elegance.music.data.preferences.ThemeMode

@Immutable
data class MonochromePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val hairline: Color,
    val accentBg: Color,
    val accentFg: Color,
)

private val PureDarkPalette =
    MonochromePalette(
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF090909),
        surfaceElevated = Color(0xFF111111),
        surfaceGlass = Color(0xEB111111),
        inkPrimary = Color(0xFFFFFFFF),
        inkSecondary = Color(0xFFA0A0A4),
        inkMuted = Color(0xFF606064),
        hairline = Color(0xFF222222),
        accentBg = Color(0xFFFFFFFF),
        accentFg = Color(0xFF000000),
    )

private val CrispLightPalette =
    MonochromePalette(
        isDark = false,
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFAFAFA),
        surfaceElevated = Color(0xFFF3F3F4),
        surfaceGlass = Color(0xF0F5F5F6),
        inkPrimary = Color(0xFF000000),
        inkSecondary = Color(0xFF666668),
        inkMuted = Color(0xFF9E9EA2),
        hairline = Color(0xFFE4E4E6),
        accentBg = Color(0xFF000000),
        accentFg = Color(0xFFFFFFFF),
    )

val LocalMonochrome = staticCompositionLocalOf { PureDarkPalette }
val LocalUiScale = compositionLocalOf { 1.0f }

private fun TextStyle.scaledBy(scale: Float): TextStyle =
    copy(
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale,
    )

private val BaseTypography =
    Typography(
        displaySmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.45).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                letterSpacing = (-0.3).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.2).sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                letterSpacing = (-0.1).sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                letterSpacing = 0.05.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                letterSpacing = 0.2.sp,
            ),
    )

private fun scaledTypography(scale: Float): Typography =
    Typography(
        displaySmall = BaseTypography.displaySmall.scaledBy(scale),
        headlineMedium = BaseTypography.headlineMedium.scaledBy(scale),
        titleLarge = BaseTypography.titleLarge.scaledBy(scale),
        titleMedium = BaseTypography.titleMedium.scaledBy(scale),
        titleSmall = BaseTypography.titleSmall.scaledBy(scale),
        bodyLarge = BaseTypography.bodyLarge.scaledBy(scale),
        bodyMedium = BaseTypography.bodyMedium.scaledBy(scale),
        bodySmall = BaseTypography.bodySmall.scaledBy(scale),
        labelLarge = BaseTypography.labelLarge.scaledBy(scale),
        labelMedium = BaseTypography.labelMedium.scaledBy(scale),
        labelSmall = BaseTypography.labelSmall.scaledBy(scale),
    )

private val EleganceShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(22.dp),
    )

@Composable
fun EleganceTheme(
    themeMode: ThemeMode = ThemeMode.PURE_BLACK,
    uiScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val clampedScale = uiScale.coerceIn(0.85f, 1.35f)
    val typography = remember(clampedScale) { scaledTypography(clampedScale) }
    val systemDark = isSystemInDarkTheme()
    val useDark =
        when (themeMode) {
            ThemeMode.PURE_BLACK -> true
            ThemeMode.CRISP_WHITE -> false
            ThemeMode.SYSTEM -> systemDark
        }

    val palette = if (useDark) PureDarkPalette else CrispLightPalette
    val colorScheme =
        if (useDark) {
            darkColorScheme(
                primary = palette.accentBg,
                onPrimary = palette.accentFg,
                secondary = palette.inkSecondary,
                onSecondary = palette.background,
                background = palette.background,
                onBackground = palette.inkPrimary,
                surface = palette.surface,
                onSurface = palette.inkPrimary,
                surfaceVariant = palette.surfaceElevated,
                onSurfaceVariant = palette.inkSecondary,
                outline = palette.hairline,
            )
        } else {
            lightColorScheme(
                primary = palette.accentBg,
                onPrimary = palette.accentFg,
                secondary = palette.inkSecondary,
                onSecondary = palette.background,
                background = palette.background,
                onBackground = palette.inkPrimary,
                surface = palette.surface,
                onSurface = palette.inkPrimary,
                surfaceVariant = palette.surfaceElevated,
                onSurfaceVariant = palette.inkSecondary,
                outline = palette.hairline,
            )
        }

    CompositionLocalProvider(
        LocalMonochrome provides palette,
        LocalUiScale provides clampedScale,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = EleganceShapes,
            content = content,
        )
    }
}
