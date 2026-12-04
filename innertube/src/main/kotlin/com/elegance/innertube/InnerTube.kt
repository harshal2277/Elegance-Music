package com.elegance.innertube

import com.elegance.innertube.models.Context
import com.elegance.innertube.models.YouTubeClient
import com.elegance.innertube.models.YouTubeLocale
import com.elegance.innertube.models.body.*
import com.elegance.innertube.utils.parseCookieString
import com.elegance.innertube.utils.sha1
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.delay
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Protocol

/**
 * Low-level HTTP client for YouTube Music's internal InnerTube endpoints.
 * Handles SAPISIDHASH cookie signing, visitorData, and exponential retry on IO failures.
 */
@OptIn(ExperimentalEncodingApi::class, ExperimentalSerializationApi::class)
class InnerTube {
    companion object {
        internal val defaultJson =
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
                encodeDefaults = true
                isLenient = true
                coerceInputValues = true
            }
    }

    private val httpClient =
        HttpClient(OkHttp) {
            expectSuccess = true

            install(ContentNegotiation) {
                json(defaultJson)
            }

            install(ContentEncoding) {
                gzip(0.9F)
                deflate(0.8F)
            }

            engine {
                config {
                    connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
                    connectTimeout(30, TimeUnit.SECONDS)
                    readTimeout(60, TimeUnit.SECONDS)
                    writeTimeout(60, TimeUnit.SECONDS)
                    protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                    retryOnConnectionFailure(true)
                }
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 60_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 60_000
            }

            defaultRequest {
                url(YouTubeClient.API_URL_YOUTUBE_MUSIC)
                header("Accept", "application/json")
                header("Accept-Language", "${locale.hl},${locale.gl};q=0.9,en;q=0.8")
                header("Cache-Control", "no-cache")
            }
        }

    var locale = YouTubeLocale(
        gl = Locale.getDefault().country.ifBlank { "US" },
        hl = Locale.getDefault().language.ifBlank { "en" },
    )
    var visitorData: String? = null
    var dataSyncId: String? = null
    var cookie: String? = null
        set(value) {
            field = value
            cookieMap = if (value.isNullOrBlank()) emptyMap() else parseCookieString(value)
        }
    var useLoginForBrowse: Boolean = true

    private var cookieMap: Map<String, String> = emptyMap()

    private fun HttpRequestBuilder.ytClient(client: YouTubeClient, setLogin: Boolean = false) {
        contentType(ContentType.Application.Json)
        headers {
            append("X-Goog-Api-Format-Version", "1")
            append("X-YouTube-Client-Name", client.clientId)
            append("X-YouTube-Client-Version", client.clientVersion)
            append("X-Origin", YouTubeClient.ORIGIN_YOUTUBE_MUSIC)
            append("Referer", YouTubeClient.REFERER_YOUTUBE_MUSIC)
            visitorData?.takeIf { it.isNotBlank() }?.let { append("X-Goog-Visitor-Id", it) }

            if (setLogin && client.loginSupported) {
                cookie?.takeIf { it.isNotBlank() }?.let { rawCookie ->
                    append("cookie", rawCookie)
                    val sapisid = cookieMap["SAPISID"] ?: cookieMap["__Secure-3PAPISID"]
                    if (!sapisid.isNullOrBlank()) {
                        val currentTime = System.currentTimeMillis() / 1000
                        val hash = sha1("$currentTime $sapisid ${YouTubeClient.ORIGIN_YOUTUBE_MUSIC}")
                        append("Authorization", "SAPISIDHASH ${currentTime}_$hash")
                    }
                }
            }
        }
        header(io.ktor.http.HttpHeaders.UserAgent, client.userAgent)
        parameter("prettyPrint", false)
    }

    private suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 450L,
        block: suspend () -> T,
    ): T {
        var delayMs = initialDelayMs
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (e: IOException) {
                attempt++
                if (attempt >= maxAttempts) throw e
                delay(delayMs)
                delayMs *= 2
            }
        }
    }

    suspend fun search(
        client: YouTubeClient,
        query: String? = null,
        params: String? = null,
        continuation: String? = null,
        setLogin: Boolean? = null,
    ) = withRetry {
        val effectiveLogin = (setLogin ?: useLoginForBrowse) && !cookie.isNullOrBlank()
        httpClient.post("search") {
            ytClient(client, setLogin = effectiveLogin)
            setBody(
                SearchBody(
                    context = client.toContext(locale, visitorData, if (effectiveLogin) dataSyncId else null),
                    query = query,
                    params = params,
                ),
            )
            if (continuation != null) {
                parameter("continuation", continuation)
                parameter("ctoken", continuation)
            }
        }
    }

    suspend fun getSearchSuggestions(client: YouTubeClient, input: String) = withRetry {
        httpClient.post("music/get_search_suggestions") {
            ytClient(client)
            setBody(
                GetSearchSuggestionsBody(
                    context = client.toContext(locale, visitorData, null),
                    input = input,
                ),
            )
        }
    }

    suspend fun browse(
        client: YouTubeClient,
        browseId: String? = null,
        params: String? = null,
        continuation: String? = null,
        setLogin: Boolean = false,
    ) = withRetry {
        val effectiveLogin = (setLogin || useLoginForBrowse) && !cookie.isNullOrBlank()
        httpClient.post("browse") {
            ytClient(client, setLogin = effectiveLogin)
            setBody(
                BrowseBody(
                    context = client.toContext(locale, visitorData, if (effectiveLogin) dataSyncId else null),
                    browseId = browseId,
                    params = params,
                    continuation = continuation,
                ),
            )
        }
    }

    suspend fun next(
        client: YouTubeClient,
        videoId: String?,
        playlistId: String?,
        playlistSetVideoId: String?,
        index: Int?,
        params: String?,
        continuation: String? = null,
    ) = withRetry {
        httpClient.post("next") {
            ytClient(client, setLogin = true)
            setBody(
                NextBody(
                    context = client.toContext(locale, visitorData, dataSyncId),
                    videoId = videoId,
                    playlistId = playlistId,
                    playlistSetVideoId = playlistSetVideoId,
                    index = index,
                    params = params,
                    continuation = continuation,
                ),
            )
        }
    }

    suspend fun player(
        client: YouTubeClient,
        videoId: String,
        playlistId: String? = null,
        signatureTimestamp: Int? = null,
        poToken: String? = null,
    ) = withRetry {
        httpClient.post("player") {
            ytClient(client, setLogin = true)
            setBody(
                PlayerBody(
                    context =
                        client.toContext(locale, visitorData, dataSyncId).let { ctx ->
                            if (client.isEmbedded) {
                                ctx.copy(thirdParty = Context.ThirdParty("https://www.youtube.com/watch?v=$videoId"))
                            } else {
                                ctx
                            }
                        },
                    videoId = videoId,
                    playlistId = playlistId,
                    playbackContext =
                        if (client.useSignatureTimestamp && signatureTimestamp != null) {
                            PlayerBody.PlaybackContext(
                                PlayerBody.PlaybackContext.ContentPlaybackContext(signatureTimestamp),
                            )
                        } else {
                            null
                        },
                    serviceIntegrityDimensions =
                        if (client.useWebPoTokens && poToken != null) {
                            PlayerBody.ServiceIntegrityDimensions(poToken)
                        } else {
                            null
                        },
                ),
            )
        }
    }

    suspend fun accountMenu(client: YouTubeClient) = withRetry {
        httpClient.post("account/account_menu") {
            ytClient(client, setLogin = true)
            setBody(AccountMenuBody(client.toContext(locale, visitorData, dataSyncId)))
        }
    }

    suspend fun likeVideo(client: YouTubeClient, videoId: String) = withRetry {
        httpClient.post("like/like") {
            ytClient(client, setLogin = true)
            setBody(LikeBody(client.toContext(locale, visitorData, dataSyncId), LikeBody.Target.VideoTarget(videoId)))
        }
    }

    suspend fun unlikeVideo(client: YouTubeClient, videoId: String) = withRetry {
        httpClient.post("like/removelike") {
            ytClient(client, setLogin = true)
            setBody(LikeBody(client.toContext(locale, visitorData, dataSyncId), LikeBody.Target.VideoTarget(videoId)))
        }
    }

    suspend fun feedback(client: YouTubeClient, tokens: List<String>) = withRetry {
        httpClient.post("feedback") {
            ytClient(client, setLogin = true)
            setBody(FeedbackBody(client.toContext(locale, visitorData, dataSyncId), tokens))
        }
    }

    suspend fun createPlaylist(client: YouTubeClient, title: String) = withRetry {
        httpClient.post("playlist/create") {
            ytClient(client, setLogin = true)
            setBody(CreatePlaylistBody(client.toContext(locale, visitorData, dataSyncId), title))
        }
    }

    suspend fun addToPlaylist(client: YouTubeClient, playlistId: String, videoId: String) = withRetry {
        httpClient.post("browse/edit_playlist") {
            ytClient(client, setLogin = true)
            setBody(
                EditPlaylistBody(
                    context = client.toContext(locale, visitorData, dataSyncId),
                    playlistId = playlistId.removePrefix("VL"),
                    actions = listOf(EditPlaylistBody.Action.AddVideoAction(addedVideoId = videoId)),
                ),
            )
        }
    }

    suspend fun removeFromPlaylist(
        client: YouTubeClient,
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ) = withRetry {
        httpClient.post("browse/edit_playlist") {
            ytClient(client, setLogin = true)
            setBody(
                EditPlaylistBody(
                    context = client.toContext(locale, visitorData, dataSyncId),
                    playlistId = playlistId.removePrefix("VL"),
                    actions =
                        listOf(
                            EditPlaylistBody.Action.RemoveVideoAction(
                                removedVideoId = videoId,
                                setVideoId = setVideoId,
                            ),
                        ),
                ),
            )
        }
    }

    suspend fun deletePlaylist(client: YouTubeClient, playlistId: String) = withRetry {
        httpClient.post("playlist/delete") {
            ytClient(client, setLogin = true)
            setBody(PlaylistDeleteBody(client.toContext(locale, visitorData, dataSyncId), playlistId))
        }
    }

    suspend fun getTranscript(client: YouTubeClient, videoId: String) = withRetry {
        httpClient.post("https://music.youtube.com/youtubei/v1/get_transcript") {
            parameter("key", "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX3")
            contentType(ContentType.Application.Json)
            setBody(
                GetTranscriptBody(
                    context = client.toContext(locale, null, null),
                    params = Base64.Default.encode("\n${11.toChar()}$videoId".encodeToByteArray()),
                ),
            )
        }
    }

    suspend fun getSwJsData() = withRetry { httpClient.get("https://music.youtube.com/sw.js_data") }
}
