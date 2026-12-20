package com.traceguard.domain.repository

interface DeviceIdentity {
    suspend fun getOrCreateInstallationId(): String
}

interface SecureKeyValueStore {
    suspend fun read(key: String): String?
    suspend fun write(key: String, value: String)
}

class DeviceIdentityException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)
