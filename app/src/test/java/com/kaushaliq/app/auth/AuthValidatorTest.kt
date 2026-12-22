package com.kaushaliq.app.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun validatesGmailAndEmailAddresses() {
        assertTrue(AuthValidator.isGmailAddress("hanaanmeer78@gmail.com"))
        assertTrue(AuthValidator.isGmailAddress("  TEST.User@GMAIL.COM "))
        assertTrue(AuthValidator.isValidEmail("helper@yahoo.com"))
        assertFalse(AuthValidator.isGmailAddress("helper@yahoo.com"))
        assertFalse(AuthValidator.isValidEmail("not-an-email"))
    }

    @Test
    fun normalizesIndianPhoneNumbers() {
        assertEquals("+919622470351", AuthValidator.normalizeIndianPhone("9622470351"))
        assertEquals("+919622470351", AuthValidator.normalizeIndianPhone("+91 96224-70351"))
        assertEquals("+919622470351", AuthValidator.normalizeIndianPhone("09622470351"))
        assertNull(AuthValidator.normalizeIndianPhone("1234567890"))
        assertNull(AuthValidator.normalizeIndianPhone("98765"))
    }

    @Test
    fun buildsDisplayNameFromEmail() {
        assertEquals("Hanaan Meer", AuthValidator.defaultNameFromEmail("hanaan.meer78@gmail.com"))
        assertEquals("Raju Kumar", AuthValidator.defaultNameFromEmail("raju_kumar@gmail.com"))
    }

    @Test
    fun generatesSixDigitOtp() {
        assertEquals("482913", AuthValidator.generateSixDigitOtp { 482913 })
        val otp = AuthValidator.generateSixDigitOtp()
        assertEquals(6, otp.length)
        assertTrue(otp.all(Char::isDigit))
    }
}
