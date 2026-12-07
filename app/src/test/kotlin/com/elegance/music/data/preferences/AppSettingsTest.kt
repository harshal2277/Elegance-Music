package com.elegance.music.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun defaultSettings_haveExpectedInitialValues() {
        val settings = AppSettings()
        assertEquals(ThemeMode.PURE_BLACK, settings.themeMode)
        assertEquals(AudioQuality.AUTO, settings.audioQuality)
        assertFalse(settings.skipSilence)
        assertEquals(1.0f, settings.uiScale, 0.0001f)
        assertFalse(settings.onboardingCompleted)
        assertFalse(settings.coachTourCompleted)
        assertEquals("", settings.displayName)
        assertTrue(settings.preferredGenres.isEmpty())
    }

    @Test
    fun customProfileSettings_storeDisplayNameAndPreferredGenres() {
        val genres = setOf("Pop", "Lo-Fi & Chill", "Jazz")
        val settings =
            AppSettings(
                displayName = "Ava",
                preferredGenres = genres,
                onboardingCompleted = true,
                coachTourCompleted = true,
            )
        assertEquals("Ava", settings.displayName)
        assertEquals(genres, settings.preferredGenres)
        assertTrue(settings.onboardingCompleted)
        assertTrue(settings.coachTourCompleted)
    }

    @Test
    fun clampUiScale_clampsLowerUpperAndSpecialFloatBoundaries() {
        assertEquals(0.85f, AppSettings.clampUiScale(0.50f), 0.0001f)
        assertEquals(0.85f, AppSettings.clampUiScale(0.849f), 0.0001f)
        assertEquals(0.85f, AppSettings.clampUiScale(0.85f), 0.0001f)
        assertEquals(1.00f, AppSettings.clampUiScale(1.00f), 0.0001f)
        assertEquals(1.30f, AppSettings.clampUiScale(1.30f), 0.0001f)
        assertEquals(1.35f, AppSettings.clampUiScale(1.35f), 0.0001f)
        assertEquals(1.35f, AppSettings.clampUiScale(1.351f), 0.0001f)
        assertEquals(1.35f, AppSettings.clampUiScale(2.50f), 0.0001f)
        assertEquals(0.85f, AppSettings.clampUiScale(Float.NEGATIVE_INFINITY), 0.0001f)
        assertEquals(1.35f, AppSettings.clampUiScale(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(1.00f, AppSettings.clampUiScale(Float.NaN), 0.0001f)
    }

    @Test
    fun clampedUiScaleProperty_clampsOutOfRangeValues() {
        assertEquals(0.85f, AppSettings(uiScale = 0.2f).clampedUiScale, 0.0001f)
        assertEquals(1.15f, AppSettings(uiScale = 1.15f).clampedUiScale, 0.0001f)
        assertEquals(1.35f, AppSettings(uiScale = 3.0f).clampedUiScale, 0.0001f)
    }
}
