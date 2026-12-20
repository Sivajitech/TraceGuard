package com.traceguard.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.traceguard.core.common.AuthInputValidator
import com.traceguard.domain.model.AuthActionResult
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val authentication: AuthenticationState = AuthenticationState.Checking,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val awaitingConfirmationEmail: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(AuthUiState())
    val uiState = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authenticationState.collect { authentication ->
                mutableUiState.update { it.copy(authentication = authentication) }
            }
        }
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            authRepository.restoreSession()
        }
    }

    fun signIn(email: String, password: String) {
        val validationError = AuthInputValidator.validateLogin(email, password)
        if (validationError != null) {
            updateMessages(error = validationError)
            return
        }

        viewModelScope.launch {
            beginSubmission()
            handle(authRepository.signIn(email.trim(), password))
        }
    }

    fun signUp(email: String, password: String, confirmPassword: String) {
        val validationError = AuthInputValidator.validateRegistration(email, password, confirmPassword)
        if (validationError != null) {
            updateMessages(error = validationError)
            return
        }

        viewModelScope.launch {
            beginSubmission()
            handle(authRepository.signUp(email.trim(), password))
        }
    }

    fun confirmSignUp(code: String) {
        val email = mutableUiState.value.awaitingConfirmationEmail ?: return
        val validationError = AuthInputValidator.validateConfirmationCode(code)
        if (validationError != null) {
            updateMessages(error = validationError)
            return
        }

        viewModelScope.launch {
            beginSubmission()
            when (val result = authRepository.confirmSignUp(email, code.trim())) {
                AuthActionResult.Success -> mutableUiState.update {
                    it.copy(
                        isSubmitting = false,
                        awaitingConfirmationEmail = null,
                        errorMessage = null,
                        infoMessage = "Account confirmed. Sign in with your email and password.",
                    )
                }

                is AuthActionResult.Failure -> finishWithError(result.message)
                is AuthActionResult.ConfirmationRequired -> finishWithError(
                    "Cognito requested an additional confirmation step.",
                )
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            beginSubmission()
            handle(authRepository.signOut())
        }
    }

    fun clearMessages() {
        mutableUiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun handle(result: AuthActionResult) {
        when (result) {
            AuthActionResult.Success -> mutableUiState.update {
                it.copy(isSubmitting = false, errorMessage = null, infoMessage = null)
            }

            is AuthActionResult.ConfirmationRequired -> mutableUiState.update {
                it.copy(
                    isSubmitting = false,
                    errorMessage = null,
                    infoMessage = "Check your email for a Cognito confirmation code.",
                    awaitingConfirmationEmail = result.email,
                )
            }

            is AuthActionResult.Failure -> finishWithError(result.message)
        }
    }

    private fun beginSubmission() {
        mutableUiState.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
    }

    private fun finishWithError(message: String) {
        mutableUiState.update { it.copy(isSubmitting = false, errorMessage = message) }
    }

    private fun updateMessages(error: String) {
        mutableUiState.update { it.copy(errorMessage = error, infoMessage = null) }
    }
}
