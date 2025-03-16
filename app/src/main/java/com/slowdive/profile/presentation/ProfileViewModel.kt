package com.slowdive.profile.presentation

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slowdive.core.data.TokenManager
import com.slowdive.profile.api.response.Artist
import com.slowdive.profile.data.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfile(
    val username: String = "",
    val email: String = "",
    val avatar: Bitmap? = null,
    val favouriteGenres: List<String> = emptyList(),
    val favouriteArtists: List<String> = emptyList()
)

sealed class ProfileUiState {
    data object Loading : ProfileUiState()
    data class Success(val userProfile: UserProfile) : ProfileUiState()
    data class Error(val message: String) : ProfileUiState()
}

sealed class AvatarUploadState {
    data object Initial : AvatarUploadState()
    data object Loading : AvatarUploadState()
    data object Success : AvatarUploadState()
    data class Error(val message: String) : AvatarUploadState()
}

sealed class GenresUiState {
    data object Initial : GenresUiState()
    data object Loading : GenresUiState()
    data class Success(val genres: List<String>, val hasMorePages: Boolean) : GenresUiState()
    data class Error(val message: String) : GenresUiState()
}

sealed class AddGenreState {
    data object Initial : AddGenreState()
    data object Loading : AddGenreState()
    data object Success : AddGenreState()
    data class Error(val message: String) : AddGenreState()
}

sealed class RemoveGenreState {
    data object Initial : RemoveGenreState()
    data object Loading : RemoveGenreState()
    data object Success : RemoveGenreState()
    data class Error(val message: String) : RemoveGenreState()
}

sealed class ArtistsUiState {
    data object Initial : ArtistsUiState()
    data object Loading : ArtistsUiState()
    data class Success(val artists: List<Artist>, val hasMorePages: Boolean) : ArtistsUiState()
    data class Error(val message: String) : ArtistsUiState()
}

sealed class AddArtistState {
    data object Initial : AddArtistState()
    data object Loading : AddArtistState()
    data object Success : AddArtistState()
    data class Error(val message: String) : AddArtistState()
}

