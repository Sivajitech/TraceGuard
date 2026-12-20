package com.traceguard.core.common

object AuthInputValidator {
    private val emailPattern = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String): String? =
        if (emailPattern.matches(email.trim())) null else "Enter a valid email address."

    fun validateLogin(email: String, password: String): String? =
        validateEmail(email) ?: if (password.isBlank()) "Enter your password." else null

    fun validateRegistration(email: String, password: String, confirmPassword: String): String? {
        validateEmail(email)?.let { return it }
        if (password.length < 8) return "Password must be at least 8 characters."
        return if (password != confirmPassword) "Passwords do not match." else null
    }

    fun validateConfirmationCode(code: String): String? =
        if (code.trim().isNotEmpty()) null else "Enter the confirmation code from Cognito."
}
