package com.muhil.music.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.hilt.navigation.compose.hiltViewModel
import android.net.Uri
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import com.muhil.music.ui.screens.home.MusicViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.muhil.music.ui.screens.auth.*
import com.muhil.music.ui.screens.home.HomeScreen
import com.muhil.music.ui.screens.library.*
import com.muhil.music.ui.screens.player.NowPlayingScreen
import com.muhil.music.ui.screens.lyrics.LyricsScreen
import com.muhil.music.ui.screens.search.SearchScreen
import com.muhil.music.ui.screens.settings.SettingsScreen
import com.muhil.music.ui.screens.playlists.*
import com.muhil.music.ui.screens.profile.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment

sealed class Screen(val route: String) {
    object Splash      : Screen("splash")
    object Login       : Screen("login")
    object Register    : Screen("register")
    object ForgotPw    : Screen("forgot_password")
    object PhoneLogin  : Screen("phone_login")
    object OtpVerify   : Screen("otp_verify/{verificationId}") {
        fun route(verificationId: String) = "otp_verify/${Uri.encode(verificationId)}"
    }
    object Home        : Screen("home")
    object Search      : Screen("search") {
        const val pattern = "search?query={query}"
        fun route(query: String) = "search?query=${Uri.encode(query)}"
    }
    object LocalSongs : Screen("local_songs")
    object LocalCollection : Screen("local_collection/{type}/{id}") {
        fun route(type: String, id: Long) = "local_collection/$type/$id"
    }
    object PlaylistDetail : Screen("playlist/{playlistId}") {
        fun route(id: String) = "playlist/${Uri.encode(id)}"
    }
    object AllSongs    : Screen("all_songs")
    object Albums      : Screen("albums")
    object Artists     : Screen("artists")
    object Playlists   : Screen("playlists")
    object NowPlaying  : Screen("now_playing")
    object Lyrics      : Screen("lyrics")
    object Favorites   : Screen("favorites")
    object RecentPlay  : Screen("recent")
    object Settings    : Screen("settings")
    object ProfileSettings : Screen("profile_settings")
    object CreatePlaylist : Screen("create_playlist")
}

@Composable
fun MuhilNavGraph(authViewModel: AuthViewModel = hiltViewModel(), profileViewModel: IsaiProfileViewModel = hiltViewModel()) {
    val session by authViewModel.uiState.collectAsState()
    val account by profileViewModel.state.collectAsState()
    val uid = authViewModel.currentUser?.uid
    if (session.isLoggedIn && (uid == null || account.uid != uid)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (session.isLoggedIn && account.profile?.completed != true) {
        key(uid) {
            IsaiProfileScreen(initial = account.profile, onSave = profileViewModel::save,
                onExit = authViewModel::signOut, editing = false)
        }
        return
    }
    // Authentication owns the graph lifetime, not a navigational callback.
    // Signing out or losing the Firebase session discards every protected back-stack entry.
    key(session.isLoggedIn, uid) {
        val navController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = if (session.isLoggedIn) Screen.Home.route else Screen.Login.route
        ) {
            if (!session.isLoggedIn) {
                composable(Screen.Login.route) {
                    LoginScreen(
                        viewModel = authViewModel,
                        onNavigateToHome = {},
                        onNavigateToRegister = { authViewModel.clearError(); navController.navigate(Screen.Register.route) },
                        onNavigateToForgot = { authViewModel.clearError(); navController.navigate(Screen.ForgotPw.route) },
                        onNavigateToPhone = { authViewModel.clearError(); navController.navigate(Screen.PhoneLogin.route) }
                    )
                }
                composable(Screen.Register.route) {
                    RegisterScreen(
                        viewModel = authViewModel,
                        onNavigateToLogin = { authViewModel.clearError(); navController.popBackStack() },
                        onRegistered = {}
                    )
                }
                composable(Screen.ForgotPw.route) {
                    ForgotPasswordScreen(viewModel = authViewModel, onBack = { authViewModel.clearError(); navController.popBackStack() })
                }
                if (authViewModel.phoneAuthAvailable) {
                    composable(Screen.PhoneLogin.route) {
                        PhoneLoginScreen(
                            viewModel = authViewModel,
                            onOtpSent = { verificationId -> navController.navigate(Screen.OtpVerify.route(verificationId)) },
                            onBack = { authViewModel.clearError(); navController.popBackStack() },
                            onVerified = {}
                        )
                    }
                    composable(Screen.OtpVerify.route) { backStackEntry ->
                        OtpVerifyScreen(
                            viewModel = authViewModel,
                            verificationId = backStackEntry.arguments?.getString("verificationId").orEmpty(),
                            onVerified = {},
                            onBack = { authViewModel.clearError(); navController.popBackStack() }
                        )
                    }
                }
            } else {
                composable(Screen.Home.route) {
                    HomeScreen(
                        navController = navController, profile = account.profile
                    )
                }
                composable(
                    Screen.Search.pattern,
                    arguments = listOf(navArgument("query") { defaultValue = "" })
                ) { entry ->
                    SearchScreen(
                        navController = navController,
                        viewModel = sharedMusicViewModel(navController, entry),
                        initialQuery = entry.arguments?.getString("query").orEmpty()
                    )
                }
                composable(Screen.LocalSongs.route) { entry ->
                    AllSongsScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry), localOnly = true)
                }
                composable(Screen.LocalCollection.route) { entry ->
                    LocalCollectionScreen(
                        navController = navController,
                        viewModel = sharedMusicViewModel(navController, entry),
                        type = entry.arguments?.getString("type").orEmpty(),
                        id = entry.arguments?.getString("id")?.toLongOrNull()
                    )
                }
                composable(Screen.PlaylistDetail.route) { entry ->
                    PlaylistDetailScreen(
                        navController = navController,
                        playlistId = entry.arguments?.getString("playlistId").orEmpty(),
                        musicViewModel = sharedMusicViewModel(navController, entry)
                    )
                }
                composable(Screen.AllSongs.route) { entry ->
                    AllSongsScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.Albums.route) { entry ->
                    AlbumsScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.Artists.route) { entry ->
                    ArtistsScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.Playlists.route) {
                    PlaylistsScreen(navController = navController)
                }
                composable(Screen.NowPlaying.route) { entry ->
                    NowPlayingScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.Lyrics.route) { entry ->
                    LyricsScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.Favorites.route) { entry ->
                    FavoritesScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.RecentPlay.route) { entry ->
                    RecentlyPlayedScreen(navController = navController, viewModel = sharedMusicViewModel(navController, entry))
                }
                composable(Screen.Settings.route) { entry ->
                    SettingsScreen(navController = navController, musicViewModel = sharedMusicViewModel(navController, entry), profile = account.profile, onEditProfile = { navController.navigate(Screen.ProfileSettings.route) })
                }
                composable(Screen.ProfileSettings.route) {
                    IsaiProfileScreen(initial = account.profile, onSave = {
                        profileViewModel.save(it)
                        navController.popBackStack()
                    }, onExit = { navController.popBackStack() }, editing = true)
                }
                composable(Screen.CreatePlaylist.route) {
                    CreatePlaylistScreen(navController = navController)
                }
            }
        }
    }
}

@Composable
private fun sharedMusicViewModel(navController: NavHostController, entry: NavBackStackEntry): MusicViewModel {
    val homeEntry = remember(entry) { navController.getBackStackEntry(Screen.Home.route) }
    return hiltViewModel(homeEntry)
}
