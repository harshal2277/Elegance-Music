# Elegance Beta

An Apple-minimal, monochrome black-and-white Android music client (**v1.4.0-beta**, Kotlin + Jetpack Compose) built using [Echo Music](https://github.com/EchoMusicApp/Echo-Music) as architectural reference.

## Key Features (v1.4.0-beta)
- **No Google Cloud YouTube API Key or Paid Subscription Required:** Uses YouTube Music's InnerTube endpoints (`:innertube`), `InnerTubeX` cipher/client resolver, `NewPipeExtractor` fallback, and an embedded BotGuard WebView PoToken generator.
- **Faster Parallel & Concurrent Audio-Only Downloads (`DownloadRepository.kt`, `StreamResolver.kt`, `AppModule.kt`):**
  - Prioritizes fast non-throttled audio clients and streams (`M4A Audio` / `Opus Audio` — never full MP4 video files) with expanded OkHttp connection pools, parallel HTTP range chunking / 64–128KB buffered transfers, bounded concurrent download workers, atomic `.part` writes, and automatic stream re-resolution retries on transient/403/429 errors.
  - Displays format (`M4A Audio` / `Opus Audio`) + MB size badges and plays downloaded tracks cleanly offline via `MusicService.kt`.
- **Clickable Artist Profiles with Top Songs & Latest Releases (`CollectionDetailScreen.kt`, `CollectionViewModel.kt`, `YouTube.kt`):**
  - Tap artist names across **Home**, **Search**, **Album/Playlist/Artist tracks**, the **Full Player**, and the **Queue/Playlists Sheet** (with a multi-artist picker when a track credits multiple artists) — seamlessly resolving both YouTube channel `browseId`s and fallback `name:...` artist queries.
  - Monochrome Apple-minimal Artist Profile layout featuring portrait artwork, subscriber/audience stats, expandable bio, `Play Top` & `Shuffle` controls, **Top Songs**, **Latest Release**, **Albums**, **Singles & EPs**, **Videos**, and **Similar Artists**.
- **3-Step Welcome + Live Spotlight Tour (`OnboardingScreen.kt`, `SpotlightCoachOverlay.kt`):**
  1. **Get Started:** Enter your name or optionally sign in with Google/YouTube (`LoginScreen.kt` + `SAPISIDHASH`) to load your account name and YouTube playlists.
  2. **Music Taste & Category Distribution:** Pick starter genres and view your category-wise listening breakdown (`HomeViewModel.kt`, `CategoryDistribution`), plus **Top Charts** (`FEmusic_charts`) and **Your Favourites** surfaced from listening time (`Room v3`).
  3. **Customise Your App:** Choose **Pure Black** or **Crisp White** mode and live UI & Font Scale (`0.85x–1.35x`, persisted in `UserPreferences.kt` and Settings), then follow a live darkened spotlight walkthrough on the Home screen highlighting Search, Offline Downloads, and Bottom Navigation (with a `Skip` pill at the bottom).
- **Apple Music-Inspired Synced Lyrics (`PlayerSheet.kt`):** Active sung lines brighten and scale smoothly while inactive lines dim with top/bottom gradient fade, plus automatic 10-second gentle transition from full-screen artwork into lyrics while playing.
- **Always-Visible Apple Bottom Bar & Smooth Loading (`AppleBottomBar.kt`):** Persistent bottom tabs (`Home`, `Library`, `Playlists`) paired with a detached `Search` button, pure-Compose shimmer skeletons (`HomeLoadingSkeleton`, `TrackListSkeleton`), and high-resolution artwork upscaling (`highResArtworkUrl`) for crisp full-screen viewing.
- **Bottom Music Dock & Enhanced Playlists (`BottomMusicDock.kt`, `BottomPlaylistSheet.kt`):** Persistent mini-player above the bottom bar, Queue/Playlists/Downloads sheet with `48.dp` thumbnails, inline Play-All actions, and `Local` / `YouTube` badges.
- **Media3 Playback & Synced Lyrics:** Background ExoPlayer service (`MusicService.kt`) with caching, skip silence, and synced lyrics via LRCLIB + YouTube Music fallback (`LyricsRepository.kt`).

## Setup & Build Requirements
1. Install **Android Studio** (or **JDK 21** + **Android SDK** with platform API 37).
2. Copy `local.properties.template` to `local.properties` and set `sdk.dir` to your Android SDK path.
3. Open the folder in **Android Studio** or run `./gradlew assembleRelease` / `./gradlew assembleDebug` (`gradlew.bat` on Windows) using the included Gradle 9.8.2 wrapper.

## Architecture & Credits
Inspired by and referencing open-source GPL-3.0 projects:
- **[Echo Music](https://github.com/EchoMusicApp/Echo-Music)** — InnerTube architecture, WebView login flow, PoToken & client header patterns.
- **[InnerTubeX](https://github.com/MetrolistGroup/innertubex)** — Live client catalog & cipher deobfuscation.
- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** — Fallback stream extraction & JS signature deobfuscation.
- **[LRCLIB](https://lrclib.net)** — Synchronized lyrics API.
