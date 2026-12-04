package com.elegance.music

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.elegance.innertube.YouTube
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.remote.StreamResolver
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltAndroidApp
class EleganceApp : Application(), SingletonImageLoader.Factory {

    @Inject lateinit var userPreferences: UserPreferences
    @Inject lateinit var streamResolver: StreamResolver

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        appScope.launch {
            userPreferences.sessionFlow
                .distinctUntilChanged()
                .collect { session ->
                    YouTube.cookie = session.cookie.takeIf { it.isNotBlank() }
                    YouTube.dataSyncId = session.dataSyncId.takeIf { it.isNotBlank() }
                    YouTube.visitorData =
                        session.visitorData.takeIf { it.isNotBlank() }
                            ?: YouTube.visitorData().getOrNull()?.also { fetched ->
                                userPreferences.updateVisitorData(fetched)
                            }
                    streamResolver.onSessionChanged()
                }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .crossfade(true)
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.2).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_cache"))
                    .maxSizeBytes(256L * 1024L * 1024L)
                    .build()
            }
            .build()
}
