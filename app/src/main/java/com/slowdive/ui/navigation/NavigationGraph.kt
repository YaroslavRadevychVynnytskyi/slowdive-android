package com.slowdive.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.slowdive.auth.presentation.login.LoginScreen
import com.slowdive.auth.presentation.register.RegistrationScreen
import com.slowdive.main.presentation.MainScreen

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Main : Screen("main")
}

@Composable
fun NavigationGraph(
    navController: NavHostController,
    startDestination: String = Screen.Login.route
) {
    var token by remember { mutableStateOf<String?>(null) }

    NavHost(
        navController = navController,
        startDestination = if (token == null) Screen.Login.route else Screen.Main.route
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = { accessToken ->
                    token = accessToken
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegistration = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }
        composable(Screen.Register.route) {
            RegistrationScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Main.route) {
            MainScreen(
                onLogout = {
                    token = null
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }
    }
} 