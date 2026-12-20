package com.traceguard.data.auth

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AmplifyAuthSdkStatus @Inject constructor() {
    @Volatile
    var configurationError: String? = "Cognito is not configured."
        private set

    val isConfigured: Boolean
        get() = configurationError == null

    fun markConfigured() {
        configurationError = null
    }

    fun markUnavailable(message: String) {
        configurationError = message
    }
}
