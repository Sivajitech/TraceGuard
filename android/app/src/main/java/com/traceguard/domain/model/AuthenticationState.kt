package com.traceguard.domain.model

sealed interface AuthenticationState {
    data object Checking : AuthenticationState
    data object SignedOut : AuthenticationState
    data class SignedIn(val email: String) : AuthenticationState
    data class ConfigurationRequired(val message: String) : AuthenticationState
    data class SessionError(val message: String) : AuthenticationState
}

sealed interface AuthActionResult {
    data object Success : AuthActionResult
    data class ConfirmationRequired(val email: String) : AuthActionResult
    data class Failure(val message: String) : AuthActionResult
}
