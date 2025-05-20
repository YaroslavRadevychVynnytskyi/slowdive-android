package com.slowdive.main.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.slowdive.main.auth.SpotifyAuthManager
import com.slowdive.main.data.model.Track
import com.slowdive.main.service.PlayingState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val moodTracks by viewModel.moodTracks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isAuthenticated = authState is SpotifyAuthManager.AuthState.Authorized
    
    val isConnectedToSpotify by viewModel.isConnected.collectAsState()
    val isConnectingToSpotify by viewModel.isConnecting.collectAsState() 
    val connectionError by viewModel.connectionError.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val currentTrackImage by viewModel.currentTrackImage.collectAsState()
    val playingState by viewModel.playingState.collectAsState()

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            viewModel.tryAutoConnectSpotify(context)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            MainContent(
                isLoading = isLoading,
                isRefreshing = isRefreshing,
                errorMessage = errorMessage,
                isAuthenticated = isAuthenticated,
                connectionError = connectionError,
                isConnectingToSpotify = isConnectingToSpotify,
                isConnectedToSpotify = isConnectedToSpotify,
                moodTracks = moodTracks,
                currentTrack = currentTrack,
                playingState = playingState,
                onRetryLogin = { viewModel.retryLogin(context) },
                onClearError = { viewModel.clearError() },
                onInitiateLogin = { viewModel.initiateSpotifyLogin(context) },
                onConnectToSpotify = { viewModel.connectToSpotify(context) },
                onRefresh = { viewModel.onRefresh() },
                onTrackClick = { track, moodTitle -> viewModel.togglePlayback(track, moodTitle) }
            )
        }

        if (isConnectedToSpotify && currentTrack != null) {
            Divider()
            PlayerBar(
                track = currentTrack!!,
                trackImage = currentTrackImage,
                isPlaying = playingState == PlayingState.PLAYING,
                onPlayPauseClick = {
                    if (playingState == PlayingState.PLAYING) {
                        viewModel.pausePlayback()
                    } else {
                        viewModel.resumePlayback()
                    }
                },
                onPreviousClick = {
                    viewModel.skipToPreviousTrack()
                },
                onNextClick = {
                    viewModel.skipToNextTrack()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    isLoading: Boolean,
    isRefreshing: Boolean,
    errorMessage: String?,
    isAuthenticated: Boolean,
    connectionError: String?,
    isConnectingToSpotify: Boolean,
    isConnectedToSpotify: Boolean,
    moodTracks: Map<String, List<Track>>,
    currentTrack: com.spotify.protocol.types.Track?,
    playingState: PlayingState,
    onRetryLogin: () -> Unit,
    onClearError: () -> Unit,
    onInitiateLogin: () -> Unit,
    onConnectToSpotify: () -> Unit,
    onRefresh: () -> Unit,
    onTrackClick: (Track, String) -> Unit
) {
    if (isLoading && !isRefreshing) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(16.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = "Loading music recommendations...",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else if (errorMessage != null) {
        ErrorScreen(
            errorMessage = errorMessage,
            onRetryClick = onRetryLogin,
            onDismissClick = onClearError
        )
    } else if (!isAuthenticated) {
        SpotifyAuthScreen(
            onLoginClick = onInitiateLogin
        )
    } else if (connectionError != null) {
        SpotifyConnectionErrorScreen(
            errorMessage = connectionError,
            onRetryClick = onConnectToSpotify,
            onDismissClick = onClearError
        )
    } else if (isConnectingToSpotify) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(16.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = "Connecting to Spotify...",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    } else if (!isConnectedToSpotify) {
        SpotifyConnectScreen(
            onConnectClick = onConnectToSpotify
        )
    } else if (moodTracks.isEmpty() && !isRefreshing) {
        EmptyTracksScreen(
            onRefreshClick = onRefresh
        )
    } else {
        val state = rememberPullToRefreshState()

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            state = state,
            indicator = {
                Indicator(
                    modifier = Modifier.align(Alignment.TopCenter),
                    isRefreshing = isRefreshing,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    state = state
                )
            }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = spacedBy(16.dp)
            ) {
                items(moodTracks.entries.toList()) { (moodTitle, tracks) ->
                    MoodSection(
                        moodTitle = moodTitle,
                        tracks = tracks,
                        currentTrackId = currentTrack?.uri?.split(":")?.lastOrNull(),
                        isPlaying = playingState == PlayingState.PLAYING,
                        onTrackClick = { track -> onTrackClick(track, moodTitle) }
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerBar(
    track: com.spotify.protocol.types.Track,
    trackImage: Bitmap?,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Track image
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(MaterialTheme.shapes.small)
        ) {
            if (trackImage != null) {
                Image(
                    bitmap = trackImage.asImageBitmap(),
                    contentDescription = "Album art",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "\uD83C\uDFB5",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
        
        // Track info
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = track.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Playback controls
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onPreviousClick() },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous"
                )
            }
            
            IconButton(
                onClick = { onPlayPauseClick() },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play"
                )
            }
            
            IconButton(
                onClick = { onNextClick() },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next"
                )
            }
        }
    }
}

@Composable
fun SpotifyConnectionErrorScreen(
    errorMessage: String,
    onRetryClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Error",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        
        Text(
            text = "Spotify Connection Error",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        
        Text(
            text = "Make sure the Spotify app is installed and you're logged in.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = onRetryClick,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("Try Again")
        }
        
        TextButton(
            onClick = onDismissClick
        ) {
            Text("Dismiss")
        }
    }
}

@Composable
fun SpotifyConnectScreen(
    onConnectClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "Connect to Spotify App",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "To play full tracks, we need to connect to the Spotify app. Make sure you have it installed and are logged in.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = onConnectClick,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("Connect to Spotify App")
        }
    }
}

@Composable
fun ErrorScreen(
    errorMessage: String,
    onRetryClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Error",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        
        Text(
            text = "Authentication Error",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = onRetryClick,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("Try Again")
        }
        
        TextButton(
            onClick = onDismissClick
        ) {
            Text("Dismiss")
        }
    }
}

@Composable
fun SpotifyAuthScreen(
    onLoginClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "Connect to Spotify",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "To get personalized music recommendations based on your mood, please connect your Spotify account.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = onLoginClick,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("Connect to Spotify")
        }
    }
}

@Composable
fun EmptyTracksScreen(
    onRefreshClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "No music recommendations found",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "We couldn't find any music recommendations at the moment.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = onRefreshClick,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("Try Again")
        }
    }
}

@Composable
fun MoodSection(
    moodTitle: String,
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (Track) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = moodTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = spacedBy(12.dp)
            ) {
                items(tracks) { track ->
                    TrackItem(
                        track = track,
                        isCurrentTrack = currentTrackId == track.id,
                        isPlaying = isPlaying && currentTrackId == track.id,
                        onTrackClick = { onTrackClick(track) }
                    )
                }
            }
        }
    }
}

@Composable
fun TrackItem(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onTrackClick: () -> Unit
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier.width(120.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Album Cover - the entire cover is clickable
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable { onTrackClick() },
            contentAlignment = Alignment.Center
        ) {
            if (track.album.images.isNotEmpty()) {
                val imageUrl = track.album.images.first().url
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "${track.name} album cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Fallback if no image
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "\uD83C\uDFB5",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isCurrentTrack) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Now playing" else "Paused",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        
        // Track name
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = track.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
        
        // Artist name
        Text(
            text = track.artists.firstOrNull()?.name ?: "",
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}