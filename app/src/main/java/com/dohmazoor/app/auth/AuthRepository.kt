package com.dohmazoor.app.auth

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

/**
 * Local session-backed authentication repository supporting:
 * 1) Gmail / Google email sign-in
 * 2) Indian (+91) Phone Number 6-digit OTP verification
 * 3) Guest browsing
 *
 * NOTE: Until Firebase Auth (`google-services.json`) is connected for live Google OAuth and
 * SMS delivery, OTP codes are generated and verified locally on-device (demo mode).
 */
class AuthRepository(context: Context) {

    private val sessionFile = File(context.filesDir, "doh_mazoor_auth.json")
    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private var pendingOtp: OtpChallenge? = null

    fun requestPhoneOtp(rawPhone: String): Result<OtpChallenge> {
        val normalized = AuthValidator.normalizeIndianPhone(rawPhone)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number (starts with 6–9)."))
        val challenge = OtpChallenge(
            normalizedPhone = normalized,
            code = AuthValidator.generateSixDigitOtp(),
            expiresAtMillis = System.currentTimeMillis() + 5 * 60 * 1000L
        )
        pendingOtp = challenge
        return Result.success(challenge)
    }

    fun verifyPhoneOtp(rawPhone: String, enteredCode: String, displayName: String): AuthResult {
        val normalized = AuthValidator.normalizeIndianPhone(rawPhone)
            ?: return AuthResult.Error("Invalid phone number.")
        val challenge = pendingOtp
            ?: return AuthResult.Error("Please request an OTP first.")
        if (challenge.normalizedPhone != normalized) {
            return AuthResult.Error("Phone number changed — request a new OTP.")
        }
        if (System.currentTimeMillis() > challenge.expiresAtMillis) {
            pendingOtp = null
            return AuthResult.Error("OTP expired — please tap Resend OTP.")
        }
        val cleanCode = enteredCode.filter(Char::isDigit)
        if (cleanCode != challenge.code) {
            return AuthResult.Error("Incorrect 6-digit OTP. Please check and try again.")
        }
        pendingOtp = null
        val name = displayName.trim().ifBlank { "User ${normalized.takeLast(4)}" }
        val user = UserSession(
            userId = "ph_${normalized.filter(Char::isDigit)}",
            displayName = name,
            contact = normalized,
            method = AuthMethod.PHONE,
            verifiedAtMillis = System.currentTimeMillis()
        )
        saveSession(user)
        return AuthResult.Success(user)
    }

    fun signInWithGmail(rawEmail: String, rawName: String): AuthResult {
        val email = AuthValidator.normalizeEmail(rawEmail)
        if (!AuthValidator.isValidEmail(email)) {
            return AuthResult.Error("Enter a valid Gmail / email address (e.g. yourname@gmail.com).")
        }
        val name = rawName.trim().ifBlank { AuthValidator.defaultNameFromEmail(email) }
        val user = UserSession(
            userId = "gm_${email.hashCode().toUInt()}",
            displayName = name,
            contact = email,
            method = AuthMethod.GMAIL,
            verifiedAtMillis = System.currentTimeMillis()
        )
        saveSession(user)
        return AuthResult.Success(user)
    }

    fun continueAsGuest(): UserSession {
        val guest = UserSession(
            userId = "guest",
            displayName = "Guest",
            contact = "Offline Guest Mode",
            method = AuthMethod.GUEST,
            verifiedAtMillis = System.currentTimeMillis()
        )
        saveSession(guest)
        return guest
    }

    fun signOut() {
        pendingOtp = null
        _session.value = null
        runCatching { if (sessionFile.exists()) sessionFile.delete() }
    }

    private fun saveSession(user: UserSession) {
        _session.value = user
        runCatching {
            val obj = JSONObject().apply {
                put("userId", user.userId)
                put("displayName", user.displayName)
                put("contact", user.contact)
                put("method", user.method.name)
                put("verifiedAtMillis", user.verifiedAtMillis)
            }
            sessionFile.writeText(obj.toString())
        }
    }

    private fun loadSession(): UserSession? {
        return runCatching {
            if (!sessionFile.exists()) return null
            val o = JSONObject(sessionFile.readText())
            val method = runCatching { AuthMethod.valueOf(o.optString("method")) }
                .getOrDefault(AuthMethod.GUEST)
            UserSession(
                userId = o.optString("userId"),
                displayName = o.optString("displayName"),
                contact = o.optString("contact"),
                method = method,
                verifiedAtMillis = o.optLong("verifiedAtMillis", 0L)
            )
        }.getOrNull()
    }
}
