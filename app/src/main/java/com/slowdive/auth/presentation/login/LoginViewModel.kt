package com.slowdive.auth.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slowdive.auth.api.AuthenticationApi
import com.slowdive.auth.domain.error.ErrorMapper
import com.slowdive.auth.domain.request.AuthenticationRequest
import com.slowdive.core.data.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authenticationApi: AuthenticationApi,
    private val errorMapper: ErrorMapper,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Initial)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    fun onUsernameChange(value: String) {
        _username.value = value
    }

    fun onPasswordChange(value: String) {
        _password.value = value
    }

    fun login() {
        viewModelScope.launch {
            try {
                _uiState.value = LoginUiState.Loading

                val response = authenticationApi.authenticate(
                    AuthenticationRequest(
                        username = username.value,
                        password = password.value
                    )
                )
                
                // Save the token to our token manager
                tokenManager.saveToken(response.accessToken)

                _uiState.value = LoginUiState.Success(response.accessToken)
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error(errorMapper.getErrorMessage(e))
            }
        }
    }
}

sealed class LoginUiState {
    data object Initial : LoginUiState()
    data object Loading : LoginUiState()
    data class Success(val token: String) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
} 