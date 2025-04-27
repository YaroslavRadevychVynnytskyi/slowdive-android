package com.slowdive.main.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.slowdive.biodata.presentation.BiodataScreen
import com.slowdive.profile.presentation.ProfileScreen

@Composable
fun MainScreen(
    onLogout: () -> Unit = {}
) {
    var selectedItem by remember { mutableStateOf(0) }
    val items = listOf("Home", "Biomedical Data", "Profile")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.Favorite,
        Icons.Default.Person
    )
    
    val nestedNavController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = { Icon(icons[index], contentDescription = item) },
                        label = { Text(item) },
                        selected = selectedItem == index,
                        onClick = { 
                            selectedItem = index
                            when (index) {
                                0 -> nestedNavController.navigate("home") {
                                    popUpTo("home") { inclusive = true }
                                }
                                1 -> nestedNavController.navigate("biomedical") {
                                    popUpTo("biomedical") { inclusive = true }
                                }
                                2 -> nestedNavController.navigate("profile") {
                                    popUpTo("profile") { inclusive = true }
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = nestedNavController,
                startDestination = "home"
            ) {
                composable("home") {
                    HomeScreen()
                }
                composable("biomedical") {
                    BiodataScreen()
                }
                composable("profile") {
                    ProfileScreen(onLogout = onLogout)
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Home Screen",
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

@Composable
fun BiomedicalDataScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Biomedical Data Screen",
            style = MaterialTheme.typography.headlineMedium
        )
    }
} 