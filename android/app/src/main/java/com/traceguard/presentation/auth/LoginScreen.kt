package com.traceguard.presentation.auth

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.presentation.components.MessageCard

@Composable
fun LoginScreen(
    state: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onNavigateToRegistration: () -> Unit,
    onRetrySessionRestore: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("TraceGuard", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Sign in to protect your devices.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth().testTag("login_email"),
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth().testTag("login_password"),
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
        Spacer(Modifier.height(20.dp))

        if (state.errorMessage != null) {
            MessageCard(state.errorMessage, isError = true)
            Spacer(Modifier.height(12.dp))
        }
        if (state.infoMessage != null) {
            MessageCard(state.infoMessage, isError = false)
            Spacer(Modifier.height(12.dp))
        }
        when (val authentication = state.authentication) {
            is AuthenticationState.ConfigurationRequired -> {
                MessageCard(authentication.message, isError = true)
                Spacer(Modifier.height(12.dp))
            }

            is AuthenticationState.SessionError -> {
                MessageCard(authentication.message, isError = true)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onRetrySessionRestore, modifier = Modifier.fillMaxWidth()) {
                    Text("Retry session restore")
                }
                Spacer(Modifier.height(12.dp))
            }

            else -> Unit
        }

        Button(
            onClick = { onSignIn(email, password) },
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().testTag("login_submit"),
        ) {
            if (state.isSubmitting) CircularProgressIndicator()
            else Text("Sign in")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onNavigateToRegistration,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().testTag("login_register"),
        ) {
            Text("Create an account")
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Location is collected only with your permission. TraceGuard cannot locate a powered-off phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
