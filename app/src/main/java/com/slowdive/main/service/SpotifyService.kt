package com.slowdive.main.service

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Log
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.types.Track
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlayingState {
    PAUSED, PLAYING, STOPPED
}

@Singleton
class SpotifyService @Inject constructor(
    context: Context
) {
    companion object {
        private const val TAG = "SpotifyService"
        private const val CLIENT_ID = "e2db767053a84333857754804b8d8ec2"
        private const val REDIRECT_URI = "com.slowdive://callback"
        private const val PREF_NAME = "spotify_service_prefs"
        private const val KEY_SHOULD_AUTO_CONNECT = "should_auto_connect"
    }

    private var spotifyAppRemote: SpotifyAppRemote? = null
    private val connectionParams: ConnectionParams = ConnectionParams.Builder(CLIENT_ID)
        .setRedirectUri(REDIRECT_URI)
        .showAuthView(true)
        .build()

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _currentTrackImage = MutableStateFlow<Bitmap?>(null)
    val currentTrackImage: StateFlow<Bitmap?> = _currentTrackImage.asStateFlow()

    private val _playingState = MutableStateFlow(PlayingState.STOPPED)
    val playingState: StateFlow<PlayingState> = _playingState.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private var currentPlaybackContext: String? = null

    val shouldAutoConnect: Boolean
        get() = prefs.getBoolean(KEY_SHOULD_AUTO_CONNECT, false)

    fun setShouldAutoConnect(autoConnect: Boolean) {
        prefs.edit().putBoolean(KEY_SHOULD_AUTO_CONNECT, autoConnect).apply()
    }

    fun connect(context: Context, handler: (connected: Boolean) -> Unit) {
        if (spotifyAppRemote?.isConnected == true) {
            _isConnected.value = true
            _isConnecting.value = false
            _connectionError.value = null
            handler(true)
            updateCurrentTrackInfo()
            return
        }

        if (_isConnecting.value) {
            Log.d(TAG, "Already attempting to connect to Spotify")
            return
        }

        _isConnecting.value = true
        _connectionError.value = null

        val connectionListener = object : Connector.ConnectionListener {
            override fun onConnected(spotifyAppRemote: SpotifyAppRemote) {
                this@SpotifyService.spotifyAppRemote = spotifyAppRemote
                _isConnected.value = true
                _isConnecting.value = false
                _connectionError.value = null
                setShouldAutoConnect(true)
                Log.d(TAG, "Connected to Spotify App Remote")

                // Subscribe to player state
                subscribeToChanges()
                updateCurrentTrackInfo()

                handler(true)
            }

            override fun onFailure(throwable: Throwable) {
                Log.e(TAG, "Failed to connect to Spotify App Remote", throwable)
                _isConnected.value = false
                _isConnecting.value = false
                _connectionError.value = throwable.message
                handler(false)
            }
        }

        SpotifyAppRemote.connect(context, connectionParams, connectionListener)
    }

    fun disconnect() {
        if (spotifyAppRemote == null) {
            return
        }

        Log.d(TAG, "Disconnecting from Spotify App Remote")
        SpotifyAppRemote.disconnect(spotifyAppRemote)
        spotifyAppRemote = null
        _isConnected.value = false
        _currentTrack.value = null
        _currentTrackImage.value = null
        _playingState.value = PlayingState.STOPPED
    }

    fun playTrack(uri: String) {
        Log.d(TAG, "Playing track: $uri")
        spotifyAppRemote?.playerApi?.play(uri)
        _playingState.value = PlayingState.PLAYING

        updatePlaybackContext()
    }

    fun playTracks(trackUris: List<String>, startingPosition: Int = 0) {
        if (trackUris.isEmpty()) return

        Log.d(TAG, "Playing tracks starting with: ${trackUris[startingPosition]}")
        playTrack(trackUris[startingPosition])
    }

    fun resume() {
        Log.d(TAG, "Resuming playback")
        spotifyAppRemote?.playerApi?.resume()
        _playingState.value = PlayingState.PLAYING
    }

    fun pause() {
        Log.d(TAG, "Pausing playback")
        spotifyAppRemote?.playerApi?.pause()
        _playingState.value = PlayingState.PAUSED
    }

    fun skipToNext() {
        Log.d(TAG, "Skipping to next track")
        spotifyAppRemote?.playerApi?.skipNext()?.setResultCallback {
            Log.d(TAG, "Skipped to next track successfully")
            updateCurrentTrackInfo()
        }?.setErrorCallback { error ->
            Log.e(TAG, "Error skipping to next track: ${error.message}")
        }
    }

    fun skipToPrevious() {
        Log.d(TAG, "Skipping to previous track")
        spotifyAppRemote?.playerApi?.skipPrevious()?.setResultCallback {
            Log.d(TAG, "Skipped to previous track successfully")
            updateCurrentTrackInfo()
        }?.setErrorCallback { error ->
            Log.e(TAG, "Error skipping to previous track: ${error.message}")
        }
    }

    fun updateCurrentTrackInfo() {
        spotifyAppRemote?.playerApi?.playerState?.setResultCallback { result ->
            _currentTrack.value = result.track

            if (result.track.uri == null) {
                _playingState.value = PlayingState.STOPPED
            } else if (result.isPaused) {
                _playingState.value = PlayingState.PAUSED
            } else {
                _playingState.value = PlayingState.PLAYING
            }

            if (result.track.imageUri != null) {
                spotifyAppRemote?.imagesApi?.getImage(result.track.imageUri)?.setResultCallback {
                    _currentTrackImage.value = it
                }
            }
        }
    }

    private fun updatePlaybackContext() {
        spotifyAppRemote?.playerApi?.playerState?.setResultCallback { playerState ->
            currentPlaybackContext = playerState.track.uri
            Log.d(TAG, "Current playback context: $currentPlaybackContext")
        }
    }

    private fun subscribeToChanges() {
        spotifyAppRemote?.playerApi?.subscribeToPlayerState()?.setEventCallback { playerState ->
            _currentTrack.value = playerState.track

            currentPlaybackContext = playerState.track.uri

            if (playerState.track.uri == null) {
                _playingState.value = PlayingState.STOPPED
            } else if (playerState.isPaused) {
                _playingState.value = PlayingState.PAUSED
            } else {
                _playingState.value = PlayingState.PLAYING
            }

            if (playerState.track.imageUri != null) {
                spotifyAppRemote?.imagesApi?.getImage(playerState.track.imageUri)?.setResultCallback {
                    _currentTrackImage.value = it
                }
            }
        }
    }
    
    fun clearConnectionError() {
        _connectionError.value = null
    }
}