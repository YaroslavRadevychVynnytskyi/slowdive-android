package com.slowdive.profile.presentation

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    onLogout: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val TAG = "ProfileScreen"
    val uiState by viewModel.uiState.collectAsState()
    val avatarUploadState by viewModel.avatarUploadState.collectAsState()
    val removeGenreState by viewModel.removeGenreState.collectAsState()
    val removeArtistState by viewModel.removeArtistState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    
    // State for showing dialogs
    var showGenreSelectorDialog by remember { mutableStateOf(false) }
    var showArtistSelectorDialog by remember { mutableStateOf(false) }
    
    // State for tracking which items are being removed
    var selectedGenreToRemove by remember { mutableStateOf<String?>(null) }
    var selectedArtistToRemove by remember { mutableStateOf<String?>(null) }
    
    // State for confirmation dialog
    var showRemoveConfirmationDialog by remember { mutableStateOf(false) }
    var isRemovingGenre by remember { mutableStateOf(false) } // true for genre, false for artist
    
    // Create image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            Log.d(TAG, "Image selected, starting upload process")
            viewModel.uploadAvatar(context, it)
        }
    }
    
    // Handle avatar upload state changes
    LaunchedEffect(avatarUploadState) {
        Log.d(TAG, "Avatar upload state changed: $avatarUploadState")
        
        when (avatarUploadState) {
            is AvatarUploadState.Success -> {
                Log.d(TAG, "Avatar upload success, showing snackbar")
                snackbarHostState.showSnackbar("Avatar updated successfully")
                viewModel.resetAvatarUploadState()
            }
            is AvatarUploadState.Error -> {
                val errorMessage = (avatarUploadState as AvatarUploadState.Error).message
                Log.e(TAG, "Avatar upload error: $errorMessage")
                // Make sure to show the error message
                scope.launch {
                    snackbarHostState.showSnackbar("Error: $errorMessage")
                    // Reset the state after showing the error
                    viewModel.resetAvatarUploadState()
                }
            }
            is AvatarUploadState.Loading -> {
                Log.d(TAG, "Avatar upload loading...")
            }
            is AvatarUploadState.Initial -> {
                Log.d(TAG, "Avatar upload state is initial")
            }
        }
    }
    
    // Handle remove genre state changes
    LaunchedEffect(removeGenreState) {
        when (removeGenreState) {
            is RemoveGenreState.Success -> {
                snackbarHostState.showSnackbar("Genre removed successfully")
                viewModel.resetRemoveGenreState()
                selectedGenreToRemove = null
            }
            is RemoveGenreState.Error -> {
                val errorMessage = (removeGenreState as RemoveGenreState.Error).message
                snackbarHostState.showSnackbar("Error: $errorMessage")
                viewModel.resetRemoveGenreState()
                selectedGenreToRemove = null
            }
            else -> {} // No action for other states
        }
    }
    
    // Handle remove artist state changes
    LaunchedEffect(removeArtistState) {
        when (removeArtistState) {
            is RemoveArtistState.Success -> {
                snackbarHostState.showSnackbar("Artist removed successfully")
                viewModel.resetRemoveArtistState()
                selectedArtistToRemove = null
            }
            is RemoveArtistState.Error -> {
                val errorMessage = (removeArtistState as RemoveArtistState.Error).message
                snackbarHostState.showSnackbar("Error: $errorMessage")
                viewModel.resetRemoveArtistState()
                selectedArtistToRemove = null
            }
            else -> {} // No action for other states
        }
    }
    
    // Show genre selector dialog if showGenreSelectorDialog is true
    if (showGenreSelectorDialog) {
        GenreSelectorDialog(
            viewModel = viewModel,
            onDismiss = {
                showGenreSelectorDialog = false
            }
        )
    }
    
    // Show artist selector dialog if showArtistSelectorDialog is true
    if (showArtistSelectorDialog) {
        ArtistSelectorDialog(
            viewModel = viewModel,
            onDismiss = {
                showArtistSelectorDialog = false
            }
        )
    }
    
    // Confirmation dialog for removing items
    if (showRemoveConfirmationDialog) {
        val itemType = if (isRemovingGenre) "genre" else "artist"
        val itemName = if (isRemovingGenre) selectedGenreToRemove else selectedArtistToRemove
        
        AlertDialog(
            onDismissRequest = { showRemoveConfirmationDialog = false },
            title = { Text("Remove $itemType") },
            text = { Text("Are you sure you want to remove '$itemName' from your favorites?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isRemovingGenre && selectedGenreToRemove != null) {
                            viewModel.removeGenreFromFavorites(selectedGenreToRemove!!)
                        } else if (!isRemovingGenre && selectedArtistToRemove != null) {
                            viewModel.removeArtistFromFavorites(selectedArtistToRemove!!)
                        }
                        showRemoveConfirmationDialog = false
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showRemoveConfirmationDialog = false
                        selectedGenreToRemove = null
                        selectedArtistToRemove = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp)
                    .verticalScroll(scrollState)
            ) {
                // Profile header
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                when (uiState) {
                    is ProfileUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                    is ProfileUiState.Error -> {
                        val errorMessage = (uiState as ProfileUiState.Error).message
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(32.dp)
                                    .fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Connection Error",
                                    tint = Color(0xFFFF5252),
                                    modifier = Modifier.size(64.dp)
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Text(
                                    text = "Connection Error",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Text(
                                    text = "We couldn't connect to our servers. Please check your internet connection and try again.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.LightGray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                
                                Spacer(modifier = Modifier.height(24.dp))
                                
                                Button(
                                    onClick = { viewModel.loadUserProfile() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.padding(horizontal = 32.dp)
                                ) {
                                    Text("Retry", color = Color.White)
                                }
                            }
                        }
                    }
                    is ProfileUiState.Success -> {
                        val profile = (uiState as ProfileUiState.Success).userProfile
                        
                        // User info section with avatar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 24.dp)
                        ) {
                            // Avatar without long-press functionality
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(Color.Gray),
                                contentAlignment = Alignment.Center
                            ) {
                                // Display avatar if available
                                profile.avatar?.let { avatarBitmap ->
                                    androidx.compose.foundation.Image(
                                        bitmap = avatarBitmap.asImageBitmap(),
                                        contentDescription = "Profile Avatar",
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                
                                // Show loading indicator when uploading
                                if (avatarUploadState is AvatarUploadState.Loading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            modifier = Modifier.size(30.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }
                            
                            Column(
                                modifier = Modifier.padding(start = 16.dp)
                            ) {
                                Text(
                                    text = profile.username,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = profile.email,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray
                                )
                                
                                // Change Avatar button
                                Button(
                                    onClick = {
                                        Log.d(TAG, "Change avatar button clicked, launching image picker")
                                        imagePickerLauncher.launch("image/*")
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF222222),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Change Avatar",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        
                        // Music vibes section
                        SectionHeader(
                            title = "Favourite Genres",
                            onAddClick = { showGenreSelectorDialog = true }
                        )
                        
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            profile.favouriteGenres.forEach { genre ->
                                Box(
                                    modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
                                ) {
                                    VibeTile(
                                        text = genre,
                                        isSelected = selectedGenreToRemove == genre,
                                        onClick = {
                                            if (selectedGenreToRemove == genre) {
                                                selectedGenreToRemove = null
                                            } else {
                                                selectedGenreToRemove = genre
                                            }
                                        },
                                        onRemove = { 
                                            isRemovingGenre = true
                                            showRemoveConfirmationDialog = true
                                        }
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Favourite singers section
                        SectionHeader(
                            title = "Favourite Artists",
                            onAddClick = { showArtistSelectorDialog = true }
                        )
                        
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            profile.favouriteArtists.forEach { artist ->
                                Box(
                                    modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
                                ) {
                                    VibeTile(
                                        text = artist,
                                        isSelected = selectedArtistToRemove == artist,
                                        onClick = {
                                            if (selectedArtistToRemove == artist) {
                                                selectedArtistToRemove = null
                                            } else {
                                                selectedArtistToRemove = artist
                                            }
                                        },
                                        onRemove = { 
                                            isRemovingGenre = false
                                            showRemoveConfirmationDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Log out button
                Button(
                    onClick = { 
                        viewModel.logout()
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.Red
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Log out",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        // Snackbar host for showing upload status
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data ->
            Snackbar(
                containerColor = Color(0xFF333333),
                contentColor = Color.White,
                snackbarData = data
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF222222),
                contentColor = Color.White
            ),
            modifier = Modifier.height(32.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add",
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Add new",
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun VibeTile(
    text: String,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    FilledTonalButton(
        onClick = { onClick() },
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isSelected) Color(0xFF444444) else Color.DarkGray,
            contentColor = Color.White
        ),
        modifier = Modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                maxLines = 1
            )
            
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { onRemove() },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = Color.Red,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
