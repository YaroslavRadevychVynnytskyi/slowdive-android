package com.slowdive.profile.presentation

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.slowdive.profile.api.response.Artist
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ArtistSelectorDialog(
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit
) {
    val artistsState by viewModel.artistsState.collectAsState()
    val addArtistState by viewModel.addArtistState.collectAsState()
    val profileState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    
    // Get current user's favorite artists
    val currentFavoriteArtists = remember(profileState) {
        when (profileState) {
            is ProfileUiState.Success -> {
                (profileState as ProfileUiState.Success).userProfile.favouriteArtists
            }
            else -> emptyList()
        }
    }
    
    // Load artists when dialog is shown
    LaunchedEffect(Unit) {
        viewModel.loadArtists(true)
    }
    
    // Handle add artist success
    LaunchedEffect(addArtistState) {
        if (addArtistState is AddArtistState.Success) {
            // Reset state and dismiss dialog when artist is added
            viewModel.resetAddArtistState()
            onDismiss()
        }
    }
    
    Dialog(onDismissRequest = {
        viewModel.resetArtistsState()
        viewModel.resetAddArtistState()
        onDismiss()
    }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
            color = Color(0xFF1C1C1C)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Dialog title
                Text(
                    text = "Select an Artist",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Content based on state
                when (artistsState) {
                    is ArtistsUiState.Initial, is ArtistsUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                    
                    is ArtistsUiState.Error -> {
                        val errorMessage = (artistsState as ArtistsUiState.Error).message
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Error: $errorMessage",
                                    color = Color.Red,
                                    textAlign = TextAlign.Center
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Button(
                                    onClick = { viewModel.loadArtists(true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF333333),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                    
                    is ArtistsUiState.Success -> {
                        val artists = (artistsState as ArtistsUiState.Success).artists
                        val hasMorePages = (artistsState as ArtistsUiState.Success).hasMorePages
                        val listState = rememberLazyListState()
                        
                        // Debug log for hasMorePages
                        Log.d("ArtistSelectorDialog", "DEBUG - hasMorePages=$hasMorePages, artists size=${artists.size}")
                        
                        // Use a loading variable to show loading state when adding an artist
                        val isAddingArtist = addArtistState is AddArtistState.Loading
                        // Detect if more artists are being loaded
                        val isLoadingMore = remember(artistsState) {
                            artistsState is ArtistsUiState.Loading && artists.isNotEmpty()
                        }
                        var addArtistError by remember { mutableStateOf<String?>(null) }
                        
                        // Update error message when add artist fails
                        LaunchedEffect(addArtistState) {
                            if (addArtistState is AddArtistState.Error) {
                                addArtistError = (addArtistState as AddArtistState.Error).message
                            } else {
                                addArtistError = null
                            }
                        }
                        
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp)
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                items(artists) { artist ->
                                    val isAlreadyAdded = currentFavoriteArtists.contains(artist.name)
                                    
                                    ArtistItem(
                                        artist = artist,
                                        onSelect = { 
                                            // Only try to add if it's not already added
                                            if (!isAlreadyAdded) {
                                                viewModel.addArtistToFavorites(artist.artistId)
                                            }
                                        },
                                        isLoading = isAddingArtist,
                                        isAlreadyAdded = isAlreadyAdded
                                    )
                                }
                            }
                            
                            // Show explicit load more button at the bottom
                            if (hasMorePages) {
                                Button(
                                    onClick = { viewModel.loadMoreArtists() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF333333),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    enabled = !isLoadingMore
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Loading more artists...")
                                    } else {
                                        Text("Load More Artists")
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        
                        // Show error message if there was an error adding an artist
                        if (addArtistError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Error: $addArtistError",
                                color = Color.Red,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Cancel button
                Button(
                    onClick = {
                        viewModel.resetArtistsState()
                        viewModel.resetAddArtistState()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF444444),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun ArtistItem(
    artist: Artist,
    onSelect: () -> Unit,
    isLoading: Boolean,
    isAlreadyAdded: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isAlreadyAdded) Color(0xFF2D3737) else Color(0xFF2A2A2A))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = artist.name,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                
                // Show genres as smaller text
                if (artist.genres.isNotEmpty()) {
                    Text(
                        text = artist.genres.joinToString(", "),
                        color = Color.Gray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            
            if (isAlreadyAdded) {
                // Show "Added" button with check icon
                Button(
                    onClick = { /* Do nothing, already added */ },
                    enabled = false,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E6B52),
                        disabledContainerColor = Color(0xFF1E6B52),
                        contentColor = Color.White,
                        disabledContentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Added", fontSize = 14.sp)
                }
            } else {
                // Show regular Add button
                Button(
                    onClick = { onSelect() },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF333333),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.width(16.dp).height(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Adding...", fontSize = 14.sp)
                    } else {
                        Text("Add", fontSize = 14.sp)
                    }
                }
            }
        }
    }
} 