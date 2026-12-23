package com.dohmazoor.app.auth

enum class AuthMethod(val displayLabel: String) {
    GMAIL("Gmail / Google"),
    PHONE("Phone OTP"),
    GUEST("Guest Mode")
}

data class UserSession(
    val userId: String,
    val displayName: String,
    val contact: String,
    val method: AuthMethod,
    val verifiedAtMillis: Long,
    val firebaseBacked: Boolean = false,
    val emailVerified: Boolean = false
) {
    val isSignedIn: Boolean get() = method != AuthMethod.GUEST
    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "DM"
            }
        }
}

sealed class AuthResult {
    data class Success(val session: UserSession) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class OtpChallenge(
    val normalizedPhone: String,
    val code: String,
    val expiresAtMillis: Long
)

/**
 * Pure Kotlin validation & normalization helpers for Gmail/Email and Indian +91 phone login.
 * Kept free of Android framework classes so unit tests run fast on JVM.
 */
object AuthValidator {

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean = emailRegex.matches(normalizeEmail(raw))

    fun isGmailAddress(raw: String): Boolean {
        val e = normalizeEmail(raw)
        return isValidEmail(e) && (e.endsWith("@gmail.com") || e.endsWith("@googlemail.com"))
    }

    /**
     * Normalizes an Indian mobile number input (accepts "9829012345", "+91 98290-12345", "09829012345")
     * into "+91XXXXXXXXXX", or returns null if invalid.
     */
    fun normalizeIndianPhone(raw: String): String? {
        val digits = raw.filter(Char::isDigit)
        val tenDigits = when {
            digits.length == 10 -> digits
            digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            else -> return null
        }
        return if (tenDigits.first() in '6'..'9') "+91$tenDigits" else null
    }

    fun defaultNameFromEmail(email: String): String {
        val local = normalizeEmail(email).substringBefore('@')
        return local
            .replace(Regex("[._-]+"), " ")
            .replace(Regex("\\d+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
            .ifBlank { "DOH MAZOOR User" }
    }

    fun generateSixDigitOtp(randomProvider: () -> Int = { (100000..999999).random() }): String {
        val code = randomProvider().coerceIn(100000, 999999)
        return code.toString()
    }
}
