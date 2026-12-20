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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.traceguard.presentation.components.MessageCard

@Composable
fun RegistrationScreen(
    state: AuthUiState,
    onSignUp: (String, String, String) -> Unit,
    onConfirmSignUp: (String) -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var confirmationCode by rememberSaveable { mutableStateOf("") }
    val awaitingConfirmation = state.awaitingConfirmationEmail != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            if (awaitingConfirmation) "Confirm your email" else "Create your account",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (awaitingConfirmation) {
                "Enter the code Cognito sent to ${state.awaitingConfirmationEmail}."
            } else {
                "Use an email address you can verify."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(24.dp))

        if (!awaitingConfirmation) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth().testTag("registration_email"),
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth().testTag("registration_password"),
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                modifier = Modifier.fillMaxWidth().testTag("registration_confirm_password"),
                label = { Text("Confirm password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            )
        } else {
            OutlinedTextField(
                value = confirmationCode,
                onValueChange = { confirmationCode = it },
                modifier = Modifier.fillMaxWidth().testTag("registration_confirmation_code"),
                label = { Text("Confirmation code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            )
        }
        Spacer(Modifier.height(20.dp))

        state.errorMessage?.let {
            MessageCard(it, isError = true)
            Spacer(Modifier.height(12.dp))
        }
        state.infoMessage?.let {
            MessageCard(it, isError = false)
            Spacer(Modifier.height(12.dp))
        }

        Button(
            onClick = {
                if (awaitingConfirmation) onConfirmSignUp(confirmationCode)
                else onSignUp(email, password, confirmPassword)
            },
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().testTag("registration_submit"),
        ) {
            if (state.isSubmitting) CircularProgressIndicator()
            else Text(if (awaitingConfirmation) "Confirm account" else "Create account")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onNavigateToLogin,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Back to sign in")
        }
    }
}
