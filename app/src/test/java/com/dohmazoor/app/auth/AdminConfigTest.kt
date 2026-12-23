package com.dohmazoor.app.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminConfigTest {

    @Test
    fun `verified owner firebase gmail session is admin`() {
        val session = UserSession(
            userId = "owner-uid-1",
            displayName = "Hanaan Meer",
            contact = "hanaanmeer78@gmail.com",
            method = AuthMethod.GMAIL,
            verifiedAtMillis = 123456L,
            firebaseBacked = true,
            emailVerified = true
        )
        assertTrue(AdminConfig.isOwnerAdmin(session))
    }

    @Test
    fun `owner email with uppercase and whitespace still matches`() {
        val session = UserSession(
            userId = "owner-uid-1",
            displayName = "Hanaan Meer",
            contact = "  HanaanMeer78@Gmail.com ",
            method = AuthMethod.GMAIL,
            verifiedAtMillis = 123456L,
            firebaseBacked = true,
            emailVerified = true
        )
        assertTrue(AdminConfig.isOwnerAdmin(session))
    }

    @Test
    fun `unverified owner email is rejected`() {
        val session = UserSession(
            userId = "owner-uid-1",
            displayName = "Hanaan Meer",
            contact = "hanaanmeer78@gmail.com",
            method = AuthMethod.GMAIL,
            verifiedAtMillis = 123456L,
            firebaseBacked = true,
            emailVerified = false
        )
        assertFalse(AdminConfig.isOwnerAdmin(session))
    }

    @Test
    fun `non-firebase or guest session is rejected`() {
        val offline = UserSession(
            userId = "guest",
            displayName = "Hanaan",
            contact = "hanaanmeer78@gmail.com",
            method = AuthMethod.GUEST,
            verifiedAtMillis = 123456L,
            firebaseBacked = false,
            emailVerified = true
        )
        val spoofedLocal = offline.copy(userId = "local", method = AuthMethod.GMAIL)
        assertFalse(AdminConfig.isOwnerAdmin(offline))
        assertFalse(AdminConfig.isOwnerAdmin(spoofedLocal))
        assertFalse(AdminConfig.isOwnerAdmin(null))
    }

    @Test
    fun `other verified users are rejected`() {
        val other = UserSession(
            userId = "user-uid-2",
            displayName = "Other User",
            contact = "someoneelse@gmail.com",
            method = AuthMethod.GMAIL,
            verifiedAtMillis = 123456L,
            firebaseBacked = true,
            emailVerified = true
        )
        val substringAttempt = other.copy(contact = "hanaanmeer78@gmail.com.evil.com")
        assertFalse(AdminConfig.isOwnerAdmin(other))
        assertFalse(AdminConfig.isOwnerAdmin(substringAttempt))
    }
}
