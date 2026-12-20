package com.traceguard.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthInputValidatorTest {
    @Test
    fun loginRequiresValidEmailAndPassword() {
        assertEquals("Enter a valid email address.", AuthInputValidator.validateLogin("bad", "secret123"))
        assertEquals("Enter your password.", AuthInputValidator.validateLogin("user@example.com", " "))
        assertNull(AuthInputValidator.validateLogin(" user@example.com ", "secret123"))
    }

    @Test
    fun registrationChecksPasswordLengthAndMatch() {
        assertEquals(
            "Password must be at least 8 characters.",
            AuthInputValidator.validateRegistration("user@example.com", "short", "short"),
        )
        assertEquals(
            "Passwords do not match.",
            AuthInputValidator.validateRegistration("user@example.com", "secret123", "different"),
        )
        assertNull(
            AuthInputValidator.validateRegistration("user@example.com", "secret123", "secret123"),
        )
    }
}
