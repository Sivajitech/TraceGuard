package com.traceguard.presentation.auth

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithText
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.presentation.components.TraceGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AuthScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loginScreenSubmitsEnteredCredentials() {
        var submittedEmail: String? = null
        var submittedPassword: String? = null
        composeRule.setContent {
            TraceGuardTheme {
                LoginScreen(
                    state = AuthUiState(authentication = AuthenticationState.SignedOut),
                    onSignIn = { email, password ->
                        submittedEmail = email
                        submittedPassword = password
                    },
                    onNavigateToRegistration = {},
                    onRetrySessionRestore = {},
                )
            }
        }

        composeRule.onNodeWithTag("login_email").performTextInput("user@example.com")
        composeRule.onNodeWithTag("login_password").performTextInput("secret123")
        composeRule.onNodeWithTag("login_submit").performClick()

        composeRule.runOnIdle {
            assertEquals("user@example.com", submittedEmail)
            assertEquals("secret123", submittedPassword)
        }
        composeRule.onNodeWithText("Sign in to protect your devices.").assertExists()
    }

    @Test
    fun registrationScreenSubmitsMatchingDetails() {
        var submitted: List<String>? = null
        composeRule.setContent {
            TraceGuardTheme {
                RegistrationScreen(
                    state = AuthUiState(authentication = AuthenticationState.SignedOut),
                    onSignUp = { email, password, confirmation -> submitted = listOf(email, password, confirmation) },
                    onConfirmSignUp = {},
                    onNavigateToLogin = {},
                )
            }
        }

        composeRule.onNodeWithTag("registration_email").performTextInput("user@example.com")
        composeRule.onNodeWithTag("registration_password").performTextInput("secret123")
        composeRule.onNodeWithTag("registration_confirm_password").performTextInput("secret123")
        composeRule.onNodeWithTag("registration_submit").performClick()

        composeRule.runOnIdle {
            assertEquals(listOf("user@example.com", "secret123", "secret123"), submitted)
        }
        composeRule.onNodeWithText("Use an email address you can verify.").assertTextContains("email")
    }
}
