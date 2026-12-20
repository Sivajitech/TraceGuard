package com.traceguard.core.network

import com.amplifyframework.auth.AuthException
import com.traceguard.domain.repository.AuthRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class AuthorizationInterceptor(
    private val authRepository: AuthRepository,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = try {
            runBlocking(Dispatchers.IO) { authRepository.accessTokenOrNull() }
        } catch (error: AuthException) {
            throw IOException("Could not retrieve the authenticated session.", error)
        }

        val authenticatedRequest = if (token.isNullOrBlank()) {
            request
        } else {
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(authenticatedRequest)
    }
}
