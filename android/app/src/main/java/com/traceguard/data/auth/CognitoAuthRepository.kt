package com.traceguard.data.auth

import com.amplifyframework.auth.AuthException
import com.amplifyframework.auth.AuthUserAttribute
import com.amplifyframework.auth.AuthUserAttributeKey
import com.amplifyframework.auth.cognito.AWSCognitoAuthSession
import com.amplifyframework.auth.cognito.result.AWSCognitoAuthSignOutResult
import com.amplifyframework.auth.options.AuthSignUpOptions
import com.amplifyframework.auth.result.step.AuthSignUpStep
import com.amplifyframework.kotlin.core.Amplify
import com.traceguard.domain.model.AuthActionResult
import com.traceguard.domain.model.AuthenticationState
import com.traceguard.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class CognitoAuthRepository @Inject constructor(
    private val sdkStatus: AmplifyAuthSdkStatus,
) : AuthRepository {
    private val mutableAuthenticationState =
        MutableStateFlow<AuthenticationState>(AuthenticationState.Checking)

    override val authenticationState: StateFlow<AuthenticationState> =
        mutableAuthenticationState.asStateFlow()

    override suspend fun restoreSession() {
        if (!sdkStatus.isConfigured) {
            mutableAuthenticationState.value = AuthenticationState.ConfigurationRequired(
                sdkStatus.configurationError ?: "Cognito is not configured.",
            )
            return
        }

        try {
            val session = Amplify.Auth.fetchAuthSession()
            mutableAuthenticationState.value = if (session.isSignedIn) {
                AuthenticationState.SignedIn(email = Amplify.Auth.getCurrentUser().username)
            } else {
                AuthenticationState.SignedOut
            }
        } catch (_: AuthException) {
            mutableAuthenticationState.value = AuthenticationState.SessionError(
                "Could not restore the Cognito session. Check connectivity and try again.",
            )
        }
    }

    override suspend fun signIn(email: String, password: String): AuthActionResult {
        if (!sdkStatus.isConfigured) return configurationFailure()
        return try {
            val result = Amplify.Auth.signIn(email, password)
            if (result.isSignedIn) {
                mutableAuthenticationState.value = AuthenticationState.SignedIn(email)
                AuthActionResult.Success
            } else {
                AuthActionResult.Failure(
                    "Cognito requires an additional verification step not supported in this milestone.",
                )
            }
        } catch (_: AuthException) {
            AuthActionResult.Failure("Sign-in failed. Check your email, password, and connection.")
        }
    }

    override suspend fun signUp(email: String, password: String): AuthActionResult {
        if (!sdkStatus.isConfigured) return configurationFailure()
        return try {
            val options = AuthSignUpOptions.builder()
                .userAttributes(listOf(AuthUserAttribute(AuthUserAttributeKey.email(), email)))
                .build()
            val result = Amplify.Auth.signUp(email, password, options)
            if (result.isSignUpComplete) {
                AuthActionResult.Success
            } else if (result.nextStep.signUpStep == AuthSignUpStep.CONFIRM_SIGN_UP_STEP) {
                AuthActionResult.ConfirmationRequired(email)
            } else {
                AuthActionResult.Failure("Cognito requires an unsupported registration step.")
            }
        } catch (_: AuthException) {
            AuthActionResult.Failure("Registration failed. Check the email and Cognito configuration.")
        }
    }

    override suspend fun confirmSignUp(email: String, code: String): AuthActionResult {
        if (!sdkStatus.isConfigured) return configurationFailure()
        return try {
            val result = Amplify.Auth.confirmSignUp(email, code)
            if (result.isSignUpComplete) {
                mutableAuthenticationState.value = AuthenticationState.SignedOut
                AuthActionResult.Success
            } else {
                AuthActionResult.Failure("Cognito requested another confirmation step.")
            }
        } catch (_: AuthException) {
            AuthActionResult.Failure("Confirmation failed. Check the code and try again.")
        }
    }

    override suspend fun signOut(): AuthActionResult {
        if (!sdkStatus.isConfigured) return configurationFailure()
        return try {
            when (Amplify.Auth.signOut()) {
                is AWSCognitoAuthSignOutResult.CompleteSignOut -> {
                    mutableAuthenticationState.value = AuthenticationState.SignedOut
                    AuthActionResult.Success
                }

                is AWSCognitoAuthSignOutResult.PartialSignOut -> {
                    mutableAuthenticationState.value = AuthenticationState.SignedOut
                    AuthActionResult.Failure("Signed out on this device, but remote sign-out was incomplete.")
                }

                is AWSCognitoAuthSignOutResult.FailedSignOut ->
                    AuthActionResult.Failure("Sign-out failed. The session may still be active.")

                else -> AuthActionResult.Failure("Sign-out returned an unsupported result.")
            }
        } catch (_: AuthException) {
            AuthActionResult.Failure("Sign-out failed. Try again.")
        }
    }

    override suspend fun accessTokenOrNull(): String? {
        if (!sdkStatus.isConfigured) return null
        val session = Amplify.Auth.fetchAuthSession() as? AWSCognitoAuthSession ?: return null
        if (!session.isSignedIn) return null
        return session.userPoolTokensResult.value?.accessToken
    }

    private fun configurationFailure() = AuthActionResult.Failure(
        sdkStatus.configurationError ?: "Cognito is not configured.",
    )

}
