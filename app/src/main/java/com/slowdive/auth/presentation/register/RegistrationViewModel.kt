package com.slowdive.auth.presentation.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slowdive.auth.api.AuthenticationApi
import com.slowdive.auth.domain.error.ErrorMapper
import com.slowdive.auth.domain.request.RegistrationRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RegistrationViewModel @Inject constructor(
    private val authenticationApi: AuthenticationApi,
    private val errorMapper: ErrorMapper
) : ViewModel() {

    private val _uiState = MutableStateFlow<RegistrationUiState>(RegistrationUiState.Initial)
    val uiState: StateFlow<RegistrationUiState> = _uiState.asStateFlow()

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    fun onUsernameChange(value: String) {
        _username.value = value
    }

    fun onEmailChange(value: String) {
        _email.value = value
    }

    fun onPasswordChange(value: String) {
        _password.value = value
    }

    fun register() {
        if (!validateInput()) {
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = RegistrationUiState.Loading

                authenticationApi.signUp(
                    RegistrationRequest(
                        username = username.value,
                        email = email.value,
                        password = password.value
                    )
                )

                _uiState.value = RegistrationUiState.Success
            } catch (e: Exception) {
                _uiState.value = RegistrationUiState.Error(errorMapper.getErrorMessage(e))
            }
        }
    }

    private fun validateInput(): Boolean {
        if (username.value.length < 3 || username.value.length > 64) {
            _uiState.value = RegistrationUiState.Error("Username must be between 3 and 64 characters")
            return false
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.value).matches()) {
            _uiState.value = RegistrationUiState.Error("Wrong email format")
            return false
        }

        if (password.value.length < 8) {
            _uiState.value = RegistrationUiState.Error("Password must be at least 8 characters")
            return false
        }

        if (password.value.contains(" ")) {
            _uiState.value = RegistrationUiState.Error("Password must not contain spaces")
            return false
        }

        return true
    }
}

sealed class RegistrationUiState {
    data object Initial : RegistrationUiState()
    data object Loading : RegistrationUiState()
    data object Success : RegistrationUiState()
    data class Error(val message: String) : RegistrationUiState()
} 