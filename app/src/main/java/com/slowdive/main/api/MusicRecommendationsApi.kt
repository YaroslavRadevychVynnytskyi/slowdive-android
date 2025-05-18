package com.slowdive.main.api

import com.slowdive.main.data.model.MusicRecommendationsResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface MusicRecommendationsApi {
    @GET("api/v1/music-recommendations")
    suspend fun getMusicRecommendations(
        @Header("Authorization") token: String,
        @Query("steps") steps: Int,
        @Query("heartRate") heartRate: Int,
        @Query("oxygenSaturation") oxygenSaturation: Int
    ): MusicRecommendationsResponse
}