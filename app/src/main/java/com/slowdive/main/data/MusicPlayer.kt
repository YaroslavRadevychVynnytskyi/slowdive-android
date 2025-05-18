package com.slowdive.main.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.slowdive.main.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicPlayer @Inject constructor(
    private val context: Context
) {
    private var mediaPlayer: MediaPlayer? = null
    
    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    fun playTrack(track: Track) {
        val previewUrl = track.preview_url ?: return

        stop()
        
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                
                setDataSource(context, Uri.parse(previewUrl))
                prepareAsync()
                
                setOnPreparedListener {
                    it.start()
                    _isPlaying.value = true
                    _currentTrack.value = track
                }
                
                setOnCompletionListener {
                    _isPlaying.value = false
                }
                
                setOnErrorListener { _, what, extra ->
                    Log.e("MusicPlayer", "Error playing track: $what, $extra")
                    _isPlaying.value = false
                    false
                }
            }
        } catch (e: Exception) {
            Log.e("MusicPlayer", "Error setting up MediaPlayer", e)
        }
    }
    
    fun pausePlayback() {
        if (_isPlaying.value) {
            mediaPlayer?.pause()
            _isPlaying.value = false
        }
    }
    
    fun resumePlayback() {
        if (!_isPlaying.value && mediaPlayer != null) {
            mediaPlayer?.start()
            _isPlaying.value = true
        }
    }
    
    fun stop() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            reset()
            release()
        }
        mediaPlayer = null
        _isPlaying.value = false
    }
    
    fun togglePlayback(track: Track) {
        if (_currentTrack.value?.id == track.id) {
            if (_isPlaying.value) {
                pausePlayback()
            } else {
                resumePlayback()
            }
        } else {
            playTrack(track)
        }
    }
}