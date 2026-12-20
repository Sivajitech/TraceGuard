package com.traceguard.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.traceguard.presentation.auth.AuthUiState
import com.traceguard.presentation.auth.AuthViewModel
import com.traceguard.presentation.auth.LoginScreen
import com.traceguard.presentation.auth.RegistrationScreen

private const val LOGIN_ROUTE = "login"
private const val REGISTRATION_ROUTE = "registration"

@Composable
fun AuthNavigation(
    authUiState: AuthUiState,
    authViewModel: AuthViewModel,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(navController = navController, startDestination = LOGIN_ROUTE) {
        composable(LOGIN_ROUTE) {
            LoginScreen(
                state = authUiState,
                onSignIn = authViewModel::signIn,
                onNavigateToRegistration = {
                    authViewModel.clearMessages()
                    navController.navigate(REGISTRATION_ROUTE)
                },
                onRetrySessionRestore = authViewModel::restoreSession,
            )
        }
        composable(REGISTRATION_ROUTE) {
            RegistrationScreen(
                state = authUiState,
                onSignUp = authViewModel::signUp,
                onConfirmSignUp = authViewModel::confirmSignUp,
                onNavigateToLogin = {
                    authViewModel.clearMessages()
                    navController.popBackStack(LOGIN_ROUTE, inclusive = false)
                },
            )
        }
    }
}
