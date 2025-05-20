package com.slowdive.profile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import com.google.gson.Gson
import com.slowdive.core.data.TokenManager
import com.slowdive.profile.api.ProfileApi
import com.slowdive.profile.api.request.AddGenreRequest
import com.slowdive.profile.api.request.RemoveGenreRequest
import com.slowdive.profile.api.response.ArtistResponse
import com.slowdive.profile.api.response.GenreResponse
import com.slowdive.profile.api.response.ProfileResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val profileApi: ProfileApi,
    private val tokenManager: TokenManager
) {
    private val TAG = "ProfileRepository"
    private val gson = Gson()
    
    private val _profileData = MutableStateFlow<ProfileResponse?>(null)
    val profileData: StateFlow<ProfileResponse?> = _profileData.asStateFlow()

    private val _profileAvatar = MutableStateFlow<Bitmap?>(null)
    val profileAvatar: StateFlow<Bitmap?> = _profileAvatar.asStateFlow()

    private var hasLoadedProfile = false
    private var hasLoadedAvatar = false
    
    /**
     * Fetches the complete user profile data from the backend
     * @return Profile data or null if not found or error
     */
    suspend fun getProfileData(forceRefresh: Boolean = false): ProfileDataResult {
        if (hasLoadedProfile && !forceRefresh && _profileData.value != null) {
            Log.d(TAG, "Using cached profile data")
            return ProfileDataResult.Success(_profileData.value!!)
        }

        val token = tokenManager.getToken().first() ?: return ProfileDataResult.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Fetching profile data from API")
            val profileResponse = profileApi.getProfileData("Bearer $token")
            Log.d(TAG, "Profile data retrieved successfully")
            
            _profileData.value = profileResponse
            hasLoadedProfile = true
            
            ProfileDataResult.Success(profileResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile data: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to load profile data"
                            } catch (parseException: Exception) {
                                "Failed to load profile data: ${e.message}"
                            }
                        } else {
                            "Failed to load profile data: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to load profile data: ${e.message}"
                    }
                }
                else -> "Failed to load profile data: ${e.message}"
            }
            
            ProfileDataResult.Error(errorMessage)
        }
    }
    
    /**
     * Fetches the user's profile avatar from the backend
     * @return A Bitmap of the avatar image or null if no avatar is found
     */
    suspend fun getProfileAvatar(forceRefresh: Boolean = false): Bitmap? {
        if (hasLoadedAvatar && !forceRefresh && _profileAvatar.value != null) {
            Log.d(TAG, "Using cached profile avatar")
            return _profileAvatar.value
        }

        val token = tokenManager.getToken().first() ?: return null
        return try {
            val response = profileApi.getProfileAvatar("Bearer $token")
            val byteArray = response.bytes()
            
            if (byteArray.isNotEmpty()) {
                val bitmap = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
                _profileAvatar.value = bitmap
                hasLoadedAvatar = true
                bitmap
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Uploads a new avatar for the user
     * @param context Android context to resolve content URI
     * @param imageUri URI of the image to upload as an avatar
     * @return Result containing success status or error message
     */
    suspend fun updateAvatar(context: Context, imageUri: Uri): Result {
        val token = tokenManager.getToken().first() ?: return Result.Error("Authentication required")
        
        return try {
            val mimeType = getMimeType(context, imageUri) ?: "image/jpeg"

            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "jpg"
            
            val file = uriToFile(context, imageUri, extension)
            val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
            val avatarPart = MultipartBody.Part.createFormData("avatarFile", file.name, requestFile)

            val response = profileApi.updateAvatar("Bearer $token", avatarPart)

            file.delete()
            
            Result.Success
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error uploading avatar: ${e.message}")

            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")

                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)

                                val errorCode = apiError.code
                                Log.e(TAG, "Parsed API error code: $errorCode, message: ${apiError.message}")
                                
                                if (errorCode == "file_too_large") {
                                    Log.e(TAG, "File too large error confirmed")
                                    "The image file is too large. Please choose an image up to 10 MB."
                                } else if (!apiError.message.isNullOrBlank()) {
                                    apiError.message
                                } else {
                                    "Server error: ${e.message}"
                                }
                            } catch (parseException: Exception) {
                                Log.e(TAG, "Failed to parse JSON error: ${parseException.message}")
                                "Server error: ${e.message}"
                            }
                        } else {
                            "Server error: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        Log.e(TAG, "Exception parsing error response: ${parseException.message}")
                        "Server error: ${e.message}"
                    }
                }
                else -> {
                    Log.e(TAG, "Non-HTTP exception: ${e.javaClass.simpleName}: ${e.message}")
                    "Failed to update avatar: ${e.message}"
                }
            }

            Result.Error(errorMessage)
        }
    }
    
    /**
     * Helper method to convert a content URI to a File with proper extension
     */
    private fun uriToFile(context: Context, uri: Uri, extension: String): File {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        val tempFile = File.createTempFile("avatar", ".$extension", context.cacheDir)
        inputStream?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }
        return tempFile
    }
    
    /**
     * Determines the MIME type of a file from its URI
     */
    private fun getMimeType(context: Context, uri: Uri): String? {
        return if (uri.scheme == "content") {
            context.contentResolver.getType(uri)
        } else {
            val fileExtension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileExtension.lowercase())
        }
    }
    
    /**
     * Fetches all available genres from the backend
     * @param page The page number to retrieve (zero-based)
     * @param size The number of items per page
     * @return GenresResult containing the list of genres or an error
     */
    suspend fun getAllGenres(page: Int = 0, size: Int = 20): GenresResult {
        val token = tokenManager.getToken().first() ?: return GenresResult.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Fetching genres from API, page=$page, size=$size")
            val genresResponse = profileApi.getAllGenres("Bearer $token", page, size)
            Log.d(TAG, "Received ${genresResponse.content.size} genres")
            Log.d(TAG, "DEBUG - Genre response: content=${genresResponse.content}, last=${genresResponse.last}, totalElements=${genresResponse.totalElements}, totalPages=${genresResponse.totalPages}")
            
            GenresResult.Success(genresResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching genres: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to load genres"
                            } catch (parseException: Exception) {
                                "Failed to load genres: ${e.message}"
                            }
                        } else {
                            "Failed to load genres: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to load genres: ${e.message}"
                    }
                }
                else -> "Failed to load genres: ${e.message}"
            }
            
            GenresResult.Error(errorMessage)
        }
    }
    
    /**
     * Adds a genre to the user's favorite genres
     * @param genreName The name of the genre to add
     * @return Result indicating success or failure
     */
    suspend fun addGenreToFavorites(genreName: String): Result {
        val token = tokenManager.getToken().first() ?: return Result.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Adding genre to favorites: $genreName")
            val request = AddGenreRequest(genreName)
            profileApi.addGenreToFavorites("Bearer $token", request)
            
            Log.d(TAG, "Successfully added genre to favorites")
            Result.Success
        } catch (e: Exception) {
            Log.e(TAG, "Error adding genre to favorites: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to add genre to favorites"
                            } catch (parseException: Exception) {
                                "Failed to add genre to favorites: ${e.message}"
                            }
                        } else {
                            "Failed to add genre to favorites: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to add genre to favorites: ${e.message}"
                    }
                }
                else -> "Failed to add genre to favorites: ${e.message}"
            }
            
            Result.Error(errorMessage)
        }
    }
    
    /**
     * Removes a genre from the user's favorite genres
     * @param genreName The name of the genre to remove
     * @return Result indicating success or failure
     */
    suspend fun removeGenreFromFavorites(genreName: String): Result {
        val token = tokenManager.getToken().first() ?: return Result.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Removing genre from favorites: $genreName")
            val request = RemoveGenreRequest(genreName)
            profileApi.removeGenreFromFavorites("Bearer $token", request)
            
            Log.d(TAG, "Successfully removed genre from favorites")
            Result.Success
        } catch (e: Exception) {
            Log.e(TAG, "Error removing genre from favorites: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to remove genre from favorites"
                            } catch (parseException: Exception) {
                                "Failed to remove genre from favorites: ${e.message}"
                            }
                        } else {
                            "Failed to remove genre from favorites: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to remove genre from favorites: ${e.message}"
                    }
                }
                else -> "Failed to remove genre from favorites: ${e.message}"
            }
            
            Result.Error(errorMessage)
        }
    }
    
    /**
     * Fetches all available artists from the backend
     * @param page The page number to retrieve (zero-based)
     * @param size The number of items per page
     * @return ArtistsResult containing the list of artists or an error
     */
    suspend fun getAllArtists(page: Int = 0, size: Int = 20): ArtistsResult {
        val token = tokenManager.getToken().first() ?: return ArtistsResult.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Fetching artists from API, page=$page, size=$size")
            val artistsResponse = profileApi.getAllArtists("Bearer $token", page, size)
            Log.d(TAG, "Received ${artistsResponse.content.size} artists")
            
            ArtistsResult.Success(artistsResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching artists: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to load artists"
                            } catch (parseException: Exception) {
                                "Failed to load artists: ${e.message}"
                            }
                        } else {
                            "Failed to load artists: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to load artists: ${e.message}"
                    }
                }
                else -> "Failed to load artists: ${e.message}"
            }
            
            ArtistsResult.Error(errorMessage)
        }
    }
    
    /**
     * Adds an artist to the user's favorite artists
     * @param artistId The ID of the artist to add
     * @return Result indicating success or failure
     */
    suspend fun addArtistToFavorites(artistId: String): Result {
        val token = tokenManager.getToken().first() ?: return Result.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Adding artist to favorites, ID: $artistId")
            profileApi.addArtistToFavorites("Bearer $token", artistId)
            
            Log.d(TAG, "Successfully added artist to favorites")
            Result.Success
        } catch (e: Exception) {
            Log.e(TAG, "Error adding artist to favorites: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to add artist to favorites"
                            } catch (parseException: Exception) {
                                "Failed to add artist to favorites: ${e.message}"
                            }
                        } else {
                            "Failed to add artist to favorites: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to add artist to favorites: ${e.message}"
                    }
                }
                else -> "Failed to add artist to favorites: ${e.message}"
            }
            
            Result.Error(errorMessage)
        }
    }
    
    /**
     * Removes an artist from the user's favorite artists
     * @param artistId The ID of the artist to remove
     * @return Result indicating success or failure
     */
    suspend fun removeArtistFromFavorites(artistId: String): Result {
        val token = tokenManager.getToken().first() ?: return Result.Error("Authentication required")
        
        return try {
            Log.d(TAG, "Removing artist from favorites, ID: $artistId")
            profileApi.removeArtistFromFavorites("Bearer $token", artistId)
            
            Log.d(TAG, "Successfully removed artist from favorites")
            Result.Success
        } catch (e: Exception) {
            Log.e(TAG, "Error removing artist from favorites: ${e.message}")
            
            val errorMessage = when (e) {
                is HttpException -> {
                    try {
                        val response = e.response()
                        val code = response?.code()
                        val errorBody = response?.errorBody()?.string()
                        
                        Log.e(TAG, "HTTP error: $code, response body: $errorBody")
                        
                        if (!errorBody.isNullOrBlank()) {
                            try {
                                val apiError = gson.fromJson(errorBody, ApiError::class.java)
                                apiError.message ?: "Failed to remove artist from favorites"
                            } catch (parseException: Exception) {
                                "Failed to remove artist from favorites: ${e.message}"
                            }
                        } else {
                            "Failed to remove artist from favorites: ${e.message}"
                        }
                    } catch (parseException: Exception) {
                        "Failed to remove artist from favorites: ${e.message}"
                    }
                }
                else -> "Failed to remove artist from favorites: ${e.message}"
            }
            
            Result.Error(errorMessage)
        }
    }
    
    /**
     * Clear all cached data
     */
    fun clearCache() {
        hasLoadedProfile = false
        hasLoadedAvatar = false
        _profileData.value = null
        _profileAvatar.value = null
    }
    
    /**
     * Result class for Profile Data operations
     */
    sealed class ProfileDataResult {
        data class Success(val profileData: ProfileResponse) : ProfileDataResult()
        data class Error(val message: String) : ProfileDataResult()
    }
    
    /**
     * Result class to represent the outcome of an operation
     */
    sealed class Result {
        object Success : Result()
        data class Error(val message: String) : Result()
    }
    
    /**
     * Data class to parse API error responses
     */
    private data class ApiError(
        val code: String? = null,
        val message: String? = null
    )
    
    /**
     * Result class for Genre operations
     */
    sealed class GenresResult {
        data class Success(val genresData: GenreResponse) : GenresResult()
        data class Error(val message: String) : GenresResult()
    }
    
    /**
     * Result class for Artist operations
     */
    sealed class ArtistsResult {
        data class Success(val artistsData: ArtistResponse) : ArtistsResult()
        data class Error(val message: String) : ArtistsResult()
    }
} 