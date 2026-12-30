package com.muhil.music.ui.screens.playlists

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.muhil.music.data.local.entity.PlaylistEntity
import com.muhil.music.data.local.entity.PlaylistSongEntity
import com.muhil.music.domain.model.Song
import com.muhil.music.ui.screens.home.MusicViewModel
import com.muhil.music.data.repository.MusicRepository
import com.muhil.music.ui.components.*
import com.muhil.music.ui.navigation.Screen
import com.muhil.music.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {
    val playlists: StateFlow<List<PlaylistEntity>> = repository.getAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val error = MutableStateFlow<String?>(null)

    fun createPlaylist(name: String, onCreated: () -> Unit) {
        error.value = null
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.createPlaylist(trimmed)
                onCreated()
            } catch (e: Exception) {
                error.value = "Unable to create playlist."
            }
        }
    }

    fun songs(id: String): Flow<List<PlaylistSongEntity>> = repository.getPlaylistSongs(id)

    fun addSong(id: String, song: Song) {
        viewModelScope.launch {
            try { repository.addSongToPlaylist(id, song) }
            catch (e: Exception) { error.value = "Unable to add song." }
        }
    }

    fun removeSong(id: String, songId: Long) {
        viewModelScope.launch {
            try { repository.removeSongFromPlaylist(id, songId) }
            catch (e: Exception) { error.value = "Unable to remove song." }
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            try { repository.deletePlaylist(id) }
            catch (e: Exception) { error.value = "Unable to delete playlist." }
        }
    }
}

@Composable
fun PlaylistsScreen(
    viewModel: PlaylistViewModel = hiltViewModel(),
    navController: NavController
) {
    val playlists by viewModel.playlists.collectAsState()
    var deleteTarget by remember { mutableStateOf<PlaylistEntity?>(null) }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete playlist?") },
            text = { Text("Remove ${target.name}? Audio files will not be deleted.") },
            confirmButton = { TextButton(onClick = { viewModel.deletePlaylist(target.id); deleteTarget = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = BgBlack,
        topBar = {
            MuhilTopBar(
                title = "Playlists",
                onBack = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.CreatePlaylist.route) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create Playlist", tint = GoldPrimary)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.CreatePlaylist.route) },
                containerColor = GoldPrimary, contentColor = BgBlack
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create Playlist")
            }
        }
    ) { padding ->
        if (playlists.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.QueueMusic, null, tint = GoldPrimary.copy(alpha = 0.4f), modifier = Modifier.size(80.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("No Playlists Yet", style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary, fontWeight = FontWeight.Bold))
                    Text("Create your first playlist", style = MaterialTheme.typography.bodyMedium.copy(color = TextTertiary), modifier = Modifier.padding(top = 8.dp))
                    Spacer(Modifier.height(20.dp))
                    GoldGradientButton(text = "Create Playlist",
                        onClick = { navController.navigate(Screen.CreatePlaylist.route) },
                        modifier = Modifier.padding(horizontal = 40.dp))
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(playlists) { playlist ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable { navController.navigate(Screen.PlaylistDetail.route(playlist.id)) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(56.dp)
                                .background(BgCard, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.QueueMusic, null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(playlist.name, style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold, color = TextPrimary),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Playlist", style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary))
                        }
                        IconButton(onClick = { deleteTarget = playlist }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = TextTertiary)
                        }
                    }
                    GoldDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistScreen(
    viewModel: PlaylistViewModel = hiltViewModel(),
    navController: NavController
) {
    var name by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val error by viewModel.error.collectAsState()
    LaunchedEffect(error) { if (error != null) saving = false }

    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BgDeepNavy, BgBlack)))) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Spacer(Modifier.height(40.dp))
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back", tint = GoldPrimary)
            }
            Spacer(Modifier.height(24.dp))
            Text("Create Playlist", style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                brush = Brush.horizontalGradient(listOf(GoldDark, GoldPrimary, GoldLight))
            ))
            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist Name", color = SilverDark) },
                leadingIcon = { Icon(Icons.Rounded.QueueMusic, null, tint = GoldPrimary) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = SilverDark.copy(alpha = 0.3f),
                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = GoldPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                singleLine = true
            )
            Spacer(Modifier.height(24.dp))
            error?.let { Text(it, color = ErrorRed) }
            GoldGradientButton(
                text = if (saving) "Creating…" else "Create",
                onClick = {
                    if (name.isNotBlank()) {
                        saving = true
                        viewModel.createPlaylist(name) { navController.popBackStack() }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && !saving
            )
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    navController: NavController,
    playlistId: String,
    musicViewModel: MusicViewModel,
    viewModel: PlaylistViewModel = hiltViewModel()
) {
    val playlists by viewModel.playlists.collectAsState()
    val flow = remember(playlistId) { viewModel.songs(playlistId) }
    val rows by flow.collectAsState(initial = emptyList())
    val songs = rows.map { it.toSong() }
    val music by musicViewModel.uiState.collectAsState()
    val playback by musicViewModel.playbackState.collectAsState()
    val error by viewModel.error.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    val available = (music.localSongs + music.favoriteSongs).distinctBy { it.id }
        .filterNot { candidate -> songs.any { it.id == candidate.id } }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add songs") },
            text = {
                Column {
                    if (available.isEmpty()) {
                        Text("Open Local MP3s or favorite a song first.")
                        TextButton(onClick = { showAdd = false; navController.navigate(Screen.LocalSongs.route) }) { Text("Browse device audio") }
                    } else LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(available, key = { it.id }) { song ->
                            SongListItem(song = song, onClick = { viewModel.addSong(playlistId, song) })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAdd = false }) { Text("Done") } }
        )
    }

    Scaffold(
        containerColor = BgBlack,
        topBar = { MuhilTopBar(
            title = playlists.find { it.id == playlistId }?.name ?: "Playlist",
            onBack = { navController.popBackStack() },
            actions = { IconButton(onClick = { showAdd = true }) { Icon(Icons.Rounded.Add, "Add songs", tint = GoldPrimary) } }
        ) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            error?.let { Text(it, color = ErrorRed, modifier = Modifier.padding(16.dp)) }
            if (songs.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("No songs in this playlist", color = TextPrimary)
                    TextButton(onClick = { showAdd = true }) { Text("Add songs", color = GoldPrimary) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { musicViewModel.playSongs(songs); navController.navigate(Screen.NowPlaying.route) }) {
                        Text("Play all", color = GoldPrimary)
                    }
                    TextButton(onClick = { musicViewModel.playSongs(songs.shuffled()); navController.navigate(Screen.NowPlaying.route) }) {
                        Text("Shuffle", color = GoldPrimary)
                    }
                }
                LazyColumn {
                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SongListItem(
                                song = song, modifier = Modifier.weight(1f),
                                isFavorite = song.id in music.favoriteSongIds,
                                isPlaying = playback.currentSong?.id == song.id && playback.isPlaying,
                                onClick = { musicViewModel.playSongs(songs, index); navController.navigate(Screen.NowPlaying.route) },
                                onFavoriteClick = { musicViewModel.toggleFavorite(song) }
                            )
                            IconButton(onClick = { viewModel.removeSong(playlistId, song.id) }) {
                                Icon(Icons.Rounded.RemoveCircleOutline, "Remove from playlist", tint = SilverMid)
                            }
                        }
                        GoldDivider()
                    }
                }
            }
        }
    }
}
