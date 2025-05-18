package com.slowdive.main.api

import com.slowdive.main.data.model.SpotifyResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface SpotifyApi {
    @GET("tracks")
    suspend fun getTracks(
        @Query("ids") ids: String,
        @Header("Authorization") authToken: String
    ): SpotifyResponse
}