package com.muhil.music.ui.screens.home

import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.muhil.music.domain.model.Song
import com.muhil.music.domain.model.IsaiProfile
import com.muhil.music.domain.model.IsaiPreferences
import com.muhil.music.ui.components.*
import com.muhil.music.ui.navigation.Screen
import com.muhil.music.ui.theme.*
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    navController: NavController, profile: IsaiProfile? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.loadLocalLibrary(true)
        }
    }
    val preferredArtists = profile?.favoriteArtists.orEmpty()
    val personalizedSongs = remember(uiState.localSongs, profile) {
        IsaiPreferences.rank(uiState.localSongs, profile ?: IsaiProfile()).take(30)
    }
    val genres = remember(uiState.localSongs, preferredArtists) {
        (listOf("All") + preferredArtists + uiState.localSongs.mapNotNull { it.genre }).distinct().take(12)
    }

    Scaffold(
        containerColor = BgBlack,
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().background(isaiBackdrop()).padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                // 1. Header with greeting and Isai Logo
                item {
                    HomeHeader(
                        onSettingsClick = { navController.navigate(Screen.Settings.route) },
                        firstName = profile?.firstName.orEmpty()
                    )
                }

                if (!uiState.hasPermission) {
                    item {
                        TextButton(onClick = { navController.navigate(Screen.LocalSongs.route) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text("Grant audio access to discover your full songs", color = GoldPrimary)
                        }
                    }
                }

                if (profile != null) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).isaiGlassPanel().padding(12.dp)) {
                            Text("Your music preferences", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(profile.languages.joinToString(" • "), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                            if (profile.dataSaver) Text("Offline audio • Data saver on", color = GoldLight, style = MaterialTheme.typography.labelSmall)
                            Text("Full audio from this device. Online catalog awaits authorized access.", color = TextTertiary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // 2. Current-song mini controller near top of screen (as requested)
                if (playbackState.currentSong != null) {
                    item {
                        MiniNowPlayingBar(
                            song = playbackState.currentSong,
                            isPlaying = playbackState.isPlaying,
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onClick = { navController.navigate(Screen.NowPlaying.route) },
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                    }
                }

                // 3. Quick Navigation Chips (Library, Playlists, Favorites, Local)
                item {
                    HomeQuickNavRow(
                        navController = navController,
                        onLocalClick = {
                            navController.navigate(Screen.LocalSongs.route)
                        }
                    )
                }

                // 4. Genre Filter Discovery Chips
                item {
                    Text(
                        text = "Explore your library",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(genres) { genre ->
                            val isSelected = uiState.selectedGenre.equals(genre, ignoreCase = true)
                            Surface(
                                onClick = { viewModel.selectGenre(genre) },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) GoldPrimary else BgCard,
                                border = BorderStroke(1.dp, if (isSelected) GoldLight else GoldPrimary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) BgBlack else TextPrimary
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // 5. Genre-Specific Songs (when a specific genre is selected)
                if (uiState.selectedGenre != "All" && uiState.genreSongs.isNotEmpty()) {
                    item {
                        SectionHeader("${uiState.selectedGenre} Hits") { navController.navigate(Screen.Search.route(uiState.selectedGenre)) }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(uiState.genreSongs) { song ->
                                FeaturedSongCard(
                                    song = song,
                                    isPlaying = playbackState.currentSong?.id == song.id && playbackState.isPlaying,
                                    onClick = {
                                        viewModel.playSongs(uiState.genreSongs, uiState.genreSongs.indexOf(song))
                                        navController.navigate(Screen.NowPlaying.route)
                                    }
                                )
                            }
                        }
                    }
                }

                // 6. Featured Web Songs (Primary Online Discovery)
                item {
                    SectionHeader(if (preferredArtists.any { n -> uiState.localSongs.any { it.artist.contains(n, true) } }) "For you" else "Recently added") {
                        navController.navigate(Screen.Search.route)
                    }
                }

                if (uiState.isLocalLoading && personalizedSongs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = GoldPrimary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("Reading your audio library...", style = MaterialTheme.typography.bodySmall.copy(color = SilverMid))
                            }
                        }
                    }
                } else if (personalizedSongs.isNotEmpty()) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(personalizedSongs) { song ->
                                FeaturedSongCard(
                                    song = song,
                                    isPlaying = playbackState.currentSong?.id == song.id && playbackState.isPlaying,
                                    onClick = {
                                        viewModel.playSongs(personalizedSongs, personalizedSongs.indexOf(song))
                                        navController.navigate(Screen.NowPlaying.route)
                                    }
                                )
                            }
                        }
                    }
                }

                // 7. Popular Artists
                if (uiState.topArtists.isNotEmpty()) {
                    item {
                        SectionHeader("Artists in your library") { navController.navigate(Screen.Artists.route) }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(uiState.topArtists) { artist ->
                                ArtistCircleCard(
                                    artist = artist,
                                    onClick = {
                                        navController.navigate(Screen.Search.route(artist.name))
                                    }
                                )
                            }
                        }
                    }
                }

                // 8. Trending Albums
                if (uiState.trendingAlbums.isNotEmpty()) {
                    item {
                        SectionHeader("Albums in your library") { navController.navigate(Screen.Albums.route) }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(uiState.trendingAlbums) { album ->
                                AlbumSquareCard(
                                    album = album,
                                    onClick = {
                                        navController.navigate(Screen.Search.route(album.title))
                                    }
                                )
                            }
                        }
                    }
                }

                // 9. Recently Played
                if (uiState.recentlyPlayed.isNotEmpty()) {
                    item {
                        SectionHeader("Recently Played") { navController.navigate(Screen.RecentPlay.route) }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.recentlyPlayed.take(8)) { recent ->
                                MiniSongCard(
                                    title = recent.title,
                                    artist = recent.artist,
                                    artUri = recent.albumArtUri,
                                    onClick = {
                                        viewModel.playSong(recent.toSong())
                                        navController.navigate(Screen.NowPlaying.route)
                                    }
                                )
                            }
                        }
                    }
                }

                // 10. Favorites
                if (uiState.favoriteSongs.isNotEmpty()) {
                    item {
                        SectionHeader("Favorites") { navController.navigate(Screen.Favorites.route) }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.favoriteSongs.take(8)) { song ->
                                MiniSongCard(
                                    title = song.title,
                                    artist = song.artist,
                                    artUri = song.albumArtUri,
                                    onClick = {
                                        viewModel.playSong(song)
                                        navController.navigate(Screen.NowPlaying.route)
                                    }
                                )
                            }
                        }
                    }
                }

                // 11. Local Device Audio Banner (Secondary Feature)
                item {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        onClick = {
                            navController.navigate(Screen.LocalSongs.route)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = BgCard,
                        border = BorderStroke(1.dp, SilverDark.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Device Audio Files",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                )
                                Text(
                                    "Tap to browse and play MP3 files stored on this phone",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary)
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = SilverDark
                            )
                        }
                    }
                }
            }

            // 12. Floating Search Bar near bottom of screen (as requested)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
            ) {
                FloatingSearchBar(onClick = { navController.navigate(Screen.Search.route) })
            }
        }
    }
}

