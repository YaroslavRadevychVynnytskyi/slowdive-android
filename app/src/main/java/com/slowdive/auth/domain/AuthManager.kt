package com.slowdive.auth.domain

import com.slowdive.core.data.TokenManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthManager @Inject constructor(
    private val tokenManager: TokenManager
) {
    val isAuthenticated: Flow<Boolean> = tokenManager.getToken().map { token ->
        token != null
    }

    suspend fun saveToken(token: String) {
        tokenManager.saveToken(token)
    }

    suspend fun clearToken() {
        tokenManager.clearToken()
    }
} 