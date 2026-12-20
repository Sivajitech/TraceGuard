package com.traceguard.data.repository

import com.traceguard.domain.repository.DeviceIdentity
import com.traceguard.domain.repository.DeviceIdentityException
import com.traceguard.domain.repository.SecureKeyValueStore
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class PersistentDeviceIdentity @Inject constructor(
    private val secureStore: SecureKeyValueStore,
) : DeviceIdentity {
    private val mutex = Mutex()

    override suspend fun getOrCreateInstallationId(): String = mutex.withLock {
        val existing = secureStore.read(INSTALLATION_ID_KEY)
        if (existing != null) {
            return@withLock try {
                UUID.fromString(existing).toString()
            } catch (error: IllegalArgumentException) {
                throw DeviceIdentityException("Stored installation identity is invalid.", error)
            }
        }

        val generated = UUID.randomUUID().toString()
        secureStore.write(INSTALLATION_ID_KEY, generated)
        generated
    }

    private companion object {
        const val INSTALLATION_ID_KEY = "installation_uuid"
    }
}
