package com.slowdive.profile.api

import com.slowdive.profile.api.response.ProfileResponse
import com.slowdive.profile.api.request.AddGenreRequest
import com.slowdive.profile.api.request.RemoveGenreRequest
import com.slowdive.profile.api.response.GenreResponse
import com.slowdive.profile.api.response.ArtistResponse
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ProfileApi {
    @GET("/api/v1/users/profile/avatar")
    suspend fun getProfileAvatar(
        @Header("Authorization") token: String
    ): ResponseBody
    
    @GET("/api/v1/users/profile")
    suspend fun getProfileData(
        @Header("Authorization") token: String
    ): ProfileResponse
    
    @Multipart
    @POST("/api/v1/users/profile/update-avatar")
    suspend fun updateAvatar(
        @Header("Authorization") token: String,
        @Part avatarFile: MultipartBody.Part
    ): ResponseBody
    
    @GET("/api/v1/genres")
    suspend fun getAllGenres(
        @Header("Authorization") token: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): GenreResponse
    
    @POST("/api/v1/users/profile/add-genre")
    suspend fun addGenreToFavorites(
        @Header("Authorization") token: String,
        @Body request: AddGenreRequest
    ): ResponseBody
    
    @HTTP(method = "DELETE", path = "/api/v1/users/profile/remove-genre", hasBody = true)
    suspend fun removeGenreFromFavorites(
        @Header("Authorization") token: String,
        @Body request: RemoveGenreRequest
    ): ResponseBody
    
    @GET("/api/v1/artists")
    suspend fun getAllArtists(
        @Header("Authorization") token: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): ArtistResponse
    
    @POST("/api/v1/users/profile/add-artist/{artistId}")
    suspend fun addArtistToFavorites(
        @Header("Authorization") token: String,
        @Path("artistId") artistId: String
    ): ResponseBody
    
    @DELETE("/api/v1/users/profile/remove-artist/{artistId}")
    suspend fun removeArtistFromFavorites(
        @Header("Authorization") token: String,
        @Path("artistId") artistId: String
    ): ResponseBody
} 