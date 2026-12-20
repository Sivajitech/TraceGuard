package com.traceguard.core.security

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidKeystorePreferencesStoreTest {
    @Test
    fun encryptedPreferenceCanBeReadAfterCreatingAnotherStoreInstance() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "instrumentation_test_${UUID.randomUUID()}"
        val value = UUID.randomUUID().toString()

        AndroidKeystorePreferencesStore(context).write(key, value)
        val restored = AndroidKeystorePreferencesStore(context).read(key)

        assertEquals(value, restored)
    }
}
