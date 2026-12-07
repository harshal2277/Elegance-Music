package com.elegance.music.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(name = "elegance_settings")

enum class AudioQuality(val label: String) {
    AUTO("Auto"),
    HIGH("High (Best Available)"),
    LOW("Low (Data Saver)"),
}

enum class ThemeMode(val label: String) {
    PURE_BLACK("Pure Black"),
    CRISP_WHITE("Crisp White"),
    SYSTEM("Follow System"),
}

data class UserSession(
    val cookie: String = "",
    val visitorData: String = "",
    val dataSyncId: String = "",
    val accountName: String = "",
    val accountEmail: String = "",
    val accountHandle: String = "",
    val avatarUrl: String = "",
) {
    val isLoggedIn: Boolean
        get() = cookie.isNotBlank()
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.PURE_BLACK,
    val audioQuality: AudioQuality = AudioQuality.AUTO,
    val skipSilence: Boolean = false,
    val uiScale: Float = DEFAULT_UI_SCALE,
    val onboardingCompleted: Boolean = false,
    val coachTourCompleted: Boolean = false,
    val displayName: String = "",
    val preferredGenres: Set<String> = emptySet(),
) {
    val clampedUiScale: Float
        get() = clampUiScale(uiScale)

    companion object {
        const val MIN_UI_SCALE = 0.85f
        const val MAX_UI_SCALE = 1.35f
        const val DEFAULT_UI_SCALE = 1.0f

        fun clampUiScale(scale: Float): Float =
            if (scale.isNaN()) DEFAULT_UI_SCALE else scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
    }
}

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val store = context.userDataStore

    private object Keys {
        val COOKIE = stringPreferencesKey("yt_cookie")
        val VISITOR_DATA = stringPreferencesKey("yt_visitor_data")
        val DATA_SYNC_ID = stringPreferencesKey("yt_data_sync_id")
        val ACCOUNT_NAME = stringPreferencesKey("yt_account_name")
        val ACCOUNT_EMAIL = stringPreferencesKey("yt_account_email")
        val ACCOUNT_HANDLE = stringPreferencesKey("yt_account_handle")
        val AVATAR_URL = stringPreferencesKey("yt_avatar_url")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val COACH_TOUR_COMPLETED = booleanPreferencesKey("coach_tour_completed")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val PREFERRED_GENRES = stringSetPreferencesKey("preferred_genres")
    }

    val sessionFlow: Flow<UserSession> =
        store.data.map { prefs ->
            UserSession(
                cookie = prefs[Keys.COOKIE].orEmpty(),
                visitorData = prefs[Keys.VISITOR_DATA].orEmpty(),
                dataSyncId = prefs[Keys.DATA_SYNC_ID].orEmpty(),
                accountName = prefs[Keys.ACCOUNT_NAME].orEmpty(),
                accountEmail = prefs[Keys.ACCOUNT_EMAIL].orEmpty(),
                accountHandle = prefs[Keys.ACCOUNT_HANDLE].orEmpty(),
                avatarUrl = prefs[Keys.AVATAR_URL].orEmpty(),
            )
        }

    val settingsFlow: Flow<AppSettings> =
        store.data.map { prefs ->
            AppSettings(
                themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "") }
                    .getOrDefault(ThemeMode.PURE_BLACK),
                audioQuality = runCatching { AudioQuality.valueOf(prefs[Keys.AUDIO_QUALITY] ?: "") }
                    .getOrDefault(AudioQuality.AUTO),
                skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
                uiScale = AppSettings.clampUiScale(prefs[Keys.UI_SCALE] ?: AppSettings.DEFAULT_UI_SCALE),
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                coachTourCompleted = prefs[Keys.COACH_TOUR_COMPLETED] ?: false,
                displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
                preferredGenres = prefs[Keys.PREFERRED_GENRES].orEmpty(),
            )
        }

    suspend fun saveSession(session: UserSession) {
        store.edit { prefs ->
            prefs[Keys.COOKIE] = session.cookie
            prefs[Keys.VISITOR_DATA] = session.visitorData
            prefs[Keys.DATA_SYNC_ID] = session.dataSyncId
            prefs[Keys.ACCOUNT_NAME] = session.accountName
            prefs[Keys.ACCOUNT_EMAIL] = session.accountEmail
            prefs[Keys.ACCOUNT_HANDLE] = session.accountHandle
            prefs[Keys.AVATAR_URL] = session.avatarUrl
        }
    }

    suspend fun updateVisitorData(visitorData: String) {
        store.edit { prefs -> prefs[Keys.VISITOR_DATA] = visitorData }
    }

    suspend fun clearSession() {
        store.edit { prefs ->
            prefs.remove(Keys.COOKIE)
            prefs.remove(Keys.DATA_SYNC_ID)
            prefs.remove(Keys.ACCOUNT_NAME)
            prefs.remove(Keys.ACCOUNT_EMAIL)
            prefs.remove(Keys.ACCOUNT_HANDLE)
            prefs.remove(Keys.AVATAR_URL)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        store.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        store.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun setUiScale(scale: Float) {
        store.edit { it[Keys.UI_SCALE] = AppSettings.clampUiScale(scale) }
    }

    suspend fun setDisplayName(name: String) {
        store.edit { it[Keys.DISPLAY_NAME] = name.trim() }
    }

    suspend fun setPreferredGenres(genres: Set<String>) {
        val cleaned = genres.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        store.edit { it[Keys.PREFERRED_GENRES] = cleaned }
    }

    suspend fun completeOnboarding(themeMode: ThemeMode, uiScale: Float) {
        completeOnboarding(
            themeMode = themeMode,
            uiScale = uiScale,
            displayName = "",
            preferredGenres = emptySet(),
        )
    }

    suspend fun completeOnboarding(
        themeMode: ThemeMode,
        uiScale: Float,
        displayName: String,
        preferredGenres: Set<String>,
    ) {
        val cleanedGenres = preferredGenres.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        store.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
            prefs[Keys.UI_SCALE] = AppSettings.clampUiScale(uiScale)
            prefs[Keys.DISPLAY_NAME] = displayName.trim()
            prefs[Keys.PREFERRED_GENRES] = cleanedGenres
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun resetOnboarding() {
        store.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = false
            prefs[Keys.COACH_TOUR_COMPLETED] = false
        }
    }

    suspend fun completeCoachTour() {
        store.edit { prefs -> prefs[Keys.COACH_TOUR_COMPLETED] = true }
    }

    suspend fun resetCoachTour() {
        store.edit { prefs -> prefs[Keys.COACH_TOUR_COMPLETED] = false }
    }
}
