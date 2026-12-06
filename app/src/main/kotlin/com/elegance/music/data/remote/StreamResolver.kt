package com.elegance.music.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import com.elegance.innertube.YouTube
import com.elegance.innertube.models.YouTubeClient
import com.elegance.innertube.models.response.PlayerResponse
import com.elegance.innertube.pages.NewPipeBridge
import com.elegance.music.data.preferences.AudioQuality
import com.elegance.music.data.remote.potoken.PoTokenGenerator
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.InnerTubeLogLevel
import com.metrolist.innertubex.InnerTubeLogger
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality as ItxQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.extraction.generateClientPlaybackNonce
import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind
import com.metrolist.innertubex.models.YouTubeLocale
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import timber.log.Timber

data class ResolvedAudioStream(
    val videoId: String,
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val headers: Map<String, String>,
    val clientName: String,
    val expiresInSeconds: Int = 21600,
)

/**
 * Multi-stage YouTube audio stream resolver requiring zero Google Cloud API keys.
 *
 * Resolution chain:
 * 1. InnerTubeX (live client catalog + QuickJS cipher solver + WebView BotGuard PoToken)
 * 2. Direct InnerTube client cascade (VISIONOS -> ANDROID_VR -> TVHTML5 -> IOS)
 * 3. NewPipeExtractor StreamInfo fallback
 * 4. Emergency Piped API fallback
 */
