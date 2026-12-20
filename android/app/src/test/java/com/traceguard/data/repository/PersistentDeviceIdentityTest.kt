package com.traceguard.data.repository

import com.traceguard.domain.repository.SecureKeyValueStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersistentDeviceIdentityTest {
    @Test
    fun installationIdentityPersistsAndIsAnAppGeneratedUuid() = runTest {
        val store = InMemorySecureKeyValueStore()
        val firstInstance = PersistentDeviceIdentity(store)
        val id = firstInstance.getOrCreateInstallationId()

        val restoredId = PersistentDeviceIdentity(store).getOrCreateInstallationId()

        assertEquals(id, restoredId)
        assertTrue(id.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")))
    }

    @Test
    fun differentStoresReceiveDifferentIdentities() = runTest {
        val firstId = PersistentDeviceIdentity(InMemorySecureKeyValueStore()).getOrCreateInstallationId()
        val secondId = PersistentDeviceIdentity(InMemorySecureKeyValueStore()).getOrCreateInstallationId()

        assertNotEquals(firstId, secondId)
    }

    private class InMemorySecureKeyValueStore : SecureKeyValueStore {
        private val values = mutableMapOf<String, String>()

        override suspend fun read(key: String) = values[key]
        override suspend fun write(key: String, value: String) {
            values[key] = value
        }
    }
}
