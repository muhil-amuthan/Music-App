package com.muhil.music.media

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.core.content.ContextCompat
import com.muhil.music.domain.model.LibraryPolicy
import com.muhil.music.domain.model.IsaiPreferences
import com.muhil.music.data.repository.AuthRepository
import com.muhil.music.domain.model.PlaybackState
import com.muhil.music.domain.model.RepeatMode
import com.muhil.music.domain.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MuhilPlayerController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository
) {
    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var controller: MediaController? = null
    private var connecting = false
    private var connectionGeneration = 0
    private var pendingPlay: Pair<List<Song>, Int>? = null

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) { syncState() }
        override fun onIsPlayingChanged(isPlaying: Boolean) { syncState() }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.let { c ->
                val idx = c.currentMediaItemIndex
                val queue = _playbackState.value.queue
                val newSong = queue.getOrNull(idx)
                if (newSong != null) {
                    _playbackState.value = _playbackState.value.copy(
                        queueIndex = idx,
                        currentSong = newSong
                    )
                }
            }
            syncState()
        }
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { syncState() }
        override fun onRepeatModeChanged(repeatMode: Int) { syncState() }
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            timber.log.Timber.e(error, "ExoPlayer playback error: ${error.message}")
            _playbackState.value = _playbackState.value.copy(error = "Unable to play this track.")
            syncState()
        }
    }

    init {
        scope.launch {
            authRepository.authState.collect { user ->
                if (user == null) {
                    connectionGeneration++
                    connecting = false
                    stopPlayback()
                    controller?.removeListener(playerListener)
                    controller?.release()
                    controller = null
                } else {
                    connectToService()
                }
            }
        }
        // Poll position every second
        scope.launch {
            while (true) {
                delay(1000)
                syncState()
            }
        }
    }

    private fun connectToService() {
        if (authRepository.currentUser == null || connecting || controller != null) return
        connecting = true
        val generation = ++connectionGeneration
        val sessionToken = SessionToken(
            context,
            ComponentName(context, MuhilMusicService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (this@MuhilPlayerController.controller === controller) {
                        this@MuhilPlayerController.controller = null
                    }
                }
            })
            .buildAsync()
        future.addListener({
            if (generation == connectionGeneration) connecting = false
            try {
                val connected = future.get()
                if (generation != connectionGeneration || authRepository.currentUser == null) {
                    connected.release()
                    return@addListener
                }
                controller = connected
                controller?.addListener(playerListener)
                pendingPlay?.let { (songs, index) ->
                    pendingPlay = null
                    playSongs(songs, index)
                }
                syncState()
            } catch (e: Exception) {
                if (generation != connectionGeneration || authRepository.currentUser == null) return@addListener
                timber.log.Timber.e(e, "Unable to connect to music service")
                pendingPlay = null
                _playbackState.value = _playbackState.value.copy(error = "Unable to start playback. Try again.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun syncState() {
        val c = controller ?: return
        if (authRepository.currentUser == null) {
            _playbackState.value = PlaybackState()
            return
        }
        val current = _playbackState.value
        val duration = c.duration.coerceAtLeast(0L)
        val position = c.currentPosition.coerceAtLeast(0L)
        val repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }
        _playbackState.value = current.copy(
            isPlaying   = c.isPlaying,
            positionMs  = position,
            durationMs  = duration,
            progress    = LibraryPolicy.progress(position, duration),
            shuffleEnabled = c.shuffleModeEnabled,
            repeatMode  = repeatMode
        )
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        if (authRepository.currentUser == null || !LibraryPolicy.canPlay(songs, startIndex) || songs.any { !IsaiPreferences.fullLocal(it) }) return
        val c = controller ?: run {
            pendingPlay = songs.toList() to startIndex
            connectToService()
            return
        }
        val items = songs.map { it.toMediaItem() }
        _playbackState.value = _playbackState.value.copy(
            queue = songs.toList(),
            queueIndex = startIndex,
            currentSong = songs[startIndex],
            positionMs = 0,
            durationMs = 0,
            progress = 0f,
            error = null
        )
        c.setMediaItems(items, startIndex, 0L)
        c.prepare()
        c.play()
        syncState()
    }

    fun stopPlayback() {
        pendingPlay = null
        controller?.stop()
        controller?.clearMediaItems()
        _playbackState.value = PlaybackState()
    }

    fun togglePlayPause() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seekTo(positionMs: Long) {
        controller?.let { it.seekTo(positionMs.coerceAtLeast(0L).let { ms ->
            if (it.duration > 0) ms.coerceAtMost(it.duration) else ms
        }) }
    }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun toggleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }
}
