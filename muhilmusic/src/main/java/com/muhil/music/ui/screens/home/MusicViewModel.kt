package com.muhil.music.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muhil.music.data.local.entity.RecentlyPlayedEntity
import com.muhil.music.data.repository.MusicRepository
import com.muhil.music.domain.model.*
import com.muhil.music.media.MuhilPlayerController
import com.muhil.music.media.IsaiEqualizer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class MusicUiState(
    val featuredSongs: List<Song> = emptyList(),
    val genreSongs: List<Song> = emptyList(),
    val selectedGenre: String = "All",
    val topArtists: List<Artist> = emptyList(),
    val trendingAlbums: List<Album> = emptyList(),
    val localSongs: List<Song> = emptyList(),
    val localAlbums: List<Album> = emptyList(),
    val localArtists: List<Artist> = emptyList(),
    val recentlyPlayed: List<RecentlyPlayedEntity> = emptyList(),
    val favoriteSongIds: Set<Long> = emptySet(),
    val favoriteSongs: List<Song> = emptyList(),
    val searchResults: List<Song> = emptyList(),
    val searchArtists: List<Artist> = emptyList(),
    val searchAlbums: List<Album> = emptyList(),
    val isSearching: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasPermission: Boolean = false,
    val isLocalLoading: Boolean = false,
    val localError: String? = null
) {
    val allSongs: List<Song> get() = (localSongs + featuredSongs).distinctBy { it.isOnline to it.id }
    val albums: List<Album> get() = trendingAlbums.ifEmpty { localAlbums }
    val artists: List<Artist> get() = topArtists.ifEmpty { localArtists }
}

