package com.elegance.music.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
    val autoCollapseSidebar: Boolean = true,
)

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
        val AUTO_COLLAPSE_SIDEBAR = booleanPreferencesKey("auto_collapse_sidebar")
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
                autoCollapseSidebar = prefs[Keys.AUTO_COLLAPSE_SIDEBAR] ?: true,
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

    suspend fun setAutoCollapseSidebar(enabled: Boolean) {
        store.edit { it[Keys.AUTO_COLLAPSE_SIDEBAR] = enabled }
    }
}
