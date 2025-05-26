package com.slowdive.main.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.slowdive.main.data.model.SpotifyTokenResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpotifyAuthManager @Inject constructor(
    private val context: Context,
    private val spotifyAuthApi: SpotifyAuthApi
) {
    companion object {
        private const val TAG = "SpotifyAuthManager"
        private const val CLIENT_ID = "e2db767053a84333857754804b8d8ec2"
        private const val REDIRECT_URI = "com.slowdive://callback"
        private const val AUTHORIZATION_ENDPOINT = "https://accounts.spotify.com/authorize"

        private const val SCOPE = "user-read-private user-read-email streaming app-remote-control user-modify-playback-state"
        
        private const val PREF_NAME = "spotify_auth"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_IN = "expires_in"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_CODE_VERIFIER = "code_verifier"
        private const val KEY_AUTH_ERROR = "auth_error"

        private const val REFRESH_THRESHOLD_MS = 5 * 60 * 1000L
    }
    
    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthorized)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    
    init {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0)
        
        if (accessToken != null && System.currentTimeMillis() < expiresAt) {
            _authState.value = AuthState.Authorized(accessToken)
        } else if (prefs.getString(KEY_REFRESH_TOKEN, null) != null) {
            _authState.value = AuthState.NeedsRefresh
        }
    }
    
    fun createAuthorizationRequest(): Intent {
        Log.d(TAG, "Creating authorization request with CLIENT_ID: $CLIENT_ID and REDIRECT_URI: $REDIRECT_URI")

        val possible = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val secureRandom = SecureRandom()
        val codeVerifier = (0 until 64).map { possible[secureRandom.nextInt(possible.length)] }.joinToString("")
        
        Log.d(TAG, "Generated code verifier: $codeVerifier")

        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CODE_VERIFIER, codeVerifier)
            .apply()

        val codeChallenge = createCodeChallenge(codeVerifier)
        Log.d(TAG, "Generated code challenge: $codeChallenge")

        val authUri = Uri.parse(AUTHORIZATION_ENDPOINT).buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .build()
        
        Log.d(TAG, "Authorization URI: $authUri")

        return Intent(Intent.ACTION_VIEW, authUri)
    }
    
    suspend fun handleAuthResponse(uri: Uri): Boolean {
        Log.d(TAG, "Handling auth response: $uri")
        if (uri.toString().startsWith(REDIRECT_URI)) {
            val code = uri.getQueryParameter("code")
            val error = uri.getQueryParameter("error")
            
            if (error != null) {
                Log.e(TAG, "Auth error: $error")
                _authState.value = AuthState.Error("Spotify auth error: $error")
                context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_AUTH_ERROR, error)
                    .apply()
                return false
            }
            
            if (code != null) {
                Log.d(TAG, "Got auth code: $code")
                return exchangeCodeForToken(code)
            }
        }
        return false
    }
    
    private suspend fun exchangeCodeForToken(code: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                val codeVerifier = prefs.getString(KEY_CODE_VERIFIER, null)
                
                if (codeVerifier == null) {
                    Log.e(TAG, "Code verifier is null")
                    _authState.value = AuthState.Error("Code verifier not found")
                    return@withContext false
                }
                
                Log.d(TAG, "Exchanging code for token with verifier: $codeVerifier")
                
                val response = spotifyAuthApi.getToken(
                    clientId = CLIENT_ID,
                    grantType = "authorization_code",
                    code = code,
                    redirectUri = REDIRECT_URI,
                    codeVerifier = codeVerifier
                )
                
                Log.d(TAG, "Token received: access token length=${response.accessToken.length}, refresh token=${response.refreshToken != null}")
                
                saveTokenResponse(response)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error exchanging code for token", e)
                _authState.value = AuthState.Error("Failed to exchange code: ${e.message}")
                false
            }
        }
    }
    
    suspend fun refreshToken(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null)
                
                if (refreshToken == null) {
                    Log.e(TAG, "Refresh token is null")
                    _authState.value = AuthState.Error("Refresh token not found")
                    return@withContext false
                }
                
                Log.d(TAG, "Refreshing token")
                
                val response = spotifyAuthApi.refreshToken(
                    clientId = CLIENT_ID,
                    grantType = "refresh_token",
                    refreshToken = refreshToken
                )
                
                Log.d(TAG, "Token refreshed: access token length=${response.accessToken.length}")
                
                saveTokenResponse(response)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error refreshing token", e)
                _authState.value = AuthState.Error("Failed to refresh token: ${e.message}")
                false
            }
        }
    }
    
    private fun saveTokenResponse(response: SpotifyTokenResponse) {
        val expiresAt = System.currentTimeMillis() + (response.expiresIn * 1000)
        
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().apply {
            putString(KEY_ACCESS_TOKEN, response.accessToken)
            putInt(KEY_EXPIRES_IN, response.expiresIn)
            if (response.refreshToken != null) {
                putString(KEY_REFRESH_TOKEN, response.refreshToken)
            }
            putLong(KEY_EXPIRES_AT, expiresAt)
            apply()
        }
        
        _authState.value = AuthState.Authorized(response.accessToken)
    }
    
    fun getAccessToken(): String? {
        val currentState = authState.value
        if (currentState is AuthState.Authorized) {
            return currentState.token
        }
        
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0)
        
        return if (accessToken != null && System.currentTimeMillis() < expiresAt) {
            accessToken
        } else {
            null
        }
    }
    
    suspend fun getValidAccessToken(): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0)
        val currentTime = System.currentTimeMillis()
        
        return when {
            accessToken == null -> null
            currentTime >= expiresAt -> {
                if (refreshToken()) {
                    prefs.getString(KEY_ACCESS_TOKEN, null)
                } else {
                    null
                }
            }
            currentTime >= (expiresAt - REFRESH_THRESHOLD_MS) -> {
                if (refreshToken()) {
                    prefs.getString(KEY_ACCESS_TOKEN, null)
                } else {
                    accessToken
                }
            }
            else -> accessToken
        }
    }
    
    fun logout() {
        Log.d(TAG, "Logging out")
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        _authState.value = AuthState.Unauthorized
    }
    
    private fun createCodeChallenge(codeVerifier: String): String {
        val bytes = codeVerifier.toByteArray(Charsets.US_ASCII)
        val messageDigest = MessageDigest.getInstance("SHA-256")
        messageDigest.update(bytes, 0, bytes.size)
        val digest = messageDigest.digest()
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
    
    sealed class AuthState {
        object Unauthorized : AuthState()
        object NeedsRefresh : AuthState()
        data class Authorized(val token: String) : AuthState()
        data class Error(val message: String) : AuthState()
    }
}