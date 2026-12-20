package com.traceguard.domain.repository

import com.traceguard.domain.model.AuthActionResult
import com.traceguard.domain.model.AuthenticationState
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authenticationState: StateFlow<AuthenticationState>

    suspend fun restoreSession()
    suspend fun signIn(email: String, password: String): AuthActionResult
    suspend fun signUp(email: String, password: String): AuthActionResult
    suspend fun confirmSignUp(email: String, code: String): AuthActionResult
    suspend fun signOut(): AuthActionResult
    suspend fun accessTokenOrNull(): String?
}
