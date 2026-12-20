package com.traceguard.domain.model

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiFailure) : ApiResult<Nothing>
}

sealed interface ApiFailure {
    data object NotConfigured : ApiFailure
    data object Unauthorized : ApiFailure
    data object Network : ApiFailure
    data object InvalidResponse : ApiFailure
    data class Http(val status: Int, val code: String?, val message: String?) : ApiFailure
}