@Composable
fun HomeHeader(onSettingsClick: () -> Unit, firstName: String = "") {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(BgDeepNavy, BgBlack)))
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            AsyncImage(
                model = "android.resource://com.muhil.music/drawable/isai_logo",
                contentDescription = "Isai Logo",
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Isai",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.horizontalGradient(listOf(GoldDark, GoldPrimary, GoldLight))
                    )
                )
                Text(if (firstName.isBlank()) greeting else "$greeting, $firstName", style = MaterialTheme.typography.bodySmall.copy(color = SilverMid))
            }
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = SilverLight)
            }
        }
    }
}

@Composable
fun HomeQuickNavRow(
    navController: NavController,
    onLocalClick: () -> Unit
) {
    val items = listOf(
        Triple(Icons.Rounded.Favorite,   "Favorites",  { navController.navigate(Screen.Favorites.route) }),
        Triple(Icons.Rounded.QueueMusic, "Playlists",  { navController.navigate(Screen.Playlists.route) }),
        Triple(Icons.Rounded.Album,      "Albums",     { navController.navigate(Screen.Albums.route) }),
        Triple(Icons.Rounded.Person,     "Artists",    { navController.navigate(Screen.Artists.route) }),
        Triple(Icons.Rounded.Folder,     "Local MP3s", onLocalClick)
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items) { (icon, label, onClick) ->
            QuickNavChip(icon = icon, label = label, onClick = onClick)
        }
    }
}

@Composable
fun QuickNavChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = IsaiGlassFill,
        border = BorderStroke(1.dp, IsaiGlassEdge)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary))
        }
    }
}

@Composable
fun SectionHeader(title: String, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        )
    }
}

@Composable
fun MiniSongCard(title: String, artist: String, artUri: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(115.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AlbumArtImage(
            uri = artUri,
            modifier = Modifier.size(105.dp),
            cornerRadius = 12.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            artist,
            style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FloatingSearchBar(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(32.dp),
        color = IsaiGlassFill,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, IsaiGlassHighlight),
        modifier = Modifier.padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                "Search your songs, artists, albums...",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextTertiary)
            )
        }
    }
}
