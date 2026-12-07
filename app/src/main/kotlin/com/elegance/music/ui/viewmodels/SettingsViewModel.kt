package com.elegance.music.ui.viewmodels

import android.content.Context
import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.datasource.cache.SimpleCache
import com.elegance.innertube.YouTube
import com.elegance.music.data.preferences.AppSettings
import com.elegance.music.data.preferences.AudioQuality
import com.elegance.music.data.preferences.ThemeMode
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.preferences.UserSession
import com.elegance.music.data.remote.StreamResolver
import com.elegance.music.di.PlayerCache
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferences,
    private val streamResolver: StreamResolver,
    @PlayerCache private val playerCache: SimpleCache,
) : ViewModel() {

    val session: StateFlow<UserSession> =
        userPreferences.sessionFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSession())

    val settingsFlow: Flow<AppSettings> = userPreferences.settingsFlow

    val settingsState: StateFlow<AppSettings?> =
        userPreferences.settingsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> =
        userPreferences.settingsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPreferences.setThemeMode(mode) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch { userPreferences.setAudioQuality(quality) }
    }

    fun setSkipSilence(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setSkipSilence(enabled) }
    }

    fun setUiScale(scale: Float) {
        viewModelScope.launch { userPreferences.setUiScale(scale) }
    }

    fun setDisplayName(name: String) {
        viewModelScope.launch { userPreferences.setDisplayName(name) }
    }

    fun setPreferredGenres(genres: Set<String>) {
        viewModelScope.launch { userPreferences.setPreferredGenres(genres) }
    }

    fun completeOnboarding(themeMode: ThemeMode, uiScale: Float) {
        viewModelScope.launch { userPreferences.completeOnboarding(themeMode, uiScale) }
    }

    fun completeOnboarding(
        themeMode: ThemeMode,
        uiScale: Float,
        displayName: String,
        preferredGenres: Set<String>,
    ) {
        viewModelScope.launch {
            userPreferences.completeOnboarding(themeMode, uiScale, displayName, preferredGenres)
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch { userPreferences.resetOnboarding() }
    }

    fun completeCoachTour() {
        viewModelScope.launch { userPreferences.completeCoachTour() }
    }

    fun resetCoachTour() {
        viewModelScope.launch { userPreferences.resetCoachTour() }
    }

    fun saveSession(session: UserSession) {
        viewModelScope.launch {
            userPreferences.saveSession(session)
            YouTube.cookie = session.cookie
            YouTube.visitorData = session.visitorData.takeIf { it.isNotBlank() }
            YouTube.dataSyncId = session.dataSyncId.takeIf { it.isNotBlank() }
            streamResolver.onSessionChanged()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            userPreferences.clearSession()
            YouTube.cookie = null
            YouTube.dataSyncId = null
            streamResolver.onSessionChanged()
            withContext(Dispatchers.Main) {
                CookieManager.getInstance().apply {
                    removeAllCookies(null)
                    flush()
                }
            }
        }
    }

    fun clearMediaCache() {
        viewModelScope.launch(Dispatchers.IO) {
            playerCache.keys.toList().forEach { key ->
                runCatching { playerCache.removeResource(key) }
            }
            runCatching { context.cacheDir.resolve("coil_cache").deleteRecursively() }
        }
    }
}
