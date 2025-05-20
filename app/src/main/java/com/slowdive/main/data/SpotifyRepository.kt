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
        private const val MAX_TRACKS_PER_REQUEST = 50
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

            val trackIdChunks = trackIds.chunked(MAX_TRACKS_PER_REQUEST)
            val allTracks = mutableListOf<Track>()

            trackIdChunks.forEach { chunk ->
                Log.d(TAG, "Fetching ${chunk.size} tracks from Spotify API")
                val response = spotifyApi.getTracks(
                    ids = chunk.joinToString(","),
                    authToken = "Bearer $accessToken"
                )
                allTracks.addAll(response.tracks)
            }

            allTracks
        } catch (e: Exception) {
            Log.e(TAG, "Error getting tracks from Spotify", e)
            emptyList()
        }
    }

    /**
     * Optimized method to fetch tracks for multiple mood categories in a single batch
     */
    suspend fun getTracksForMoods(moodTracks: Map<String, List<String>>): Map<String, List<Track>> = withContext(Dispatchers.IO) {
        try {
            if (moodTracks.isEmpty()) {
                return@withContext emptyMap<String, List<Track>>()
            }

            val allTrackIds = moodTracks.values.flatten().distinct()

            if (allTrackIds.isEmpty()) {
                return@withContext emptyMap<String, List<Track>>()
            }

            Log.d(TAG, "Batch fetching ${allTrackIds.size} unique tracks for ${moodTracks.size} moods")

            val allTracks = getTracksById(allTrackIds)
            val trackMap = allTracks.associateBy { it.id }
            moodTracks.mapValues { (mood, ids) ->
                ids.mapNotNull { trackMap[it] }.also {
                    Log.d(TAG, "Assigned ${it.size} tracks to mood: $mood")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error batch fetching tracks for moods", e)
            emptyMap()
        }
    }
}