package com.muhil.music.ui.screens.library

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.muhil.music.ui.components.*
import com.muhil.music.ui.navigation.Screen
import com.muhil.music.ui.screens.home.MusicViewModel
import com.muhil.music.ui.theme.*

@Composable
fun AllSongsScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    navController: NavController,
    localOnly: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()
    val playback by viewModel.playbackState.collectAsState()
    val songs = if (localOnly) uiState.localSongs else uiState.allSongs
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.loadLocalLibrary(it)
    }
    LaunchedEffect(localOnly) {
        if (localOnly) {
            val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            viewModel.loadLocalLibrary(granted)
            if (!granted) launcher.launch(permission)
        }
    }

    Scaffold(
        containerColor = BgBlack,
        topBar = {
            MuhilTopBar(
                title = "${if (localOnly) "Local songs" else "All songs"} (${songs.size})",
                onBack = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = {
                        if (songs.isNotEmpty()) {
                            viewModel.playSongs(songs.shuffled())
                            navController.navigate(Screen.NowPlaying.route)
                        }
                    }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle All", tint = GoldPrimary)
                    }
                }
            )
        }
    ) { padding ->
        if (localOnly && !uiState.hasPermission) {
            Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Allow access to audio files to browse your device.", color = TextPrimary)
                TextButton(onClick = { launcher.launch(permission) }) { Text("Grant audio access", color = GoldPrimary) }
            }
        } else if (localOnly && uiState.isLocalLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldPrimary)
            }
        } else if (songs.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(if (localOnly) uiState.localError ?: "No local audio found" else "No songs available", color = TextPrimary)
                if (localOnly) TextButton(onClick = { viewModel.loadLocalLibrary(true) }) { Text("Refresh", color = GoldPrimary) }
            }
        } else LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(songs) { song ->
                SongListItem(
                    song = song,
                    isFavorite = song.id in uiState.favoriteSongIds,
                    isPlaying = playback.currentSong?.id == song.id && playback.isPlaying,
                    onClick = {
                        viewModel.playSongs(songs, songs.indexOf(song))
                        navController.navigate(Screen.NowPlaying.route)
                    },
                    onFavoriteClick = { viewModel.toggleFavorite(song) }
                )
                GoldDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
fun AlbumsScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    navController: NavController
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = BgBlack,
        topBar = { MuhilTopBar(title = "Albums", onBack = { navController.popBackStack() }) }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items((uiState.localAlbums + uiState.trendingAlbums).distinctBy { it.isOnline to it.id }) { album ->
                AlbumCard(
                    title = album.title,
                    artist = album.artist,
                    artUri = album.artUri,
                    songCount = album.songCount,
                    onClick = { navController.navigate(if (album.isOnline) Screen.Search.route(album.title) else Screen.LocalCollection.route("album", album.id)) }
                )
            }
        }
    }
}

@Composable
fun AlbumCard(title: String, artist: String, artUri: String?, songCount: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = BgCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            AlbumArtImage(
                uri = artUri,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                cornerRadius = 0.dp
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold, color = TextPrimary
                ), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$artist • $songCount songs", style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun ArtistsScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    navController: NavController
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = BgBlack,
        topBar = { MuhilTopBar(title = "Artists", onBack = { navController.popBackStack() }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items((uiState.localArtists + uiState.topArtists).distinctBy { it.isOnline to it.id }) { artist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate(if (artist.isOnline) Screen.Search.route(artist.name) else Screen.LocalCollection.route("artist", artist.id)) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtImage(uri = artist.artUri, modifier = Modifier.size(56.dp), cornerRadius = 28.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(artist.name, style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold, color = TextPrimary
                        ))
                        Text("${artist.songCount} songs • ${artist.albumCount} albums",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary))
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = TextTertiary)
                }
                GoldDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    navController: NavController
) {
    val uiState by viewModel.uiState.collectAsState()
    val playback by viewModel.playbackState.collectAsState()
    val favSongs = viewModel.getFavoriteSongs()

    Scaffold(
        containerColor = BgBlack,
        topBar = { MuhilTopBar(title = "Favorites (${favSongs.size})", onBack = { navController.popBackStack() }) }
    ) { padding ->
        if (favSongs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.FavoriteBorder, null, tint = GoldPrimary.copy(alpha = 0.4f), modifier = Modifier.size(80.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("No Favorites Yet", style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary, fontWeight = FontWeight.Bold))
                    Text("Tap the heart icon on a song to add it here", style = MaterialTheme.typography.bodyMedium.copy(color = TextTertiary),
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(favSongs) { song ->
                    SongListItem(
                        song = song, isFavorite = true,
                        isPlaying = playback.currentSong?.id == song.id && playback.isPlaying,
                        onClick = { viewModel.playSongs(favSongs, favSongs.indexOf(song)); navController.navigate(Screen.NowPlaying.route) },
                        onFavoriteClick = { viewModel.toggleFavorite(song) }
                    )
                    GoldDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
fun RecentlyPlayedScreen(
    viewModel: MusicViewModel = hiltViewModel(),
    navController: NavController
) {
    val uiState by viewModel.uiState.collectAsState()
    val playback by viewModel.playbackState.collectAsState()

    Scaffold(
        containerColor = BgBlack,
        topBar = { MuhilTopBar(title = "Recently Played", onBack = { navController.popBackStack() }) }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            itemsIndexed(uiState.recentlyPlayed) { index, recent ->
                val recentSongs = uiState.recentlyPlayed.map { it.toSong() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.playSongs(recentSongs, index)
                            navController.navigate(Screen.NowPlaying.route)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtImage(uri = recent.albumArtUri, modifier = Modifier.size(52.dp), cornerRadius = 8.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(recent.title, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(recent.artist, style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary), maxLines = 1)
                    }
                    Icon(Icons.Rounded.History, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                }
                GoldDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
fun LocalCollectionScreen(
    navController: NavController,
    viewModel: MusicViewModel,
    type: String,
    id: Long?
) {
    val uiState by viewModel.uiState.collectAsState()
    val playback by viewModel.playbackState.collectAsState()
    val seed = uiState.localSongs.find { it.id == id }
    val songs = if (seed == null) emptyList() else when (type) {
        "album" -> uiState.localSongs.filter { it.album == seed.album && it.artist == seed.artist }
        "artist" -> uiState.localSongs.filter { it.artist == seed.artist }
        else -> emptyList()
    }
    Scaffold(containerColor = BgBlack, topBar = {
        MuhilTopBar(title = if (type == "album") seed?.album ?: "Album" else seed?.artist ?: "Artist",
            onBack = { navController.popBackStack() })
    }) { padding ->
        if (songs.isEmpty()) Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("No local tracks available", color = TextPrimary)
        } else LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                TextButton(onClick = { viewModel.playSongs(songs); navController.navigate(Screen.NowPlaying.route) }) {
                    Text("Play all", color = GoldPrimary)
                }
            }
            itemsIndexed(songs) { index, song ->
                SongListItem(song = song, isFavorite = song.id in uiState.favoriteSongIds,
                    isPlaying = playback.currentSong?.id == song.id && playback.isPlaying,
                    onClick = { viewModel.playSongs(songs, index); navController.navigate(Screen.NowPlaying.route) },
                    onFavoriteClick = { viewModel.toggleFavorite(song) })
            }
        }
    }
}
