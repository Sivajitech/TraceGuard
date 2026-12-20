package com.traceguard.presentation.auth

import com.traceguard.MainDispatcherRule
import com.traceguard.domain.model.AuthActionResult
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.domain.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun signInValidationPreventsRepositoryCall() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)

        viewModel.signIn("invalid-email", "secret123")
        advanceUntilIdle()

        assertEquals("Enter a valid email address.", viewModel.uiState.value.errorMessage)
        assertEquals(0, repository.signInCalls)
    }

    @Test
    fun authenticationTransitionsAcrossRestoreSignInAndSignOut() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()
        assertEquals(AuthenticationState.SignedOut, viewModel.uiState.value.authentication)

        viewModel.signIn("user@example.com", "secret123")
        advanceUntilIdle()
        assertEquals(AuthenticationState.SignedIn("user@example.com"), viewModel.uiState.value.authentication)
        assertFalse(viewModel.uiState.value.isSubmitting)

        viewModel.signOut()
        advanceUntilIdle()
        assertEquals(AuthenticationState.SignedOut, viewModel.uiState.value.authentication)
    }

    @Test
    fun registrationExposesConfirmationStep() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)
        advanceUntilIdle()

        viewModel.signUp("user@example.com", "secret123", "secret123")
        advanceUntilIdle()

        assertEquals("user@example.com", viewModel.uiState.value.awaitingConfirmationEmail)
        assertEquals("Check your email for a Cognito confirmation code.", viewModel.uiState.value.infoMessage)
    }

    private class FakeAuthRepository : AuthRepository {
        override val authenticationState = MutableStateFlow<AuthenticationState>(AuthenticationState.Checking)
        var signInCalls = 0

        override suspend fun restoreSession() {
            authenticationState.value = AuthenticationState.SignedOut
        }

        override suspend fun signIn(email: String, password: String): AuthActionResult {
            signInCalls++
            authenticationState.value = AuthenticationState.SignedIn(email)
            return AuthActionResult.Success
        }

        override suspend fun signUp(email: String, password: String) =
            AuthActionResult.ConfirmationRequired(email)

        override suspend fun confirmSignUp(email: String, code: String) = AuthActionResult.Success

        override suspend fun signOut(): AuthActionResult {
            authenticationState.value = AuthenticationState.SignedOut
            return AuthActionResult.Success
        }

        override suspend fun accessTokenOrNull(): String? = null
    }
}
