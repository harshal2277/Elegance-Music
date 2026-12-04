package com.elegance.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.elegance.music.ui.components.AddToPlaylistDialog
import com.elegance.music.ui.components.BottomMusicDock
import com.elegance.music.ui.components.BottomPlaylistSheet
import com.elegance.music.ui.components.FloatingSidebar
import com.elegance.music.ui.components.NavDestination
import com.elegance.music.ui.screens.CollectionDetailScreen
import com.elegance.music.ui.screens.HomeScreen
import com.elegance.music.ui.screens.LibraryScreen
import com.elegance.music.ui.screens.LoginScreen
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
        installSplashScreen()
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

        setContent {
            val settingsVm: SettingsViewModel = hiltViewModel()
            val settings by settingsVm.settings.collectAsState()

            EleganceTheme(themeMode = settings.themeMode) {
                EleganceRootScreen(settingsVm = settingsVm)
            }
        }
    }
}

@Composable
private fun EleganceRootScreen(settingsVm: SettingsViewModel) {
    val mono = LocalMonochrome.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavDestination.HOME.route

    val homeVm: HomeViewModel = hiltViewModel()
    val searchVm: SearchViewModel = hiltViewModel()
    val libraryVm: LibraryViewModel = hiltViewModel()
    val playerVm: PlayerViewModel = hiltViewModel()

    val settings by settingsVm.settings.collectAsState()
    val session by settingsVm.session.collectAsState()
    val homeState by homeVm.state.collectAsState()
    val searchState by searchVm.state.collectAsState()
    val searchHistory by searchVm.searchHistory.collectAsState()
    val localPlaylists by libraryVm.localPlaylists.collectAsState()
    val likedSongs by libraryVm.likedSongs.collectAsState()
    val recentSongs by libraryVm.recentSongs.collectAsState()
    val remoteLibrary by libraryVm.remote.collectAsState()
    val playback by playerVm.playbackState.collectAsState()
    val isCurrentLiked by playerVm.isCurrentLiked.collectAsState()
    val lyrics by playerVm.lyrics.collectAsState()
    val lyricsLoading by playerVm.lyricsLoading.collectAsState()

    var sidebarExpanded by remember { mutableStateOf(false) }
    var showPlayerSheet by remember { mutableStateOf(false) }
    var showBottomPlaylists by remember { mutableStateOf(false) }
    var playlistPickerSong by remember { mutableStateOf<SongItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playback.errorMessage) {
        val msg = playback.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        playerVm.playbackController.clearError()
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = mono.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding().padding(bottom = 68.dp),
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
                startDestination = NavDestination.HOME.route,
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
            ) {
                composable(NavDestination.HOME.route) {
                    HomeScreen(
                        state = homeState,
                        session = session,
                        currentSongId = playback.currentSong?.id,
                        onSelectChip = homeVm::selectChip,
                        onRefresh = homeVm::refresh,
                        onPlaySong = { playerVm.playbackController.playSong(it) },
                        onOpenAlbum = { navigateTo("album/$it") },
                        onOpenPlaylist = { navigateTo("playlist/$it") },
                        onOpenArtist = { navigateTo("artist/$it") },
                        onOpenAccount = { navigateTo(NavDestination.ACCOUNT.route) },
                    )
                }

                composable(NavDestination.SEARCH.route) {
                    SearchScreen(
                        state = searchState,
                        history = searchHistory,
                        currentSongId = playback.currentSong?.id,
                        onQueryChange = searchVm::onQueryChanged,
                        onSubmitSearch = { searchVm.submitSearch(it) },
                        onSelectTab = searchVm::selectTab,
                        onDeleteHistory = searchVm::deleteHistoryQuery,
                        onClearHistory = searchVm::clearHistory,
                        onPlaySong = { playerVm.playbackController.playSong(it) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onOpenAlbum = { navigateTo("album/$it") },
                        onOpenPlaylist = { navigateTo("playlist/$it") },
                        onOpenArtist = { navigateTo("artist/$it") },
                    )
                }

                composable(NavDestination.LIBRARY.route) {
                    LibraryScreen(
                        likedSongs = likedSongs,
                        recentSongs = recentSongs,
                        localPlaylists = localPlaylists,
                        remote = remoteLibrary,
                        isLoggedIn = session.isLoggedIn,
                        currentSongId = playback.currentSong?.id,
                        initialTab = 0,
                        onSyncYouTube = libraryVm::syncYouTubeLibrary,
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onToggleLike = libraryVm::toggleLike,
                        onCreatePlaylist = { libraryVm.createPlaylist(it) },
                        onDeletePlaylist = libraryVm::deletePlaylist,
                        onOpenRemotePlaylist = { navigateTo("playlist/$it") },
                        onOpenRemoteAlbum = { navigateTo("album/$it") },
                        onOpenLogin = { navigateTo(NavDestination.ACCOUNT.route) },
                    )
                }

                composable(NavDestination.PLAYLISTS.route) {
                    LibraryScreen(
                        likedSongs = likedSongs,
                        recentSongs = recentSongs,
                        localPlaylists = localPlaylists,
                        remote = remoteLibrary,
                        isLoggedIn = session.isLoggedIn,
                        currentSongId = playback.currentSong?.id,
                        initialTab = 2,
                        onSyncYouTube = libraryVm::syncYouTubeLibrary,
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onToggleLike = libraryVm::toggleLike,
                        onCreatePlaylist = { libraryVm.createPlaylist(it) },
                        onDeletePlaylist = libraryVm::deletePlaylist,
                        onOpenRemotePlaylist = { navigateTo("playlist/$it") },
                        onOpenRemoteAlbum = { navigateTo("album/$it") },
                        onOpenLogin = { navigateTo(NavDestination.ACCOUNT.route) },
                    )
                }

                composable(NavDestination.ACCOUNT.route) {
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

                composable(NavDestination.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        session = session,
                        onSetThemeMode = settingsVm::setThemeMode,
                        onSetAudioQuality = settingsVm::setAudioQuality,
                        onSetSkipSilence = settingsVm::setSkipSilence,
                        onSetAutoCollapseSidebar = settingsVm::setAutoCollapseSidebar,
                        onClearCache = settingsVm::clearMediaCache,
                        onOpenAccount = { navigateTo(NavDestination.ACCOUNT.route) },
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
                    CollectionDetailScreen(
                        state = state,
                        currentSongId = playback.currentSong?.id,
                        onBack = { navController.popBackStack() },
                        onRetry = { vm.loadPlaylist(id) },
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onOpenAlbum = { navigateTo("album/$it") },
                        onOpenPlaylist = { navigateTo("playlist/$it") },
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
                    CollectionDetailScreen(
                        state = state,
                        currentSongId = playback.currentSong?.id,
                        onBack = { navController.popBackStack() },
                        onRetry = { vm.loadAlbum(id) },
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onOpenAlbum = { navigateTo("album/$it") },
                        onOpenPlaylist = { navigateTo("playlist/$it") },
                    )
                }

                composable(
                    route = "artist/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val vm: CollectionViewModel = hiltViewModel()
                    LaunchedEffect(id) { vm.loadArtist(id) }
                    val state by vm.state.collectAsState()
                    CollectionDetailScreen(
                        state = state,
                        currentSongId = playback.currentSong?.id,
                        onBack = { navController.popBackStack() },
                        onRetry = { vm.loadArtist(id) },
                        onPlayQueue = { list, idx -> playerVm.playbackController.playQueue(list, idx) },
                        onPlayNext = { playerVm.playbackController.addToQueueNext(it) },
                        onAddToPlaylist = { playlistPickerSong = it },
                        onOpenAlbum = { navigateTo("album/$it") },
                        onOpenPlaylist = { navigateTo("playlist/$it") },
                    )
                }
            }

            if (sidebarExpanded) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { sidebarExpanded = false },
                            ),
                )
            }

            if (currentRoute != NavDestination.ACCOUNT.route) {
                val sidebarStartPadding by animateDpAsState(
                    targetValue = if (sidebarExpanded) 10.dp else 0.dp,
                    label = "sidebarStart",
                )
                FloatingSidebar(
                    currentRoute = currentRoute,
                    expanded = sidebarExpanded,
                    isLoggedIn = session.isLoggedIn,
                    onToggleExpanded = { sidebarExpanded = !sidebarExpanded },
                    onSelectDestination = { dest ->
                        navigateTo(dest.route)
                        if (settings.autoCollapseSidebar) {
                            sidebarExpanded = false
                        }
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(start = sidebarStartPadding, bottom = 68.dp),
                )

                BottomMusicDock(
                    playback = playback,
                    playlistCount = localPlaylists.size + homeState.youtubePlaylists.size,
                    onOpenPlayer = { showPlayerSheet = true },
                    onTogglePlayPause = { playerVm.playbackController.togglePlayPause() },
                    onSkipNext = { playerVm.playbackController.skipNext() },
                    onOpenBottomPlaylists = { showBottomPlaylists = true },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            AnimatedVisibility(
                visible = showPlayerSheet && playback.currentSong != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                PlayerSheet(
                    playback = playback,
                    isLiked = isCurrentLiked,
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
                    onAddToPlaylist = { playlistPickerSong = it },
                    onOpenQueuePlaylists = {
                        showPlayerSheet = false
                        showBottomPlaylists = true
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
                    onDismiss = { showBottomPlaylists = false },
                    onSelectQueueIndex = { playerVm.playbackController.playQueueIndex(it) },
                    onRemoveQueueIndex = { playerVm.playbackController.removeFromQueue(it) },
                    onToggleShuffle = { playerVm.playbackController.toggleShuffle() },
                    onCycleRepeat = { playerVm.playbackController.cycleRepeat() },
                    onPlayLocalPlaylist = { entry ->
                        val songs = entry.songs.map { it.toSongItem() }
                        if (songs.isNotEmpty()) playerVm.playbackController.playQueue(songs, 0)
                    },
                    onOpenRemotePlaylist = { id -> navigateTo("playlist/$id") },
                    onCreatePlaylist = { name, firstSong ->
                        libraryVm.createPlaylist(name, firstSong)
                    },
                    onAddCurrentSongToPlaylist = { playlistId ->
                        playback.currentSong?.let { libraryVm.addSongToPlaylist(playlistId, it) }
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
