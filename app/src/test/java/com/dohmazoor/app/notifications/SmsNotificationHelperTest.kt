package com.dohmazoor.app.notifications

import com.dohmazoor.app.model.BookingRequest
import com.dohmazoor.app.model.Trade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsNotificationHelperTest {

    @Test
    fun cleanDialablePhoneFormatsIndianNumbers() {
        assertEquals("+919419012345", SmsNotificationHelper.cleanDialablePhone("94190 12345"))
        assertEquals("+919419012345", SmsNotificationHelper.cleanDialablePhone("+91-94190-12345"))
        assertEquals("01942472065", SmsNotificationHelper.cleanDialablePhone("0194-2472065"))
    }

    @Test
    fun buildBookingSmsMessageContainsDetails() {
        val booking = BookingRequest(
            id = "DM123",
            workerId = "w1",
            workerName = "Tariq Ahmad",
            trade = Trade.ELECTRICIAN,
            note = "Wiring fix in kitchen",
            budget = 700,
            status = "Requested",
            createdAt = "Just now",
            platformFeeInr = 2,
            feeStatus = "Fee Pending"
        )
        val msg = SmsNotificationHelper.buildBookingSmsMessage(booking, "Aamir")
        assertTrue(msg.contains("Tariq Ahmad"))
        assertTrue(msg.contains("Aamir"))
        assertTrue(msg.contains("DM123"))
        assertTrue(msg.contains("Rs.700"))
        assertTrue(msg.contains("Wiring fix in kitchen"))

        val uri = SmsNotificationHelper.buildSmsUriString("9419012345", msg)
        assertTrue(uri.startsWith("smsto:+919419012345?body="))
    }

    @Test
    fun buildBookingSmsUsesCustomTradeLabelForOther() {
        val booking = BookingRequest(
            id = "DM456",
            workerId = "w2",
            workerName = "Sana Mir",
            trade = Trade.OTHER,
            customTrade = "Physiotherapist",
            note = "",
            budget = 900,
            status = "Requested",
            createdAt = "Just now"
        )
        val msg = SmsNotificationHelper.buildBookingSmsMessage(booking, "Zoya")
        assertTrue(msg.contains("Physiotherapist profile"))
        assertTrue(msg.contains("Physiotherapist service requested"))
    }
}
