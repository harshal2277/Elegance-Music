package com.elegance.music.data.remote

import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Matches googlevideo.com media requests to the client identity encoded in the URL's `c=` / `cver=` params
 * so CDN downloads do not receive HTTP 403 or bandwidth throttling.
 */
data class PlayerClientIdentity(
    val clientName: String,
    val clientVersion: String,
    val userAgent: String,
    val origin: String? = null,
) {
    fun mediaHeaders(): Map<String, String> = buildMap {
        put("User-Agent", userAgent)
        origin?.let {
            put("Origin", it)
            put("Referer", "$it/")
        }
    }

    companion object {
        private const val MUSIC_ORIGIN = "https://music.youtube.com"
        private const val YOUTUBE_ORIGIN = "https://www.youtube.com"
        private const val WEB_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"

        private val IOS =
            PlayerClientIdentity(
                clientName = "IOS",
                clientVersion = "21.26.4",
                userAgent = "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            )

        private val ANDROID_VR =
            PlayerClientIdentity(
                clientName = "ANDROID_VR",
                clientVersion = "1.65.10",
                userAgent =
                    "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            )

        private val ANDROID =
            PlayerClientIdentity(
                clientName = "ANDROID",
                clientVersion = "21.26.364",
                userAgent =
                    "com.google.android.youtube/21.26.364 (Linux; U; Android 15; en_US; Pixel 9 Pro; Build/AP4A.250205.002) gzip",
            )

        private val WEB_REMIX =
            PlayerClientIdentity(
                clientName = "WEB_REMIX",
                clientVersion = "1.20260707.12.00",
                userAgent = WEB_UA,
                origin = MUSIC_ORIGIN,
            )

        private val WEB =
            PlayerClientIdentity(
                clientName = "WEB",
                clientVersion = "2.20260708.00.00",
                userAgent = WEB_UA,
                origin = YOUTUBE_ORIGIN,
            )

        private val TVHTML5 =
            PlayerClientIdentity(
                clientName = "TVHTML5",
                clientVersion = "7.20260707.07.00",
                userAgent =
                    "Mozilla/5.0(SMART-TV; Linux; Tizen 4.0.0.2) AppleWebkit/605.1.15 (KHTML, like Gecko) SamsungBrowser/9.2 TV Safari/605.1.15",
                origin = YOUTUBE_ORIGIN,
            )

        private val VISIONOS =
            PlayerClientIdentity(
                clientName = "VISIONOS",
                clientVersion = "1.02",
                userAgent =
                    "com.google.ios.youtube/1.02 (Macintosh; Intel Mac OS X 10_15_4) AppleWebKit/605.1.15 (KHTML, like Gecko)",
            )

        fun forStreamUrl(url: String): PlayerClientIdentity {
            val parsed = url.toHttpUrlOrNull() ?: return IOS
            val name = parsed.queryParameter("c")?.uppercase(Locale.ROOT) ?: return IOS
            return when {
                name.startsWith("IOS") -> IOS
                name == "ANDROID_VR" -> ANDROID_VR
                name.startsWith("ANDROID") -> ANDROID
                name.startsWith("TVHTML5") -> TVHTML5
                name == "WEB_REMIX" -> WEB_REMIX
                name.startsWith("WEB") || name == "MWEB" -> WEB
                name == "VISIONOS" -> VISIONOS
                else -> IOS
            }
        }
    }
}
