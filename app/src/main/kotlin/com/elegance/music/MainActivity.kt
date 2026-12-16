package com.elegance.music

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.preferences.AppSettings
import com.elegance.music.data.preferences.ThemeMode
import com.elegance.music.ui.components.AddToPlaylistDialog
import com.elegance.music.ui.components.AppRoute
import com.elegance.music.ui.components.AppleBottomBar
import com.elegance.music.ui.components.BottomMusicDock
import com.elegance.music.ui.components.BottomPlaylistSheet
import com.elegance.music.ui.components.SpotlightCoachOverlay
import com.elegance.music.ui.components.SpotlightStep
import com.elegance.music.ui.screens.CollectionDetailScreen
import com.elegance.music.ui.screens.HomeScreen
import com.elegance.music.ui.screens.LibraryScreen
import com.elegance.music.ui.screens.LoginScreen
import com.elegance.music.ui.screens.OnboardingScreen
import com.elegance.music.ui.screens.PlayerSheet
import com.elegance.music.ui.screens.SearchScreen
import com.elegance.music.ui.screens.SettingsScreen
import com.elegance.music.ui.theme.EleganceTheme
import com.elegance.music.ui.theme.LocalMonochrome
import com.elegance.music.ui.viewmodels.CollectionViewModel
import com.elegance.music.ui.viewmodels.HomeViewModel
import com.elegance.music.ui.viewmodels.LibraryViewModel
import com.elegance.music.ui.viewmodels.PlayerViewModel
import com.elegance.music.ui.viewmodels.SearchViewModel
import com.elegance.music.ui.viewmodels.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted =
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        var settingsReady = false
        splash.setKeepOnScreenCondition { !settingsReady }

        setContent {
            val settingsVm: SettingsViewModel = hiltViewModel()
            val settingsState by settingsVm.settingsState.collectAsState()
            val session by settingsVm.session.collectAsState()

            LaunchedEffect(settingsState) {
                if (settingsState != null) {
                    settingsReady = true
                }
            }

            val currentSettings = settingsState
            val rootPhase =
                when {
                    currentSettings == null -> 0
                    !currentSettings.onboardingCompleted -> 1
                    else -> 2
                }

            var draftTheme by remember(rootPhase) {
                mutableStateOf(
                    when (currentSettings?.themeMode) {
                        ThemeMode.CRISP_WHITE -> ThemeMode.CRISP_WHITE
                        else -> ThemeMode.PURE_BLACK
                    },
                )
            }
            var draftUiScale by remember(rootPhase) {
                mutableFloatStateOf(currentSettings?.uiScale ?: 1.0f)
            }
            var draftName by remember(rootPhase) {
                mutableStateOf(
                    currentSettings?.displayName?.ifBlank { session.accountName }.orEmpty(),
                )
            }
            var draftGenres by remember(rootPhase) {
                mutableStateOf(currentSettings?.preferredGenres ?: emptySet())
            }
            var showOnboardingLogin by remember(rootPhase) { mutableStateOf(false) }

            LaunchedEffect(session.accountName) {
                if (draftName.isBlank() && session.accountName.isNotBlank()) {
                    draftName = session.accountName
                }
            }

            AnimatedContent(
                targetState = rootPhase,
                transitionSpec = {
                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(200))
                },
                label = "rootTransition",
            ) { phase ->
                when (phase) {
                    0 -> {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                    }

                    1 -> {
                        EleganceTheme(themeMode = draftTheme, uiScale = draftUiScale) {
                            val mono = LocalMonochrome.current
                            if (showOnboardingLogin) {
                                BackHandler { showOnboardingLogin = false }
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(mono.background)
                                            .statusBarsPadding(),
                                ) {
                                    LoginScreen(
                                        session = session,
                                        onAuthenticated = { newSession ->
                                            settingsVm.saveSession(newSession)
                                            if (draftName.isBlank() && newSession.accountName.isNotBlank()) {
                                                draftName = newSession.accountName
                                            }
                                            showOnboardingLogin = false
                                        },
                                        onSignOut = settingsVm::signOut,
                                        onBack = { showOnboardingLogin = false },
                                    )
                                }
                            } else {
                                OnboardingScreen(
                                    session = session,
                                    displayName = draftName,
                                    preferredGenres = draftGenres,
                                    selectedTheme = draftTheme,
                                    selectedUiScale = draftUiScale,
                                    onDisplayNameChange = { draftName = it },
                                    onToggleGenre = { genre ->
                                        draftGenres =
                                            if (genre in draftGenres) draftGenres - genre
                                            else draftGenres + genre
                                    },
                                    onSelectTheme = { draftTheme = it },
                                    onChangeUiScale = { draftUiScale = it },
                                    onOpenGoogleSignIn = { showOnboardingLogin = true },
                                    onComplete = {
                                        settingsVm.completeOnboarding(
                                            themeMode = draftTheme,
                                            uiScale = draftUiScale,
                                            displayName = draftName.trim(),
                                            preferredGenres = draftGenres,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    else -> {
                        val activeSettings = currentSettings ?: return@AnimatedContent
                        EleganceTheme(
                            themeMode = activeSettings.themeMode,
                            uiScale = activeSettings.uiScale,
                        ) {
                            EleganceRootScreen(settingsVm = settingsVm, settings = activeSettings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EleganceRootScreen(
    settingsVm: SettingsViewModel,
    settings: AppSettings,
) {
    val mono = LocalMonochrome.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.HOME

    val homeVm: HomeViewModel = hiltViewModel()
    val searchVm: SearchViewModel = hiltViewModel()
    val libraryVm: LibraryViewModel = hiltViewModel()
    val playerVm: PlayerViewModel = hiltViewModel()

    val session by settingsVm.session.collectAsState()
    val homeState by homeVm.state.collectAsState()
    val searchState by searchVm.state.collectAsState()
    val searchHistory by searchVm.searchHistory.collectAsState()
    val searchDownloadStates by searchVm.downloadStates.collectAsState()
    val localPlaylists by libraryVm.localPlaylists.collectAsState()
    val likedSongs by libraryVm.likedSongs.collectAsState()
    val recentSongs by libraryVm.recentSongs.collectAsState()
    val downloadedSongs by libraryVm.downloadedSongs.collectAsState()
    val libraryDownloadStates by libraryVm.downloadStates.collectAsState()
    val remoteLibrary by libraryVm.remote.collectAsState()
    val playback by playerVm.playbackState.collectAsState()
    val isCurrentLiked by playerVm.isCurrentLiked.collectAsState()
    val playerDownloadStates by playerVm.downloadStates.collectAsState()
    val lyrics by playerVm.lyrics.collectAsState()
    val lyricsLoading by playerVm.lyricsLoading.collectAsState()

    var showPlayerSheet by remember { mutableStateOf(false) }
    var showBottomPlaylists by remember { mutableStateOf(false) }
    var bottomSheetInitialTab by remember { mutableStateOf<Int?>(null) }
    var libraryInitialTab by remember { mutableIntStateOf(0) }
    var playlistPickerSong by remember { mutableStateOf<SongItem?>(null) }
    val spotlightBounds = remember { mutableStateMapOf<SpotlightStep, Rect>() }
    var spotlightIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(settings.coachTourCompleted) {
        if (!settings.coachTourCompleted) {
            spotlightIndex = 0
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playback.errorMessage) {
        val msg = playback.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        playerVm.playbackController.clearError()
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(AppRoute.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val openAlbum: (String) -> Unit = { rawId ->
        val id = rawId.trim()
        if (id.isNotEmpty()) navigateTo("album/${Uri.encode(id)}")
    }

    val openPlaylist: (String) -> Unit = { rawId ->
        val id = rawId.trim()
        if (id.isNotEmpty()) navigateTo("playlist/${Uri.encode(id)}")
    }

    val openArtist: (String) -> Unit = { rawArg ->
        val arg = rawArg.trim()
        if (arg.isNotEmpty()) navigateTo("artist/${Uri.encode(arg)}")
    }

    Scaffold(
        containerColor = mono.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding().padding(bottom = 128.dp),
            )
        },
    ) { _ ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(mono.background),
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.HOME,
                enterTransition = { fadeIn(animationSpec = tween(200)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                popExitTransition = { fadeOut(animationSpec = tween(180)) },
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
            ) {
                composable(AppRoute.HOME) {
                    HomeScreen(
                        state = homeState,
                        session = session,
                        displayName = settings.displayName,
                        currentSongId = playback.currentSong?.id,
                        onSelectChip = homeVm::selectChip,
                        onRefresh = homeVm::refresh,
                        onPlaySong = { playerVm.playbackController.playSong(it) },
                        onPlayFavorites = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onOpenAlbum = openAlbum,
                        onOpenPlaylist = openPlaylist,
                        onOpenArtist = openArtist,
                        onOpenDownloads = {
                            libraryInitialTab = 3
                            navigateTab(AppRoute.LIBRARY)
                        },
                        onReportDownloadBounds = { rect -> spotlightBounds[SpotlightStep.DOWNLOAD] = rect },
                        onOpenAccount = { navigateTo(AppRoute.ACCOUNT) },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                    )
                }

                composable(AppRoute.SEARCH) {
                    SearchScreen(
                        state = searchState,
                        history = searchHistory,
                        currentSongId = playback.currentSong?.id,
                        downloadStates = searchDownloadStates,
                        onQueryChange = searchVm::onQueryChanged,
                        onSubmitSearch = { searchVm.submitSearch(it) },
                        onSelectTab = searchVm::selectTab,
                        onDeleteHistory = searchVm::deleteHistoryQuery,
                        onClearHistory = searchVm::clearHistory,
                        onPlaySong = { playerVm.playbackController.playSong(it) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onToggleDownload = searchVm::toggleDownload,
                        onOpenAlbum = openAlbum,
                        onOpenPlaylist = openPlaylist,
                        onOpenArtist = openArtist,
                    )
                }

                composable(AppRoute.LIBRARY) {
                    LibraryScreen(
                        likedSongs = likedSongs,
                        recentSongs = recentSongs,
                        localPlaylists = localPlaylists,
                        downloadedSongs = downloadedSongs,
                        downloadStates = libraryDownloadStates,
                        remote = remoteLibrary,
                        isLoggedIn = session.isLoggedIn,
                        currentSongId = playback.currentSong?.id,
                        initialTab = libraryInitialTab,
                        onSyncYouTube = libraryVm::syncYouTubeLibrary,
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onToggleLike = libraryVm::toggleLike,
                        onToggleDownload = libraryVm::toggleDownload,
                        onRemoveDownload = libraryVm::removeDownload,
                        onDownloadAll = libraryVm::downloadAll,
                        onCreatePlaylist = { libraryVm.createPlaylist(it) },
                        onDeletePlaylist = libraryVm::deletePlaylist,
                        onOpenRemotePlaylist = openPlaylist,
                        onOpenRemoteAlbum = openAlbum,
                        onOpenLogin = { navigateTo(AppRoute.ACCOUNT) },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                    )
                }

                composable(AppRoute.PLAYLISTS) {
                    LibraryScreen(
                        likedSongs = likedSongs,
                        recentSongs = recentSongs,
                        localPlaylists = localPlaylists,
                        downloadedSongs = downloadedSongs,
                        downloadStates = libraryDownloadStates,
                        remote = remoteLibrary,
                        isLoggedIn = session.isLoggedIn,
                        currentSongId = playback.currentSong?.id,
                        initialTab = 2,
                        onSyncYouTube = libraryVm::syncYouTubeLibrary,
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onToggleLike = libraryVm::toggleLike,
                        onToggleDownload = libraryVm::toggleDownload,
                        onRemoveDownload = libraryVm::removeDownload,
                        onDownloadAll = libraryVm::downloadAll,
                        onCreatePlaylist = { libraryVm.createPlaylist(it) },
                        onDeletePlaylist = libraryVm::deletePlaylist,
                        onOpenRemotePlaylist = openPlaylist,
                        onOpenRemoteAlbum = openAlbum,
                        onOpenLogin = { navigateTo(AppRoute.ACCOUNT) },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                    )
                }

                composable(AppRoute.ACCOUNT) {
                    LoginScreen(
                        session = session,
                        onAuthenticated = { newSession ->
                            settingsVm.saveSession(newSession)
                            homeVm.loadYouTubePlaylists()
                            homeVm.refresh()
                            libraryVm.syncYouTubeLibrary()
                        },
                        onSignOut = settingsVm::signOut,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(AppRoute.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        session = session,
                        onSetDisplayName = settingsVm::setDisplayName,
                        onSetPreferredGenres = settingsVm::setPreferredGenres,
                        onSetThemeMode = settingsVm::setThemeMode,
                        onSetUiScale = settingsVm::setUiScale,
                        onSetAudioQuality = settingsVm::setAudioQuality,
                        onSetSkipSilence = settingsVm::setSkipSilence,
                        onClearCache = settingsVm::clearMediaCache,
                        onOpenAccount = { navigateTo(AppRoute.ACCOUNT) },
                        onReplayOnboarding = settingsVm::resetOnboarding,
                        onReplayCoachTour = {
                            settingsVm.resetCoachTour()
                            navigateTab(AppRoute.HOME)
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = "playlist/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val vm: CollectionViewModel = hiltViewModel()
                    LaunchedEffect(id) { vm.loadPlaylist(id) }
                    val state by vm.state.collectAsState()
                    val downloadStates by vm.downloadStates.collectAsState()
                    CollectionDetailScreen(
                        state = state,
                        currentSongId = playback.currentSong?.id,
                        downloadStates = downloadStates,
                        onBack = { navController.popBackStack() },
                        onRetry = { vm.loadPlaylist(id) },
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onToggleDownload = vm::toggleDownload,
                        onDownloadAll = vm::downloadAll,
                        onOpenAlbum = openAlbum,
                        onOpenPlaylist = openPlaylist,
                        onOpenArtist = openArtist,
                    )
                }

                composable(
                    route = "album/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val vm: CollectionViewModel = hiltViewModel()
                    LaunchedEffect(id) { vm.loadAlbum(id) }
                    val state by vm.state.collectAsState()
                    val downloadStates by vm.downloadStates.collectAsState()
                    CollectionDetailScreen(
                        state = state,
                        currentSongId = playback.currentSong?.id,
                        downloadStates = downloadStates,
                        onBack = { navController.popBackStack() },
                        onRetry = { vm.loadAlbum(id) },
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onToggleDownload = vm::toggleDownload,
                        onDownloadAll = vm::downloadAll,
                        onOpenAlbum = openAlbum,
                        onOpenPlaylist = openPlaylist,
                        onOpenArtist = openArtist,
                    )
                }

                composable(
                    route = "artist/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    // Navigation Compose decodes percent-encoded Uri.encode() route segments once.
                    val id = entry.arguments?.getString("id").orEmpty()
                    val vm: CollectionViewModel = hiltViewModel()
                    LaunchedEffect(id) { vm.loadArtist(id) }
                    val state by vm.state.collectAsState()
                    val downloadStates by vm.downloadStates.collectAsState()
                    CollectionDetailScreen(
                        state = state,
                        currentSongId = playback.currentSong?.id,
                        downloadStates = downloadStates,
                        onBack = { navController.popBackStack() },
                        onRetry = { vm.loadArtist(id) },
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onToggleDownload = vm::toggleDownload,
                        onDownloadAll = vm::downloadAll,
                        onExpandSection = vm::expandArtistSection,
                        onOpenAlbum = openAlbum,
                        onOpenPlaylist = openPlaylist,
                        onOpenArtist = openArtist,
                    )
                }
            }

            if (currentRoute != AppRoute.ACCOUNT) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BottomMusicDock(
                        playback = playback,
                        playlistCount = localPlaylists.size + homeState.youtubePlaylists.size,
                        onOpenPlayer = { showPlayerSheet = true },
                        onTogglePlayPause = { playerVm.playbackController.togglePlayPause() },
                        onSkipNext = { playerVm.playbackController.skipNext() },
                        onOpenBottomPlaylists = {
                            bottomSheetInitialTab = null
                            showBottomPlaylists = true
                        },
                    )

                    AppleBottomBar(
                        currentRoute = currentRoute,
                        playlistsActive = showBottomPlaylists,
                        onSelectHome = { navigateTab(AppRoute.HOME) },
                        onSelectLibrary = {
                            libraryInitialTab = 0
                            navigateTab(AppRoute.LIBRARY)
                        },
                        onOpenPlaylists = {
                            bottomSheetInitialTab = 1
                            showBottomPlaylists = true
                        },
                        onOpenSearch = { navigateTab(AppRoute.SEARCH) },
                        onReportNavBounds = { rect -> spotlightBounds[SpotlightStep.BOTTOM_NAV] = rect },
                        onReportSearchBounds = { rect -> spotlightBounds[SpotlightStep.SEARCH] = rect },
                    )
                }
            }

            AnimatedVisibility(
                visible =
                    !settings.coachTourCompleted &&
                        currentRoute == AppRoute.HOME &&
                        !showPlayerSheet &&
                        !showBottomPlaylists,
                enter = fadeIn(animationSpec = tween(260)),
                exit = fadeOut(animationSpec = tween(200)),
            ) {
                val activeStep = SpotlightStep.entries.getOrElse(spotlightIndex) { SpotlightStep.SEARCH }
                SpotlightCoachOverlay(
                    step = activeStep,
                    targetBounds = spotlightBounds,
                    onNext = {
                        if (spotlightIndex < SpotlightStep.entries.lastIndex) {
                            spotlightIndex++
                        } else {
                            settingsVm.completeCoachTour()
                        }
                    },
                    onSkip = settingsVm::completeCoachTour,
                )
            }

            AnimatedVisibility(
                visible = showPlayerSheet && playback.currentSong != null,
                enter = slideInVertically(animationSpec = tween(260)) { it } + fadeIn(animationSpec = tween(220)),
                exit = slideOutVertically(animationSpec = tween(220)) { it } + fadeOut(animationSpec = tween(180)),
            ) {
                val activeSong = playback.currentSong
                PlayerSheet(
                    playback = playback,
                    isLiked = isCurrentLiked,
                    downloadProgress = activeSong?.let { playerDownloadStates[it.id] },
                    lyrics = lyrics,
                    lyricsLoading = lyricsLoading,
                    onClose = { showPlayerSheet = false },
                    onTogglePlayPause = { playerVm.playbackController.togglePlayPause() },
                    onSeekTo = { playerVm.playbackController.seekTo(it) },
                    onSkipNext = { playerVm.playbackController.skipNext() },
                    onSkipPrevious = { playerVm.playbackController.skipPrevious() },
                    onToggleShuffle = { playerVm.playbackController.toggleShuffle() },
                    onCycleRepeat = { playerVm.playbackController.cycleRepeat() },
                    onToggleLike = playerVm::toggleCurrentLike,
                    onToggleDownload = activeSong?.let { song -> { playerVm.toggleDownload(song) } },
                    onAddToPlaylist = { playlistPickerSong = it },
                    onOpenQueuePlaylists = {
                        showPlayerSheet = false
                        bottomSheetInitialTab = null
                        showBottomPlaylists = true
                    },
                    onOpenArtist = { artistArg ->
                        showPlayerSheet = false
                        openArtist(artistArg)
                    },
                )
            }

            if (showBottomPlaylists) {
                BottomPlaylistSheet(
                    playback = playback,
                    localPlaylists = localPlaylists,
                    youtubePlaylists =
                        if (remoteLibrary.playlists.isNotEmpty()) remoteLibrary.playlists
                        else homeState.youtubePlaylists,
                    downloadedSongs = downloadedSongs,
                    initialTab = bottomSheetInitialTab,
                    onDismiss = { showBottomPlaylists = false },
                    onSelectQueueIndex = { playerVm.playbackController.playQueueIndex(it) },
                    onRemoveQueueIndex = { playerVm.playbackController.removeFromQueue(it) },
                    onToggleShuffle = { playerVm.playbackController.toggleShuffle() },
                    onCycleRepeat = { playerVm.playbackController.cycleRepeat() },
                    onPlayLocalPlaylist = { entry ->
                        val songs = entry.songs.map { it.toSongItem() }
                        if (songs.isNotEmpty()) playerVm.playbackController.playQueue(songs, 0)
                    },
                    onOpenRemotePlaylist = openPlaylist,
                    onCreatePlaylist = { name, firstSong ->
                        libraryVm.createPlaylist(name, firstSong)
                    },
                    onAddCurrentSongToPlaylist = { playlistId ->
                        playback.currentSong?.let { libraryVm.addSongToPlaylist(playlistId, it) }
                    },
                    onPlayDownloadedQueue = { list, idx ->
                        playerVm.playbackController.playQueue(list, idx)
                    },
                    onRemoveDownload = libraryVm::removeDownload,
                    onOpenArtist = { artistArg ->
                        showBottomPlaylists = false
                        openArtist(artistArg)
                    },
                )
            }

            playlistPickerSong?.let { song ->
                AddToPlaylistDialog(
                    song = song,
                    playlists = localPlaylists,
                    onDismiss = { playlistPickerSong = null },
                    onSelectPlaylist = { playlistId -> libraryVm.addSongToPlaylist(playlistId, song) },
                    onCreateAndAdd = { name -> libraryVm.createPlaylist(name, song) },
                )
            }
        }
    }
}
