package com.traceguard.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.domain.model.Device
import com.traceguard.presentation.auth.AuthUiState
import com.traceguard.presentation.auth.AuthViewModel
import com.traceguard.presentation.components.MessageCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    authentication: AuthenticationState.SignedIn,
    authUiState: AuthUiState,
    authViewModel: AuthViewModel,
    dashboardViewModel: DashboardViewModel,
) {
    val state by dashboardViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TraceGuard") },
                actions = {
                    OutlinedButton(
                        onClick = authViewModel::signOut,
                        enabled = !authUiState.isSubmitting,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Text(if (authUiState.isSubmitting) "Signing out…" else "Sign out")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Account", style = MaterialTheme.typography.titleMedium)
                    Text("Authenticated with Cognito", color = MaterialTheme.colorScheme.primary)
                    Text(authentication.email, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backend connection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = when (state.connection) {
                            BackendConnectionState.CHECKING -> "Checking connection…"
                            BackendConnectionState.CONNECTED -> "Connected"
                            BackendConnectionState.UNREACHABLE -> "Unavailable"
                            BackendConnectionState.CONFIGURATION_REQUIRED -> "Configuration required"
                            BackendConnectionState.UNAUTHORIZED -> "Authentication rejected"
                        },
                        color = if (state.connection == BackendConnectionState.CONNECTED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    OutlinedButton(
                        onClick = dashboardViewModel::refresh,
                        enabled = !state.isRefreshing,
                    ) {
                        Text("Refresh")
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Protected devices", style = MaterialTheme.typography.titleMedium)
                    if (state.devices.isEmpty()) {
                        Text("No devices are registered to this account yet.")
                        OutlinedTextField(
                            value = state.deviceName,
                            onValueChange = dashboardViewModel::setDeviceName,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Device name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        )
                        Button(
                            onClick = dashboardViewModel::registerDevice,
                            enabled = !state.isRegistering && state.connection == BackendConnectionState.CONNECTED,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.isRegistering) CircularProgressIndicator()
                            else Text("Register this device")
                        }
                    } else {
                        state.devices.forEach { device -> DeviceCard(device) }
                    }
                }
            }

            state.installationId?.let { installationId ->
                Text(
                    "Local installation ID: $installationId\nThis random app ID is not a hardware identifier and cannot locate your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            authUiState.errorMessage?.let { MessageCard(it, isError = true) }
            state.errorMessage?.let { MessageCard(it, isError = true) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DeviceCard(device: Device) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(device.name, style = MaterialTheme.typography.titleSmall)
            Text("Device ID: ${device.id}", style = MaterialTheme.typography.bodySmall)
            Text("Status: ${device.status}", style = MaterialTheme.typography.bodySmall)
            Text(
                device.lastSeenAt?.let { "Last seen: $it" } ?: "No connection recorded yet",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
