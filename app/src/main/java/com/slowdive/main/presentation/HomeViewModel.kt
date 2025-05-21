package com.slowdive.main.presentation

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slowdive.biodata.data.BiodataMetrics
import com.slowdive.biodata.data.GoogleHealthConnectRepository
import com.slowdive.main.auth.SpotifyAuthManager
import com.slowdive.main.data.MusicRecommendationRepository
import com.slowdive.main.data.SpotifyRepository
import com.slowdive.main.data.model.Track
import com.slowdive.main.service.PlayingState
import com.slowdive.main.service.SpotifyService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.lang.RuntimeException
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val spotifyRepository: SpotifyRepository,
    private val musicRecommendationRepository: MusicRecommendationRepository,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val spotifyService: SpotifyService,
    private val googleHealthConnectRepository: GoogleHealthConnectRepository
) : ViewModel() {

    companion object {
        private const val TAG = "HomeViewModel"
    }

    private val _moodTracks = MutableStateFlow<Map<String, List<Track>>>(emptyMap())
    val moodTracks: StateFlow<Map<String, List<Track>>> = _moodTracks.asStateFlow()

    private val _currentMoodTracks = MutableStateFlow<List<Track>>(emptyList())
    val currentMoodTracks: StateFlow<List<Track>> = _currentMoodTracks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _metrics = MutableStateFlow(BiodataMetrics(100,70,97))
    val metrics: StateFlow<BiodataMetrics> = _metrics.asStateFlow()

    // Add flag to track first load
    private var isFirstLoad = true

    val authState: StateFlow<SpotifyAuthManager.AuthState> = spotifyAuthManager.authState

    val isConnected: StateFlow<Boolean> = spotifyService.isConnected
    val isConnecting: StateFlow<Boolean> = spotifyService.isConnecting
    val connectionError: StateFlow<String?> = spotifyService.connectionError
    val currentTrack: StateFlow<com.spotify.protocol.types.Track?> = spotifyService.currentTrack
    val currentTrackImage = spotifyService.currentTrackImage
    val playingState: StateFlow<PlayingState> = spotifyService.playingState

    init {
        viewModelScope.launch {
            spotifyAuthManager.authState.collectLatest { state ->
                when (state) {
                    is SpotifyAuthManager.AuthState.Authorized -> {
                        _errorMessage.value = null
                        if (isFirstLoad) {
                            fetchRecommendationsAndLoadTracks(forceRefresh = false)
                            isFirstLoad = false
                        }
                    }
                    is SpotifyAuthManager.AuthState.Error -> {
                        _errorMessage.value = state.message
                        Log.e(TAG, "Auth error: ${state.message}")
                    }
                    is SpotifyAuthManager.AuthState.NeedsRefresh -> {
                        spotifyAuthManager.refreshToken()
                    }
                    else -> {}
                }
            }
        }
    }

    suspend fun fetchHealthMetrics(): BiodataMetrics {
        try {
            val stepsResult = googleHealthConnectRepository.getStepsCount()
            val monthAverageStepsCount = googleHealthConnectRepository.getMonthAverageStepsCount()
            Log.d(TAG, "Month average steps count: ${monthAverageStepsCount.getOrNull()}")
            val steps = stepsResult.getOrDefault(monthAverageStepsCount.getOrThrow())

            val heartRateResult = googleHealthConnectRepository.getHeartRate()
            val monthAverageHeartRate = googleHealthConnectRepository.getMonthAverageHeartRate()
            Log.d(TAG, "Month average heart rate: ${monthAverageHeartRate.getOrNull()}")
            val heartRate = heartRateResult.getOrDefault(monthAverageHeartRate.getOrThrow())

            val oxygenResult = googleHealthConnectRepository.getOxygenSaturation()
            val monthAverageOxygenSaturation = googleHealthConnectRepository.getMonthAverageOxygenSaturation()
            Log.d(TAG, "Month average oxygen saturation: ${monthAverageOxygenSaturation.getOrNull()}")
            val oxygenSaturation = oxygenResult.getOrDefault(monthAverageOxygenSaturation.getOrThrow())

            val metrics = BiodataMetrics(
                steps = steps.toInt(),
                heartRate = heartRate.toInt(),
                oxygenSaturation = oxygenSaturation.toInt()
            )

            _metrics.value = metrics

            Log.d(TAG, "Fetched metrics: steps=${metrics.steps}, heartRate=${metrics.heartRate}, oxygenSaturation=${metrics.oxygenSaturation}")

            return metrics
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching health metrics", e)
            throw RuntimeException("Error fetching health metrics")
        }
    }

    private fun fetchRecommendationsAndLoadTracks(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val metrics = fetchHealthMetrics()

                musicRecommendationRepository.fetchMusicRecommendations(
                    steps = metrics.steps,
                    heartRate = metrics.heartRate,
                    oxygenSaturation = metrics.oxygenSaturation,
                    forceRefresh = forceRefresh
                )

                loadAllMoodTracks()
            } catch (e: Exception) {
                Log.e(TAG, "Error in fetchRecommendationsAndLoadTracks", e)
                _errorMessage.value = "Failed to load recommendations: ${e.message}"
                _isLoading.value = false
            }
        }
    }

    fun onRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true

            try {
                fetchRecommendationsAndLoadTracks(forceRefresh = true)
            } catch (e: Exception) {
                Log.e(TAG, "Error during refresh", e)
                _errorMessage.value = "Failed to refresh: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun tryAutoConnectSpotify(context: Context) {
        if (spotifyService.isConnected.value) {
            return
        }

        if (spotifyService.shouldAutoConnect) {
            Log.d(TAG, "Auto-connecting to Spotify")
            connectToSpotify(context)
        }
    }

    fun initiateSpotifyLogin(context: Context) {
        Log.d(TAG, "Initiating Spotify login")
        _errorMessage.value = null

        val authIntent = spotifyAuthManager.createAuthorizationRequest()
        context.startActivity(authIntent)
    }

    fun connectToSpotify(context: Context) {
        if (spotifyService.isConnecting.value) {
            return // Already trying to connect
        }

        spotifyService.connect(context) { connected ->
            if (!connected) {
                Log.e(TAG, "Failed to connect to Spotify app: ${spotifyService.connectionError.value}")
            } else {
                Log.d(TAG, "Successfully connected to Spotify")
            }
        }
    }

    fun disconnectFromSpotify() {
        spotifyService.disconnect()
    }

    fun retryLogin(context: Context) {
        Log.d(TAG, "Retrying Spotify login")
        _errorMessage.value = null
        spotifyAuthManager.logout()
        initiateSpotifyLogin(context)
    }

    fun loadAllMoodTracks() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val recommendations = musicRecommendationRepository.getCurrentRecommendations()
                val result = spotifyRepository.getTracksForMoods(recommendations)
                _moodTracks.value = result.filter { it.value.isNotEmpty() }
                _errorMessage.value = null
            } catch (e: Exception) {
                Log.e(TAG, "Error loading tracks", e)
                _errorMessage.value = "Failed to load tracks: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun playTrack(track: Track, moodCategory: String) {
        if (!spotifyService.isConnected.value) {
            _errorMessage.value = "Not connected to Spotify. Please connect first."
            return
        }

        val spotifyUri = "spotify:track:${track.id}"

        val currentMoodTracks = _moodTracks.value[moodCategory] ?: emptyList()
        _currentMoodTracks.value = currentMoodTracks

        if (currentMoodTracks.size > 1) {
            val trackUris = currentMoodTracks.map { "spotify:track:${it.id}" }
            val position = currentMoodTracks.indexOf(track)

            Log.d(TAG, "Playing mood tracks. Total: ${trackUris.size}, Starting position: $position")

            if (position >= 0) {
                spotifyService.playTrack(spotifyUri)
            }
        } else {
            spotifyService.playTrack(spotifyUri)
        }
    }

    fun togglePlayback(track: Track, moodCategory: String) {
        if (!spotifyService.isConnected.value) {
            _errorMessage.value = "Not connected to Spotify. Please connect first."
            return
        }

        val currentPlayingState = spotifyService.playingState.value
        val currentTrackId = spotifyService.currentTrack.value?.uri?.split(":")?.lastOrNull()

        if (currentTrackId == track.id) {
            if (currentPlayingState == PlayingState.PLAYING) {
                spotifyService.pause()
            } else {
                spotifyService.resume()
            }
        } else {
            playTrack(track, moodCategory)
        }
    }

    fun resumePlayback() {
        if (spotifyService.isConnected.value) {
            spotifyService.resume()
        }
    }

    fun pausePlayback() {
        if (spotifyService.isConnected.value) {
            spotifyService.pause()
        }
    }

    fun skipToNextTrack() {
        if (spotifyService.isConnected.value) {
            spotifyService.skipToNext()
        }
    }

    fun skipToPreviousTrack() {
        if (spotifyService.isConnected.value) {
            spotifyService.skipToPrevious()
        }
    }

    fun clearError() {
        _errorMessage.value = null
        spotifyService.clearConnectionError()
    }
}