@OptIn(ExperimentalSerializationApi::class)
@Singleton
class StreamResolver @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs: SharedPreferences =
        context.getSharedPreferences("innertubex_player_config", Context.MODE_PRIVATE)
    private val poTokens = PoTokenGenerator(context)
    private val newPipeMutex = Mutex()
    private val mintedHeaders = ConcurrentHashMap<String, Map<String, String>>()

    private val probeOkHttp =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

    private val ktorHttp =
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        explicitNulls = false
                        encodeDefaults = true
                    },
                )
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 20_000
            }
            expectSuccess = false
        }

    private val logger = InnerTubeLogger { event ->
        if (event.level == InnerTubeLogLevel.WARN || event.level == InnerTubeLogLevel.ERROR) {
            Timber.tag("InnerTubeX").w("${event.tag}: ${event.message}")
        }
    }

    private val repository =
        object : PlayerConfigRepository {
            override val enabled: Boolean = true
            override val sourceUrl: String = PLAYER_CONFIG_URL
            override val defaultSourceUrl: String = PLAYER_CONFIG_URL
            override var cachedJson: String
                get() = prefs.getString("json", "").orEmpty()
                set(value) = prefs.edit().putString("json", value).apply()
            override var cachedAtMs: Long
                get() = prefs.getLong("cached_at_ms", 0L)
                set(value) = prefs.edit().putLong("cached_at_ms", value).apply()
            override var cachedSourceUrl: String
                get() = prefs.getString("source_url", "").orEmpty()
                set(value) = prefs.edit().putString("source_url", value).apply()
            override var cachedEtag: String
                get() = prefs.getString("etag", "").orEmpty()
                set(value) = prefs.edit().putString("etag", value).apply()
        }

    private val tokenProvider =
        object : TokenProvider {
            override val capabilities =
                TokenProviderCapabilities(
                    providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
                    usesWebView = true,
                )

            override suspend fun getPoToken(
                videoId: String,
                visitorData: String,
                cookie: String?,
            ): PoTokenResult? =
                poTokens.getWebClientPoToken(YouTube.dataSyncId ?: visitorData)?.let { bundle ->
                    PoTokenResult(
                        playerRequestToken = bundle.playerRequestPoToken,
                        streamingDataToken = bundle.streamingDataPoToken,
                        visitorData = visitorData,
                    )
                }

            override suspend fun close() {}
        }

    private val innerTube = InnerTube(ktorHttp, logger = logger)
    private val remoteStore = RemotePlayerConfigStore(ktorHttp, repository, logger)
    private val cipherService = YouTubeCipherService(ktorHttp, remoteStore, logger)
    private val extractor =
        InnerTubeExtractor(
            configParser = YtConfigParserImpl(ktorHttp, innerTube, remoteStore, logger),
            cipherService = cipherService,
            innerTube = innerTube,
            tokenProvider = tokenProvider,
            logger = logger,
        )

    private val excluded = ConcurrentHashMap<String, ConcurrentHashMap<String, Long>>()

    fun prewarmAsync() {
        scope.launch {
            runCatching {
                syncSession()
                extractor.prewarm()
            }.onFailure { Timber.w(it, "InnerTubeX prewarm skipped") }
        }
    }

    fun onSessionChanged() {
        excluded.clear()
        mintedHeaders.clear()
        prewarmAsync()
    }

    fun headersFor(url: String): Map<String, String> =
        mintedHeaders[url] ?: PlayerClientIdentity.forStreamUrl(url).mediaHeaders()

    suspend fun resolve(videoId: String, quality: AudioQuality): Result<ResolvedAudioStream> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureVisitorData()

                // 1. Primary: InnerTubeX
                tryInnerTubeX(videoId, quality)?.let {
                    rememberHeaders(it.url, it.headers)
                    return@runCatching it
                }

                // 2. Direct InnerTube client cascade (VISIONOS, ANDROID_VR, TVHTML5, IOS)
                tryDirectClients(videoId, quality)?.let {
                    rememberHeaders(it.url, it.headers)
                    return@runCatching it
                }

                // 3. NewPipeExtractor fallback
                tryNewPipe(videoId)?.let {
                    rememberHeaders(it.url, it.headers)
                    return@runCatching it
                }

                // 4. Emergency Piped API fallback
                tryPipedFallback(videoId)?.let {
                    rememberHeaders(it.url, it.headers)
                    return@runCatching it
                }

                error("Unable to resolve playable audio stream for $videoId")
            }
        }

    private suspend fun ensureVisitorData() {
        if (YouTube.visitorData.isNullOrBlank()) {
            YouTube.refreshVisitorData()
        }
    }

    private fun syncSession() {
        innerTube.cookie = YouTube.cookie
        innerTube.visitorData = YouTube.visitorData
        innerTube.locale = YouTubeLocale(gl = YouTube.locale.gl, hl = YouTube.locale.hl)
    }

    private suspend fun tryInnerTubeX(videoId: String, quality: AudioQuality): ResolvedAudioStream? =
        runCatching {
            syncSession()
            val itxQuality =
                when (quality) {
                    AudioQuality.HIGH -> ItxQuality.HIGH
                    AudioQuality.LOW -> ItxQuality.LOW
                    AudioQuality.AUTO -> ItxQuality.AUTO
                }
            val stream =
                extractor.extract(
                    videoId = videoId,
                    hints = ContentHints().withStreamCapabilities(allowHls = false, allowSabr = false, allowBoundedRange = true),
                    excludedClients = excludedFor(videoId),
                    audioQuality = itxQuality,
                    clientPlaybackNonce = generateClientPlaybackNonce(),
                ) ?: return@runCatching null
            if (stream.sabrBootstrap != null) return@runCatching null
            if (stream.mimeType?.startsWith("video/", ignoreCase = true) == true) return@runCatching null

            ResolvedAudioStream(
                videoId = videoId,
                url = stream.audioUrl,
                mimeType = stream.mimeType ?: "audio/webm",
                bitrate = stream.bitrate ?: 128_000,
                headers = stream.headers,
                clientName = stream.clientName,
            )
        }.onFailure { Timber.w(it, "InnerTubeX resolve failed for $videoId") }.getOrNull()

    private suspend fun tryDirectClients(videoId: String, quality: AudioQuality): ResolvedAudioStream? {
        val clients = listOf(YouTubeClient.VISIONOS, YouTubeClient.ANDROID_VR, YouTubeClient.TVHTML5, YouTubeClient.IOS)
        for (client in clients) {
            val response = YouTube.player(videoId = videoId, client = client).getOrNull() ?: continue
            if (!response.playabilityStatus.status.equals("OK", ignoreCase = true)) continue
            val format = selectBestAudioFormat(response, quality) ?: continue
            val url =
                format.url ?: newPipeMutex.withLock {
                    NewPipeBridge.deobfuscateFormatUrl(format, videoId)
                } ?: continue
            if (!validateStreamUrl(url, format.contentLength)) continue
            return ResolvedAudioStream(
                videoId = videoId,
                url = url,
                mimeType = format.mimeType,
                bitrate = format.bitrate,
                headers = PlayerClientIdentity.forStreamUrl(url).mediaHeaders(),
                clientName = client.clientName,
                expiresInSeconds = response.streamingData?.expiresInSeconds ?: 21600,
            )
        }
        return null
    }

    private suspend fun tryNewPipe(videoId: String): ResolvedAudioStream? =
        newPipeMutex.withLock {
            val candidates = NewPipeBridge.getAudioStreamUrls(videoId)
            val chosen = candidates.lastOrNull() ?: return@withLock null
            val url = chosen.second
            if (!validateStreamUrl(url, null)) return@withLock null
            ResolvedAudioStream(
                videoId = videoId,
                url = url,
                mimeType = "audio/mp4",
                bitrate = 128_000,
                headers = PlayerClientIdentity.forStreamUrl(url).mediaHeaders(),
                clientName = "NEWPIPE",
            )
        }

    private fun tryPipedFallback(videoId: String): ResolvedAudioStream? =
        runCatching {
            val req = Request.Builder().url("https://pipedapi.kavin.rocks/streams/$videoId").build()
            probeOkHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body.string())
                val streams = json.optJSONArray("audioStreams") ?: return@runCatching null
                var bestUrl: String? = null
                var bestBitrate = 0
                var bestMime = "audio/webm"
                for (i in 0 until streams.length()) {
                    val obj = streams.optJSONObject(i) ?: continue
                    val u = obj.optString("url")
                    val br = obj.optInt("bitrate", 0)
                    if (u.isNotBlank() && br > bestBitrate) {
                        bestBitrate = br
                        bestUrl = u
                        bestMime = obj.optString("mimeType", "audio/webm")
                    }
                }
                bestUrl?.let {
                    ResolvedAudioStream(
                        videoId = videoId,
                        url = it,
                        mimeType = bestMime,
                        bitrate = bestBitrate,
                        headers = emptyMap(),
                        clientName = "PIPED",
                    )
                }
            }
        }.getOrNull()

    private fun selectBestAudioFormat(
        response: PlayerResponse,
        quality: AudioQuality,
    ): PlayerResponse.StreamingData.Format? {
        val audio = response.streamingData?.adaptiveFormats?.filter { it.isAudio && it.isOriginal }.orEmpty()
        if (audio.isEmpty()) return null
        return when (quality) {
            AudioQuality.LOW -> audio.minByOrNull { it.bitrate }
            AudioQuality.HIGH -> audio.maxByOrNull { it.bitrate + if (it.mimeType.startsWith("audio/webm")) 10_240 else 0 }
            AudioQuality.AUTO -> audio.maxByOrNull { it.bitrate }
        }
    }

    private fun validateStreamUrl(url: String, contentLength: Long?): Boolean =
        runCatching {
            val range =
                if (contentLength != null && contentLength > 0) "bytes=${contentLength - 1}-${contentLength - 1}"
                else "bytes=0-524287"
            val builder = Request.Builder().head().url(url).addHeader("Range", range)
            PlayerClientIdentity.forStreamUrl(url).mediaHeaders().forEach { (k, v) -> builder.header(k, v) }
            probeOkHttp.newCall(builder.build()).execute().use { it.isSuccessful || it.code == 405 }
        }.getOrDefault(true)

    private fun rememberHeaders(url: String, headers: Map<String, String>) {
        if (mintedHeaders.size > 64) mintedHeaders.clear()
        mintedHeaders[url] = headers
    }

    private fun excludedFor(videoId: String): Set<String> {
        val entries = excluded[videoId] ?: return emptySet()
        val now = SystemClock.elapsedRealtime()
        entries.entries.removeAll { it.value <= now }
        return entries.keys.toSet()
    }

    private companion object {
        const val PLAYER_CONFIG_URL =
            "https://raw.githubusercontent.com/ZemerTeam/zemer-cipher/master/library/src/main/assets/player_configs.json"
    }
}
