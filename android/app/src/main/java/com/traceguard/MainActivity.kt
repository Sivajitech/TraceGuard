package com.traceguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.presentation.auth.AuthViewModel
import com.traceguard.presentation.components.TraceGuardTheme
import com.traceguard.presentation.dashboard.DashboardScreen
import com.traceguard.presentation.dashboard.DashboardViewModel
import com.traceguard.presentation.navigation.AuthNavigation
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TraceGuardTheme {
                TraceGuardApplicationContent(authViewModel) { dashboardViewModel }
            }
        }
    }
}

@Composable
private fun TraceGuardApplicationContent(
    authViewModel: AuthViewModel,
    dashboardViewModel: () -> DashboardViewModel,
) {
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    when (val authentication = state.authentication) {
        AuthenticationState.Checking -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        is AuthenticationState.SignedIn -> DashboardScreen(
            authentication = authentication,
            authUiState = state,
            authViewModel = authViewModel,
            dashboardViewModel = dashboardViewModel(),
        )

        else -> AuthNavigation(state, authViewModel)
    }
}
