package com.slowdive

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.slowdive.auth.domain.AuthManager
import com.slowdive.main.auth.SpotifyAuthManager
import com.slowdive.main.service.SpotifyService
import com.slowdive.ui.navigation.NavigationGraph
import com.slowdive.ui.theme.SlowdiveTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    @Inject
    lateinit var spotifyAuthManager: SpotifyAuthManager
    
    @Inject
    lateinit var spotifyService: SpotifyService

    @Inject
    lateinit var authManager: AuthManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        
        setContent {
            SlowdiveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavigationGraph(
                        navController = navController,
                        authManager = authManager
                    )
                }
            }
        }

        lifecycleScope.launch {
            val isAuthenticated = authManager.isAuthenticated.first()
            if (isAuthenticated && 
                spotifyAuthManager.authState.value is SpotifyAuthManager.AuthState.Authorized && 
                spotifyService.shouldAutoConnect) {
                Log.d(TAG, "Attempting to auto-connect to Spotify on app start")
                spotifyService.connect(this@MainActivity) { connected ->
                    Log.d(TAG, "Auto-connect to Spotify result: $connected")
                }
            }
        }
    }
    
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }
    
    private fun handleIntent(intent: Intent) {
        if (intent.data != null && intent.data.toString().startsWith("com.slowdive://callback")) {
            Log.d(TAG, "Received callback from Spotify: ${intent.data}")
            lifecycleScope.launch {
                val success = spotifyAuthManager.handleAuthResponse(intent.data!!)
                
                if (success && spotifyService.shouldAutoConnect) {
                    spotifyService.connect(this@MainActivity) { connected ->
                        Log.d(TAG, "Auto-connect after auth: $connected")
                    }
                }
            }
        }
    }
    
    override fun onDestroy() {
        if (isFinishing) {
            Log.d(TAG, "App is finishing, disconnecting from Spotify")
            spotifyService.disconnect()
        }
        super.onDestroy()
    }
}