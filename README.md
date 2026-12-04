# Elegance Music

An Apple-minimal, monochrome black-and-white Android music client (Kotlin + Jetpack Compose) built using [Echo Music](https://github.com/EchoMusicApp/Echo-Music) as architectural reference.

## Key Features
- **No Google Cloud YouTube API Key Required:** Uses YouTube Music's InnerTube endpoints (`:innertube`), `InnerTubeX` cipher/client resolver, `NewPipeExtractor` fallback, and an embedded BotGuard WebView PoToken generator.
- **YouTube Account Sign-In:** Sign in with your own Google/YouTube account via embedded WebView (`LoginScreen.kt`) with `SAPISIDHASH` request signing to access your personal Home feed, Liked Songs, and YouTube Playlists.
- **Apple-Minimal Black & White UI:** Pure OLED Black (`#000000`) and Crisp White (`#FFFFFF`) themes with hairline borders and clean typography (`ui/theme/Theme.kt`).
- **Collapsible Floating Sidebar:** Detached floating capsule (`FloatingSidebar.kt`) that hides into a subtle edge handle for an uncluttered listening canvas.
- **Bottom Music Dock & Playlists:** Persistent bottom mini-player (`BottomMusicDock.kt`) paired with a swipe-up/tap Queue & Playlists sheet (`BottomPlaylistSheet.kt`) right at the bottom.
- **Media3 Playback & Synced Lyrics:** Background ExoPlayer service (`MusicService.kt`) with caching, skip silence, and synced lyrics via LRCLIB + YouTube Music fallback (`LyricsRepository.kt`).

## Setup & Build Requirements
1. Install **Android Studio** (or **JDK 21** + **Android SDK** with platform API 36/37).
2. Copy `local.properties.template` to `local.properties` and set `sdk.dir` to your Android SDK path.
3. Open the folder in **Android Studio** or run `./gradlew assembleDebug` (`gradlew.bat assembleDebug` on Windows) using the included Gradle 9.8.2 wrapper.

## Architecture & Credits
Inspired by and referencing open-source GPL-3.0 projects:
- **[Echo Music](https://github.com/EchoMusicApp/Echo-Music)** — InnerTube architecture, WebView login flow, PoToken & client header patterns.
- **[InnerTubeX](https://github.com/MetrolistGroup/innertubex)** — Live client catalog & cipher deobfuscation.
- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** — Fallback stream extraction & JS signature deobfuscation.
- **[LRCLIB](https://lrclib.net)** — Synchronized lyrics API.