@HiltViewModel
class MusicViewModel @Inject constructor(
    private val repository: MusicRepository,
    val playerController: MuhilPlayerController,
    val equalizer: IsaiEqualizer
) : ViewModel() {

    private val _uiState = MutableStateFlow(MusicUiState())
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = playerController.playbackState

    private var activeSearch = ""
    private var localJob: Job? = null

    init {
        observeFavorites()
        observeRecentlyPlayed()
        observePlaybackHistory()
        // Local library is loaded after Android grants audio permission.
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            repository.getFavoriteSongIds().collect { ids ->
                _uiState.update { it.copy(favoriteSongIds = ids.toSet()) }
            }
        }
        viewModelScope.launch {
            repository.getFavoriteSongs().collect { songs ->
                _uiState.update { it.copy(favoriteSongs = songs.filter(IsaiPreferences::fullLocal)) }
            }
        }
    }

    private fun observeRecentlyPlayed() {
        viewModelScope.launch {
            repository.getRecentlyPlayed().collect { recent ->
                _uiState.update { it.copy(recentlyPlayed = recent.filter { entry -> IsaiPreferences.fullLocal(entry.toSong()) }) }
            }
        }
    }

    private fun observePlaybackHistory() {
        viewModelScope.launch {
            playbackState.map { if (it.isPlaying) it.currentSong else null }
                .filterNotNull()
                .distinctUntilChangedBy { it.isOnline to it.id }
                .collect { song ->
                    try { repository.addToRecentlyPlayed(song) }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { Timber.e(e, "Unable to save listening history") }
                }
        }
    }

    /** Refresh the device's full-track index; no remote sample requests. */
    fun loadHomeContent() {
        loadLocalLibrary(_uiState.value.hasPermission)
    }

    fun selectGenre(genre: String) {
        _uiState.update { state ->
            state.copy(selectedGenre = genre, genreSongs = if (genre == "All") emptyList()
                else state.localSongs.filter { song -> song.genre?.equals(genre, true) == true || song.artist.contains(genre, true) })
        }
    }

    /** Search the cached local library immediately, with no network or rescan per keystroke. */
    fun search(query: String) {
        activeSearch = query
        _uiState.update { state ->
            val matches = LibraryPolicy.filter(state.localSongs, query).filter(IsaiPreferences::fullLocal)
            val artists = if (query.isBlank()) emptyList() else state.localArtists.filter { it.name.contains(query.trim(), true) }
            val albums = if (query.isBlank()) emptyList() else state.localAlbums.filter {
                it.title.contains(query.trim(), true) || it.artist.contains(query.trim(), true)
            }
            state.copy(searchResults = matches, searchArtists = artists, searchAlbums = albums, isSearching = false)
        }
    }

    /**
     * Secondary feature: scans local phone storage if user chooses to view local MP3s.
     */
    fun loadLocalLibrary(hasPermission: Boolean) {
        localJob?.cancel()
        localJob = viewModelScope.launch {
            _uiState.update {
                if (hasPermission) it.copy(hasPermission = true, isLocalLoading = true, localError = null)
                else it.copy(hasPermission = false, isLocalLoading = false, localError = null, localSongs = emptyList(), localAlbums = emptyList(), localArtists = emptyList(), featuredSongs = emptyList(), topArtists = emptyList(), trendingAlbums = emptyList(), searchResults = emptyList(), searchArtists = emptyList(), searchAlbums = emptyList(), genreSongs = emptyList())
            }
            if (hasPermission) {
                try {
                    val songs = repository.getLocalSongs().filter(IsaiPreferences::fullLocal)
                    val albums = repository.getLocalAlbums(songs)
                    val artists = repository.getLocalArtists(songs)
                    _uiState.update {
                        it.copy(
                            localSongs = songs,
                            localAlbums = albums,
                            localArtists = artists,
                            featuredSongs = songs.sortedByDescending { song -> song.dateAdded },
                            topArtists = artists.sortedByDescending { artist -> artist.songCount },
                            trendingAlbums = albums.sortedByDescending { album -> album.songCount },
                            isLocalLoading = false
                        )
                    }
                    search(activeSearch)
                    selectGenre(_uiState.value.selectedGenre)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: SecurityException) {
                    _uiState.update { it.copy(isLocalLoading = false, hasPermission = false, localError = "Audio permission was revoked.", localSongs = emptyList(), localAlbums = emptyList(), localArtists = emptyList(), featuredSongs = emptyList(), topArtists = emptyList(), trendingAlbums = emptyList(), searchResults = emptyList(), searchArtists = emptyList(), searchAlbums = emptyList(), genreSongs = emptyList()) }
                } catch (e: Exception) {
                    Timber.e(e, "Error loading local MP3 library")
                    _uiState.update { it.copy(isLocalLoading = false, localError = "Unable to scan local audio. Try again.") }
                }
            }
        }
    }

    fun playSong(song: Song) {
        if (!IsaiPreferences.fullLocal(song)) return
        val currentQueue = _uiState.value.localSongs.ifEmpty { listOf(song) }

        val queue = if (currentQueue.any { it.id == song.id }) currentQueue else listOf(song) + currentQueue
        val idx = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playerController.playSongs(queue, idx)
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        val target = songs.getOrNull(startIndex) ?: return
        val fullTracks = songs.filter(IsaiPreferences::fullLocal)
        val index = fullTracks.indexOf(target)
        if (index >= 0) playerController.playSongs(fullTracks, index)
    }

    fun stopPlayback() = playerController.stopPlayback()
    fun togglePlayPause() = playerController.togglePlayPause()
    fun next() = playerController.next()
    fun previous() = playerController.previous()
    fun seekTo(ms: Long) = playerController.seekTo(ms)
    fun toggleShuffle() = playerController.toggleShuffle()
    fun toggleRepeat() = playerController.toggleRepeat()

    fun toggleFavorite(song: Song) {
        if (!IsaiPreferences.fullLocal(song)) return
        viewModelScope.launch {
            if (song.id in _uiState.value.favoriteSongIds) {
                repository.removeFavorite(song.id)
            } else {
                repository.addFavorite(song)
            }
        }
    }

    fun toggleFavorite(songId: Long) {
        val song = _uiState.value.featuredSongs.find { it.id == songId }
            ?: _uiState.value.searchResults.find { it.id == songId }
            ?: _uiState.value.genreSongs.find { it.id == songId }
            ?: _uiState.value.localSongs.find { it.id == songId }
            ?: _uiState.value.favoriteSongs.find { it.id == songId }
            ?: playbackState.value.currentSong?.takeIf { it.id == songId }

        if (song != null) {
            toggleFavorite(song)
        } else {
            viewModelScope.launch {
                if (songId in _uiState.value.favoriteSongIds) {
                    repository.removeFavorite(songId)
                }
            }
        }
    }

    fun getFavoriteSongs(): List<Song> = _uiState.value.favoriteSongs

    fun getRecentlyAddedSongs(limit: Int = 10): List<Song> =
        _uiState.value.featuredSongs.take(limit)
}
