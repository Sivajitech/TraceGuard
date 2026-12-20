package com.traceguard.core.network

import com.traceguard.BuildConfig
import com.traceguard.data.network.TraceGuardApi
import com.traceguard.domain.repository.AuthRepository
import java.net.URI
import java.net.URISyntaxException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ApiConfigurationException(message: String) : IllegalStateException(message)

@Singleton
class ApiClientFactory(
    private val authRepository: AuthRepository,
    private val configuredBaseUrl: String,
) {
    @Inject
    constructor(authRepository: AuthRepository) : this(authRepository, BuildConfig.API_BASE_URL)

    fun create(baseUrl: String = configuredBaseUrl): TraceGuardApi {
        if (baseUrl.isBlank()) {
            throw ApiConfigurationException(
                "Backend URL is missing. Set traceguardApiBaseUrl in Gradle properties.",
            )
        }

        val uri = try {
            URI(baseUrl)
        } catch (error: URISyntaxException) {
            throw ApiConfigurationException("Backend URL is invalid: ${error.reason}")
        }
        val isHttps = uri.scheme.equals("https", ignoreCase = true)
        val isLocalDebugHttp = BuildConfig.DEBUG &&
            uri.scheme.equals("http", ignoreCase = true) &&
            uri.host == "10.0.2.2"
        if (uri.host.isNullOrBlank() || (!isHttps && !isLocalDebugHttp)) {
            throw ApiConfigurationException("Use an HTTPS backend URL; HTTP is allowed only for the local emulator.")
        }
        if (!baseUrl.endsWith("/") || uri.rawQuery != null || uri.rawFragment != null || uri.rawUserInfo != null) {
            throw ApiConfigurationException("Backend URL must end in '/' and cannot include credentials or query values.")
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthorizationInterceptor(authRepository))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TraceGuardApi::class.java)
    }
}
