package com.elegance.innertube.pages

import com.elegance.innertube.YouTube
import com.elegance.innertube.models.YouTubeClient
import com.elegance.innertube.models.response.PlayerResponse
import io.ktor.http.URLBuilder
import io.ktor.http.parseQueryString
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ParsingException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.services.youtube.YoutubeJavaScriptPlayerManager
import org.schabi.newpipe.extractor.stream.StreamInfo

private class NewPipeOkHttpDownloader : Downloader() {
    private val client = OkHttpClient.Builder().build()

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val builder =
            okhttp3.Request.Builder()
                .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
                .url(request.url())
                .addHeader("User-Agent", YouTubeClient.USER_AGENT_WEB)
                .also { req -> YouTube.cookie?.takeIf { it.isNotBlank() }?.let { req.addHeader("Cookie", it) } }

        request.headers().forEach { (name, values) ->
            if (values.size > 1) {
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            } else if (values.size == 1) {
                builder.header(name, values[0])
            }
        }

        val response = client.newCall(builder.build()).execute()
        if (response.code == 429) {
            response.close()
            throw ReCaptchaException("reCaptcha challenge requested", request.url())
        }
        return Response(
            response.code,
            response.message,
            response.headers.toMultimap(),
            response.body.string(),
            response.request.url.toString(),
        )
    }
}

/**
 * Fallback NewPipeExtractor bridge for signature timestamps, cipher deobfuscation, and StreamInfo extraction.
 */
object NewPipeBridge {
    @Volatile
    private var initialized = false

    @Synchronized
    fun init() {
        if (!initialized) {
            NewPipe.init(NewPipeOkHttpDownloader())
            initialized = true
        }
    }

    fun getSignatureTimestamp(videoId: String): Result<Int> = runCatching {
        init()
        YoutubeJavaScriptPlayerManager.getSignatureTimestamp(videoId)
    }

    fun deobfuscateFormatUrl(format: PlayerResponse.StreamingData.Format, videoId: String): String? =
        runCatching {
            init()
            val rawUrl =
                format.url
                    ?: (format.signatureCipher ?: format.cipher)?.let { cipher ->
                        val params = parseQueryString(cipher)
                        val obfuscatedSig = params["s"] ?: throw ParsingException("Missing cipher s")
                        val sigParam = params["sp"] ?: "signature"
                        val base = params["url"]?.let { URLBuilder(it) } ?: throw ParsingException("Missing cipher url")
                        base.parameters[sigParam] =
                            YoutubeJavaScriptPlayerManager.deobfuscateSignature(videoId, obfuscatedSig)
                        base.toString()
                    }
                    ?: throw ParsingException("No URL or cipher in format")

            YoutubeJavaScriptPlayerManager.getUrlWithThrottlingParameterDeobfuscated(videoId, rawUrl)
        }.getOrNull()

    fun getAudioStreamUrls(videoId: String): List<Pair<Int, String>> =
        runCatching {
            init()
            val streamInfo = StreamInfo.getInfo(NewPipe.getService(0), "https://www.youtube.com/watch?v=$videoId")
            streamInfo.audioStreams.mapNotNull { stream ->
                val itag = stream.itagItem?.id ?: return@mapNotNull null
                val url = stream.content.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                itag to url
            }
        }.getOrDefault(emptyList())
}
