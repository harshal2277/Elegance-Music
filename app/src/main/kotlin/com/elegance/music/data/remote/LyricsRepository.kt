package com.elegance.music.data.remote

import com.elegance.innertube.YouTube
import com.elegance.innertube.models.WatchEndpoint
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LrcLibTrack(
    val id: Int = 0,
    val trackName: String = "",
    val artistName: String = "",
    val albumName: String? = null,
    val duration: Double = 0.0,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null,
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class LyricsDocument(
    val raw: String,
    val isSynced: Boolean,
    val lines: List<LyricLine>,
    val source: String,
)

@Singleton
class LyricsRepository @Inject constructor() {
    private val client =
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    },
                )
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 12_000
                connectTimeoutMillis = 8_000
            }
            expectSuccess = false
        }

    suspend fun fetchLyrics(
        videoId: String,
        title: String,
        artist: String,
        durationSeconds: Int,
    ): LyricsDocument? =
        withContext(Dispatchers.IO) {
            val cleanTitle = cleanTrackTitle(title)
            val cleanArtist = artist.substringBefore(",").trim()

            // 1. LrcLib synced or plain lyrics
            val lrcResults =
                runCatching {
                    client.get("https://lrclib.net/api/search") {
                        parameter("track_name", cleanTitle)
                        if (cleanArtist.isNotBlank()) parameter("artist_name", cleanArtist)
                    }.body<List<LrcLibTrack>>()
                }.getOrDefault(emptyList())

            val bestLrc =
                lrcResults
                    .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
                    .sortedWith(
                        compareByDescending<LrcLibTrack> { !it.syncedLyrics.isNullOrBlank() }
                            .thenBy {
                                if (durationSeconds > 0) abs(it.duration.toInt() - durationSeconds) else 0
                            },
                    )
                    .firstOrNull()

            if (bestLrc != null) {
                val synced = bestLrc.syncedLyrics
                if (!synced.isNullOrBlank()) {
                    return@withContext parseDocument(synced, source = "LRCLIB")
                }
                val plain = bestLrc.plainLyrics
                if (!plain.isNullOrBlank()) {
                    return@withContext parseDocument(plain, source = "LRCLIB")
                }
            }

            // 2. YouTube Music Next -> Lyrics tab
            val next = YouTube.next(WatchEndpoint(videoId = videoId)).getOrNull()
            next?.lyricsEndpoint?.let { ep ->
                YouTube.lyrics(ep).getOrNull()?.takeIf { it.isNotBlank() }?.let { ytLyrics ->
                    return@withContext parseDocument(ytLyrics, source = "YouTube Music")
                }
            }

            // 3. YouTube Transcript fallback
            YouTube.transcript(videoId).getOrNull()?.takeIf { it.isNotBlank() }?.let { transcript ->
                return@withContext parseDocument(transcript, source = "YouTube")
            }

            null
        }

    fun parseDocument(raw: String, source: String = "Cache"): LyricsDocument {
        val timestampRegex = Regex("""^\[(\d{1,2}):(\d{2})(?:[.:](\d{2,3}))?](.*)$""")
        val syncedLines = mutableListOf<LyricLine>()

        raw.lines().forEach { line ->
            val match = timestampRegex.matchEntire(line.trim())
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val msPart =
                    when (fracRaw.length) {
                        0 -> 0L
                        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                        else -> fracRaw.take(3).toLongOrNull() ?: 0L
                    }
                val text = match.groupValues[4].trim()
                val timeMs = (min * 60_000L) + (sec * 1_000L) + msPart
                if (text.isNotEmpty()) {
                    syncedLines += LyricLine(timeMs = timeMs, text = text)
                }
            }
        }

        return if (syncedLines.isNotEmpty()) {
            LyricsDocument(
                raw = raw,
                isSynced = true,
                lines = syncedLines.sortedBy { it.timeMs },
                source = source,
            )
        } else {
            val plainLines =
                raw.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapIndexed { idx, line -> LyricLine(timeMs = idx.toLong(), text = line) }
            LyricsDocument(
                raw = raw,
                isSynced = false,
                lines = plainLines,
                source = source,
            )
        }
    }

    private fun cleanTrackTitle(title: String): String =
        title
            .replace(Regex("""\s*\((?:Official|Lyrics|Audio|Video|HD|4K|Visualizer)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[(?:Official|Lyrics|Audio|Video|HD|4K)[^]]*]""", RegexOption.IGNORE_CASE), "")
            .trim()
}
