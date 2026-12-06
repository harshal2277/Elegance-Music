@file:Suppress("UnsafeOptInUsageError")

package com.elegance.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.elegance.innertube.models.SongItem
import com.elegance.music.MainActivity
import com.elegance.music.data.download.DownloadRepository
import com.elegance.music.data.preferences.AudioQuality
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.remote.StreamResolver
import com.elegance.music.data.repository.MusicRepository
import com.elegance.music.di.PlayerCache
import dagger.hilt.android.AndroidEntryPoint
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import timber.log.Timber

@AndroidEntryPoint
class MusicService : MediaLibraryService(), Player.Listener {

    @Inject @PlayerCache lateinit var playerCache: SimpleCache
    @Inject lateinit var streamResolver: StreamResolver
    @Inject lateinit var userPreferences: UserPreferences
    @Inject lateinit var musicRepository: MusicRepository
    @Inject lateinit var downloadRepository: DownloadRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaLibrarySession? = null

    private data class CachedUrl(val url: String, val expiresAtMs: Long)
    private val urlCache = ConcurrentHashMap<String, CachedUrl>()

    @Volatile
    private var currentQuality: AudioQuality = AudioQuality.AUTO

    private val okHttpClient =
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

    override fun onCreate() {
        super.onCreate()

        serviceScope.launch {
            userPreferences.settingsFlow.collect { settings ->
                currentQuality = settings.audioQuality
                if (::player.isInitialized) {
                    player.skipSilenceEnabled = settings.skipSilence
                }
            }
        }

        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
        val upstreamFactory = DefaultDataSource.Factory(this, okHttpFactory)
        val cacheDataSourceFactory =
            CacheDataSource.Factory()
                .setCache(playerCache)
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val resolvingFactory =
            ResolvingDataSource.Factory(cacheDataSourceFactory) { dataSpec ->
                resolveDataSpec(dataSpec)
            }

        val renderersFactory =
            DefaultRenderersFactory(this)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        player =
            ExoPlayer.Builder(this, renderersFactory)
                .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true,
                )
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
                .apply {
                    addListener(this@MusicService)
                    skipSilenceEnabled = runBlocking { userPreferences.settingsFlow.first().skipSilence }
                }

        val launchIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        mediaSession =
            MediaLibrarySession.Builder(
                this,
                player,
                object : MediaLibrarySession.Callback {},
            )
                .setSessionActivity(launchIntent)
                .build()
    }

    private fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
        if (dataSpec.uri.scheme == "file") {
            return dataSpec
        }

        val rawUri = dataSpec.uri.toString()
        val videoId =
            if (rawUri.startsWith(SCHEME_YT_PREFIX)) {
                rawUri.removePrefix(SCHEME_YT_PREFIX)
            } else {
                dataSpec.uri.lastPathSegment ?: rawUri
            }

        val localFile =
            runBlocking(Dispatchers.IO) {
                downloadRepository.getPlayableLocalFile(videoId)
            }
        if (localFile != null && localFile.canRead() && localFile.length() > 0L) {
            return dataSpec.buildUpon()
                .setUri(Uri.fromFile(localFile))
                .build()
        }

        val now = System.currentTimeMillis()
        val cached = urlCache[videoId]?.takeIf { it.expiresAtMs > now }

        val streamUrl =
            if (cached != null) {
                cached.url
            } else {
                val resolved =
                    runBlocking(Dispatchers.IO) {
                        streamResolver.resolve(videoId, currentQuality).getOrElse { err ->
                            throw IOException("Failed to resolve stream for $videoId", err)
                        }
                    }
                val expiry = now + (resolved.expiresInSeconds - 600).coerceAtLeast(300) * 1000L
                urlCache[videoId] = CachedUrl(resolved.url, expiry)
                resolved.url
            }

        val headers = streamResolver.headersFor(streamUrl)
        return dataSpec.buildUpon()
            .setUri(streamUrl.toUri())
            .setKey(videoId)
            .setHttpRequestHeaders(headers)
            .build()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val song = mediaItem?.toSongItem() ?: return
        serviceScope.launch(Dispatchers.IO) {
            runCatching { musicRepository.recordSongPlay(song) }
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        Timber.e(error, "ExoPlayer playback error")
        val id = player.currentMediaItem?.mediaId
        if (id != null) urlCache.remove(id)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val SCHEME_YT_PREFIX = "elegance://yt/"

        fun SongItem.toMediaItem(): MediaItem {
            val extras =
                Bundle().apply {
                    putString("artist_id", artists.firstOrNull()?.id)
                    putString("album_title", album?.name)
                    putString("album_id", album?.id)
                    putInt("duration_sec", duration ?: 0)
                    putString("thumb_url", thumbnail)
                }
            return MediaItem.Builder()
                .setMediaId(id)
                .setUri("$SCHEME_YT_PREFIX$id")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artists.joinToString(", ") { it.name })
                        .setAlbumTitle(album?.name)
                        .setArtworkUri(thumbnail.toUri())
                        .setExtras(extras)
                        .build(),
                )
                .build()
        }

        fun MediaItem.toSongItem(): SongItem {
            val md = mediaMetadata
            val extras = md.extras
            return SongItem(
                id = mediaId,
                title = md.title?.toString().orEmpty(),
                artists =
                    listOf(
                        com.elegance.innertube.models.Artist(
                            name = md.artist?.toString().orEmpty(),
                            id = extras?.getString("artist_id"),
                        ),
                    ),
                album =
                    extras?.getString("album_title")?.let { title ->
                        extras.getString("album_id")?.let { aid ->
                            com.elegance.innertube.models.Album(title, aid)
                        }
                    },
                duration = extras?.getInt("duration_sec")?.takeIf { it > 0 },
                thumbnail = extras?.getString("thumb_url") ?: md.artworkUri?.toString().orEmpty(),
            )
        }
    }
}
