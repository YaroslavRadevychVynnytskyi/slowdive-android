package com.slowdive.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfile(
    val username: String = "slavko_slavik66",
    val email: String = "slavkoslavik@gmail.com",
    val avatarUrl: String? = null,
    val musicVibes: List<String> = listOf(
        "Cozy vibe", "Nice vibe", "Good vibe", "Cozy vibe",
        "vibe1", "Peace of mind", "Peace of mind", "vibe2"
    ),
    val favouriteSingers: List<String> = listOf(
        "David Bowie", "Tool", "Megadeth", "The Unsleeping",
        "Latexfauna", "Led Zeppelin", "The Cure", "Zenyk"
    )
)

sealed class ProfileUiState {
    data object Loading : ProfileUiState()
    data class Success(val userProfile: UserProfile) : ProfileUiState()
    data class Error(val message: String) : ProfileUiState()
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()
    
    init {
        loadUserProfile()
    }
    
    private fun loadUserProfile() {
        viewModelScope.launch {
            try {
                // In a real app, we would fetch profile data from a repository
                // For now, we're using mock data
                val mockProfile = UserProfile()
                _uiState.value = ProfileUiState.Success(mockProfile)
            } catch (e: Exception) {
                _uiState.value = ProfileUiState.Error("Failed to load profile: ${e.message}")
            }
        }
    }
    
    fun logout() {
        viewModelScope.launch {
            // In a real app, this would clear authentication tokens, etc.
            // For now, we'll just simulate the process
            // This method will be called from the ProfileScreen
        }
    }
    
    fun addMusicVibe(vibe: String) {
        // This would update the user's music vibes in a real app
    }
    
    fun addFavouriteSinger(singer: String) {
        // This would update the user's favourite singers in a real app
    }
}
