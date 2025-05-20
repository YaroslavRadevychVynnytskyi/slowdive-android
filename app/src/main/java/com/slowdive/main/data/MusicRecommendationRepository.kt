package com.slowdive.main.data

import android.util.Log
import com.slowdive.core.data.TokenManager
import com.slowdive.main.api.MusicRecommendationsApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRecommendationRepository @Inject constructor(
    private val musicRecommendationsApi: MusicRecommendationsApi,
    private val tokenManager: TokenManager
) {
    companion object {
        private const val TAG = "MusicRecommendationRepo"

        // Fallback tracks in case the API call fails
        private val FALLBACK_TRACKS = mapOf(
            "JOY" to listOf("3q2e5D6NGrfh9Mx7WlrnHq", "5xYC2ZJJ9TMJL8BOl85O2R"),
            "MELANCHOLY" to listOf("2rtGaCAeYtmcIvuZsvgTf6", "3weNRklVDqb4Rr5MhKBR3D"),
            "PEACEFUL" to listOf("67Hna13dNDkZvBpTXRIaOJ", "6eTGxxQxiTFE6LfZHC33Wm"),
            "MOTIVATION" to listOf("6XcoiOYiNbIxzpt8WRxq8Z", "6y20BV5L33R8YXM0YuI38N")
        )
    }

    private val _recommendedTracks = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val recommendedTracks: StateFlow<Map<String, List<String>>> = _recommendedTracks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var hasLoadedData = false

    private var lastFetchedMetrics: Triple<Int, Int, Int>? = null

    /**
     * Fetches music recommendations from the backend based on biodata metrics,
     * with option to force refresh or use cached data
     */
    suspend fun fetchMusicRecommendations(
        steps: Int,
        heartRate: Int,
        oxygenSaturation: Int,
        forceRefresh: Boolean = false
    ) = withContext(Dispatchers.IO) {
        if (hasLoadedData && !forceRefresh && areMetricsSimilar(steps, heartRate, oxygenSaturation)) {
            Log.d(TAG, "Using cached music recommendations - metrics haven't changed significantly")
            return@withContext
        }

        _isLoading.value = true

        try {
            val rawToken = tokenManager.getToken().first() ?: return@withContext
            val formattedToken = "Bearer $rawToken"

            Log.d(TAG, "Fetching music recommendations with steps=$steps, HR=$heartRate, O2=$oxygenSaturation")
            val response = musicRecommendationsApi.getMusicRecommendations(formattedToken, steps, heartRate, oxygenSaturation)

            if (response.tracks.isNotEmpty()) {
                _recommendedTracks.value = response.tracks
                Log.d(TAG, "Received ${response.tracks.size} mood categories with recommendations")
                hasLoadedData = true
                lastFetchedMetrics = Triple(steps, heartRate, oxygenSaturation)
            } else {
                Log.w(TAG, "Received empty recommendations, using fallback tracks")
                _recommendedTracks.value = FALLBACK_TRACKS
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching music recommendations", e)
            _recommendedTracks.value = FALLBACK_TRACKS
        } finally {
            _isLoading.value = false
        }
    }

    /**
     * Returns the currently stored track recommendations
     */
    fun getCurrentRecommendations(): Map<String, List<String>> {
        return _recommendedTracks.value.ifEmpty { FALLBACK_TRACKS }
    }

    /**
     * Determines if the new metrics are similar enough to the previously fetched ones
     * that we don't need a new API call
     */
    private fun areMetricsSimilar(steps: Int, heartRate: Int, oxygenSaturation: Int): Boolean {
        val last = lastFetchedMetrics ?: return false

        val stepThreshold = 1000
        val heartRateThreshold = 10
        val oxygenThreshold = 2

        val stepDiff = Math.abs(steps - last.first)
        val heartRateDiff = Math.abs(heartRate - last.second)
        val oxygenDiff = Math.abs(oxygenSaturation - last.third)

        return stepDiff < stepThreshold &&
                heartRateDiff < heartRateThreshold &&
                oxygenDiff < oxygenThreshold
    }

    /**
     * Clear cache and force a fresh load on next fetch
     */
    fun clearCache() {
        hasLoadedData = false
        lastFetchedMetrics = null
    }
}