sealed class RemoveArtistState {
    data object Initial : RemoveArtistState()
    data object Loading : RemoveArtistState()
    data object Success : RemoveArtistState()
    data class Error(val message: String) : RemoveArtistState()
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val tokenManager: TokenManager
) : ViewModel() {
    private val TAG = "ProfileViewModel"
    
    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()
    
    private val _avatarUploadState = MutableStateFlow<AvatarUploadState>(AvatarUploadState.Initial)
    val avatarUploadState: StateFlow<AvatarUploadState> = _avatarUploadState.asStateFlow()
    
    private val _genresState = MutableStateFlow<GenresUiState>(GenresUiState.Initial)
    val genresState: StateFlow<GenresUiState> = _genresState.asStateFlow()
    
    private val _addGenreState = MutableStateFlow<AddGenreState>(AddGenreState.Initial)
    val addGenreState: StateFlow<AddGenreState> = _addGenreState.asStateFlow()
    
    private val _removeGenreState = MutableStateFlow<RemoveGenreState>(RemoveGenreState.Initial)
    val removeGenreState: StateFlow<RemoveGenreState> = _removeGenreState.asStateFlow()
    
    private val _artistsState = MutableStateFlow<ArtistsUiState>(ArtistsUiState.Initial)
    val artistsState: StateFlow<ArtistsUiState> = _artistsState.asStateFlow()
    
    private val _addArtistState = MutableStateFlow<AddArtistState>(AddArtistState.Initial)
    val addArtistState: StateFlow<AddArtistState> = _addArtistState.asStateFlow()
    
    private val _removeArtistState = MutableStateFlow<RemoveArtistState>(RemoveArtistState.Initial)
    val removeArtistState: StateFlow<RemoveArtistState> = _removeArtistState.asStateFlow()
    
    // Set appropriate page sizes for pagination
    private var currentGenresPage = 0
    private var genresPageSize = 10  // Show 10 genres per page for better UX
    
    private var currentArtistsPage = 0
    private var artistsPageSize = 10  // Show 10 artists per page for better UX
    
    init {
        loadUserProfile()
    }
    
    fun loadUserProfile() {
        viewModelScope.launch {
            try {
                _uiState.value = ProfileUiState.Loading
                
                // Fetch both profile data and avatar concurrently
                val profileDataDeferred = async { profileRepository.getProfileData() }
                val avatarDeferred = async { profileRepository.getProfileAvatar() }
                
                // Wait for both results
                val profileDataResult = profileDataDeferred.await()
                val avatar = avatarDeferred.await()
                
                when (profileDataResult) {
                    is ProfileRepository.ProfileDataResult.Success -> {
                        val profileData = profileDataResult.profileData
                        Log.d(TAG, "Profile data loaded successfully: $profileData")
                        
                        // Create user profile with real data from API
                        val profile = UserProfile(
                            username = profileData.username,
                            email = profileData.email,
                            avatar = avatar,
                            favouriteGenres = profileData.favouriteGenres,
                            favouriteArtists = profileData.favouriteArtists
                        )
                        _uiState.value = ProfileUiState.Success(profile)
                    }
                    is ProfileRepository.ProfileDataResult.Error -> {
                        val errorMessage = profileDataResult.message
                        Log.e(TAG, "Error loading profile data: $errorMessage")
                        _uiState.value = ProfileUiState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error loading profile: ${e.message}")
                _uiState.value = ProfileUiState.Error("Failed to load profile: ${e.message}")
            }
        }
    }
    
    /**
     * Upload a new avatar image
     * @param context Android context needed to resolve the URI
     * @param imageUri URI of the image to upload
     */
    fun uploadAvatar(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            try {
                Log.d(TAG, "Starting avatar upload")
                _avatarUploadState.value = AvatarUploadState.Loading
                
                Log.d(TAG, "Calling repository updateAvatar")
                val result = profileRepository.updateAvatar(context, imageUri)
                Log.d(TAG, "Repository returned result: $result")
                
                when (result) {
                    is ProfileRepository.Result.Success -> {
                        Log.d(TAG, "Avatar upload successful")
                        _avatarUploadState.value = AvatarUploadState.Success
                        // Reload the profile to get the updated avatar
                        loadUserProfile()
                    }
                    is ProfileRepository.Result.Error -> {
                        Log.e(TAG, "Avatar upload failed: ${result.message}")
                        _avatarUploadState.value = AvatarUploadState.Error(result.message)
                    }
                }
            } catch (e: Exception) {
                // This shouldn't happen normally, but adding as a safety measure
                Log.e(TAG, "Unhandled exception during avatar upload: ${e.message}")
                _avatarUploadState.value = AvatarUploadState.Error("Unexpected error: ${e.message}")
            }
        }
    }
    
    /**
     * Reset the avatar upload state to initial
     */
    fun resetAvatarUploadState() {
        Log.d(TAG, "Resetting avatar upload state")
        _avatarUploadState.value = AvatarUploadState.Initial
    }
    
    fun logout() {
        viewModelScope.launch {
            // Clear the token from the TokenManager
            tokenManager.clearToken()
            // This method will be called from the ProfileScreen
        }
    }
    
    fun addMusicVibe(vibe: String) {
        // This would update the user's music vibes in a real app
    }
    
    fun addFavouriteSinger(singer: String) {
        // This would update the user's favourite singers in a real app
    }
    
    /**
     * Load available genres from the backend
     * @param refresh If true, reload from the first page
     */
    fun loadGenres(refresh: Boolean = false) {
        viewModelScope.launch {
            try {
                if (refresh) {
                    currentGenresPage = 0
                    _genresState.value = GenresUiState.Loading
                } else if (_genresState.value is GenresUiState.Loading) {
                    // Already loading, avoid duplicate requests
                    return@launch
                } else {
                    _genresState.value = GenresUiState.Loading
                }
                
                val result = profileRepository.getAllGenres(currentGenresPage, genresPageSize)
                
                when (result) {
                    is ProfileRepository.GenresResult.Success -> {
                        val genresResponse = result.genresData
                        val genres = genresResponse.content
                        
                        // Always show Load More button unless content is empty
                        val hasMorePages = genres.isNotEmpty()
                        
                        Log.d(TAG, "Loaded ${genres.size} genres, hasMorePages=$hasMorePages")
                        Log.d(TAG, "DEBUG - Genre pagination: page=$currentGenresPage, totalElements=${genresResponse.totalElements}, totalPages=${genresResponse.totalPages}, last=${genresResponse.last}")
                        
                        if (refresh || currentGenresPage == 0) {
                            _genresState.value = GenresUiState.Success(genres, hasMorePages)
                            Log.d(TAG, "DEBUG - Setting initial UI state with hasMorePages=$hasMorePages, genres size=${genres.size}")
                        } else {
                            // Append to existing list if loading more pages
                            val currentGenres = (_genresState.value as? GenresUiState.Success)?.genres ?: emptyList()
                            val updatedGenres = currentGenres + genres
                            _genresState.value = GenresUiState.Success(updatedGenres, hasMorePages)
                        }
                        
                        // Increment page for next load if there are more pages
                        if (hasMorePages) {
                            currentGenresPage++
                        }
                    }
                    is ProfileRepository.GenresResult.Error -> {
                        val errorMessage = result.message
                        Log.e(TAG, "Error loading genres: $errorMessage")
                        _genresState.value = GenresUiState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error loading genres: ${e.message}")
                _genresState.value = GenresUiState.Error("Failed to load genres: ${e.message}")
            }
        }
    }
    
    /**
     * Load more genres (pagination)
     */
    fun loadMoreGenres() {
        val currentState = _genresState.value
        if (currentState is GenresUiState.Success && currentState.hasMorePages) {
            loadGenres(false)
        }
    }
    
    /**
     * Add a genre to the user's favorites
     * @param genreName The name of the genre to add
     */
    fun addGenreToFavorites(genreName: String) {
        viewModelScope.launch {
            try {
                _addGenreState.value = AddGenreState.Loading
                
                val result = profileRepository.addGenreToFavorites(genreName)
                
                when (result) {
                    is ProfileRepository.Result.Success -> {
                        Log.d(TAG, "Successfully added genre to favorites: $genreName")
                        _addGenreState.value = AddGenreState.Success
                        
                        // Reload profile to get updated list of genres
                        loadUserProfile()
                    }
                    is ProfileRepository.Result.Error -> {
                        val errorMessage = result.message
                        Log.e(TAG, "Error adding genre to favorites: $errorMessage")
                        _addGenreState.value = AddGenreState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error adding genre to favorites: ${e.message}")
                _addGenreState.value = AddGenreState.Error("Failed to add genre: ${e.message}")
            }
        }
    }
    
    /**
     * Reset the add genre state
     */
    fun resetAddGenreState() {
        _addGenreState.value = AddGenreState.Initial
    }
    
    /**
     * Reset the genre list state
     */
    fun resetGenresState() {
        _genresState.value = GenresUiState.Initial
    }
    
    /**
     * Load available artists from the backend
     * @param refresh If true, reload from the first page
     */
    fun loadArtists(refresh: Boolean = false) {
        viewModelScope.launch {
            try {
                if (refresh) {
                    currentArtistsPage = 0
                    _artistsState.value = ArtistsUiState.Loading
                } else if (_artistsState.value is ArtistsUiState.Loading) {
                    // Already loading, avoid duplicate requests
                    return@launch
                } else {
                    _artistsState.value = ArtistsUiState.Loading
                }
                
                val result = profileRepository.getAllArtists(currentArtistsPage, artistsPageSize)
                
                when (result) {
                    is ProfileRepository.ArtistsResult.Success -> {
                        val artistsResponse = result.artistsData
                        val artists = artistsResponse.content
                        
                        // Always show Load More button unless content is empty
                        val hasMorePages = artists.isNotEmpty()
                        
                        Log.d(TAG, "Loaded ${artists.size} artists, hasMorePages=$hasMorePages")
                        
                        if (refresh || currentArtistsPage == 0) {
                            _artistsState.value = ArtistsUiState.Success(artists, hasMorePages)
                        } else {
                            // Append to existing list if loading more pages
                            val currentArtists = (_artistsState.value as? ArtistsUiState.Success)?.artists ?: emptyList()
                            val updatedArtists = currentArtists + artists
                            _artistsState.value = ArtistsUiState.Success(updatedArtists, hasMorePages)
                        }
                        
                        // Increment page for next load if there are more pages
                        if (hasMorePages) {
                            currentArtistsPage++
                        }
                    }
                    is ProfileRepository.ArtistsResult.Error -> {
                        val errorMessage = result.message
                        Log.e(TAG, "Error loading artists: $errorMessage")
                        _artistsState.value = ArtistsUiState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error loading artists: ${e.message}")
                _artistsState.value = ArtistsUiState.Error("Failed to load artists: ${e.message}")
            }
        }
    }
    
    /**
     * Load more artists (pagination)
     */
    fun loadMoreArtists() {
        val currentState = _artistsState.value
        if (currentState is ArtistsUiState.Success && currentState.hasMorePages) {
            loadArtists(false)
        }
    }
    
    /**
     * Add an artist to the user's favorites
     * @param artistId The ID of the artist to add
     */
    fun addArtistToFavorites(artistId: String) {
        viewModelScope.launch {
            try {
                _addArtistState.value = AddArtistState.Loading
                
                val result = profileRepository.addArtistToFavorites(artistId)
                
                when (result) {
                    is ProfileRepository.Result.Success -> {
                        Log.d(TAG, "Successfully added artist to favorites: $artistId")
                        _addArtistState.value = AddArtistState.Success
                        
                        // Reload profile to get updated list of artists
                        loadUserProfile()
                    }
                    is ProfileRepository.Result.Error -> {
                        val errorMessage = result.message
                        Log.e(TAG, "Error adding artist to favorites: $errorMessage")
                        _addArtistState.value = AddArtistState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error adding artist to favorites: ${e.message}")
                _addArtistState.value = AddArtistState.Error("Failed to add artist: ${e.message}")
            }
        }
    }
    
    /**
     * Reset the add artist state
     */
    fun resetAddArtistState() {
        _addArtistState.value = AddArtistState.Initial
    }
    
    /**
     * Reset the artist list state
     */
    fun resetArtistsState() {
        _artistsState.value = ArtistsUiState.Initial
    }
    
    /**
     * Remove a genre from the user's favorites
     * @param genreName The name of the genre to remove
     */
    fun removeGenreFromFavorites(genreName: String) {
        viewModelScope.launch {
            try {
                _removeGenreState.value = RemoveGenreState.Loading
                
                val result = profileRepository.removeGenreFromFavorites(genreName)
                
                when (result) {
                    is ProfileRepository.Result.Success -> {
                        Log.d(TAG, "Successfully removed genre from favorites: $genreName")
                        _removeGenreState.value = RemoveGenreState.Success
                        
                        // Reload profile to get updated list of genres
                        loadUserProfile()
                    }
                    is ProfileRepository.Result.Error -> {
                        val errorMessage = result.message
                        Log.e(TAG, "Error removing genre from favorites: $errorMessage")
                        _removeGenreState.value = RemoveGenreState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error removing genre from favorites: ${e.message}")
                _removeGenreState.value = RemoveGenreState.Error("Failed to remove genre: ${e.message}")
            }
        }
    }
    
    /**
     * Reset the remove genre state
     */
    fun resetRemoveGenreState() {
        _removeGenreState.value = RemoveGenreState.Initial
    }
    
    /**
     * Remove an artist from the user's favorites
     * @param artistId The ID of the artist to remove
     */
    fun removeArtistFromFavorites(artistId: String) {
        viewModelScope.launch {
            try {
                _removeArtistState.value = RemoveArtistState.Loading
                
                val result = profileRepository.removeArtistFromFavorites(artistId)
                
                when (result) {
                    is ProfileRepository.Result.Success -> {
                        Log.d(TAG, "Successfully removed artist from favorites: $artistId")
                        _removeArtistState.value = RemoveArtistState.Success
                        
                        // Reload profile to get updated list of artists
                        loadUserProfile()
                    }
                    is ProfileRepository.Result.Error -> {
                        val errorMessage = result.message
                        Log.e(TAG, "Error removing artist from favorites: $errorMessage")
                        _removeArtistState.value = RemoveArtistState.Error(errorMessage)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error removing artist from favorites: ${e.message}")
                _removeArtistState.value = RemoveArtistState.Error("Failed to remove artist: ${e.message}")
            }
        }
    }
    
    /**
     * Reset the remove artist state
     */
    fun resetRemoveArtistState() {
        _removeArtistState.value = RemoveArtistState.Initial
    }
}
