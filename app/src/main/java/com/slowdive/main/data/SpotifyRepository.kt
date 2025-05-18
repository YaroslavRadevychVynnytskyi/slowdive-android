package com.slowdive.main.data

import android.util.Log
import com.slowdive.main.api.SpotifyApi
import com.slowdive.main.auth.SpotifyAuthManager
import com.slowdive.main.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpotifyRepository @Inject constructor(
    private val spotifyApi: SpotifyApi,
    private val authManager: SpotifyAuthManager
) {
    companion object {
        private const val TAG = "SpotifyRepository"
    }
    
    /**
     * Fetches detailed track information from Spotify API for the given track IDs
     */
    suspend fun getTracksById(trackIds: List<String>): List<Track> = withContext(Dispatchers.IO) {
        if (trackIds.isEmpty()) {
            return@withContext emptyList<Track>()
        }
        
        try {
            val accessToken = authManager.getAccessToken()
                ?: return@withContext emptyList<Track>()

            val currentState = authManager.authState.value
            if (currentState is SpotifyAuthManager.AuthState.NeedsRefresh) {
                val refreshed = authManager.refreshToken()
                if (!refreshed) {
                    return@withContext emptyList<Track>()
                }
            }
            
            Log.d(TAG, "Fetching ${trackIds.size} tracks from Spotify API")
            val response = spotifyApi.getTracks(
                ids = trackIds.joinToString(","),
                authToken = "Bearer $accessToken"
            )
            
            response.tracks
        } catch (e: Exception) {
            Log.e(TAG, "Error getting tracks from Spotify", e)
            emptyList()
        }
    }
    
    /**
     * Fetches tracks for a specific mood category from Spotify API
     */
    suspend fun getTracksForMood(mood: String, trackIds: List<String>): List<Track> = withContext(Dispatchers.IO) {
        try {
            if (trackIds.isEmpty()) {
                Log.w(TAG, "No track IDs provided for mood: $mood")
                return@withContext emptyList()
            }
            
            Log.d(TAG, "Fetching ${trackIds.size} tracks for mood: $mood")
            getTracksById(trackIds)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting tracks for mood: $mood", e)
            emptyList()
        }
    }
}