package com.muhil.music.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.muhil.music.domain.model.Song
import com.muhil.music.data.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MuhilMusicService : MediaSessionService() {

    @Inject
    lateinit var player: ExoPlayer

    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var equalizer: IsaiEqualizer
    private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSession.Builder(this, player).build()
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (authRepository.currentUser != null) equalizer.attach(audioSessionId)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && authRepository.currentUser != null) equalizer.attach(player.audioSessionId)
            }
        })
        authScope.launch {
            authRepository.authState.collect { user ->
                if (user == null) {
                    player.stop()
                    player.clearMediaItems()
                    equalizer.release()
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        if (authRepository.currentUser != null) mediaSession else null

    override fun onDestroy() {
        authScope.cancel()
        equalizer.release()
        mediaSession?.run {
            release()
            player.release()
            mediaSession = null
        }
        super.onDestroy()
    }
}

fun Song.toMediaItem(): MediaItem {
    return MediaItem.Builder()
        .setUri(uri)
        .setMediaId(id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(albumArtUri?.let { android.net.Uri.parse(it) })
                .build()
        )
        .build()
}
