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

    @Test
    fun buildRepairBookingAndWhatsAppApprovalMessage() {
        val repairBooking = BookingRequest(
            id = "DMR77",
            workerId = "w2",
            workerName = "Bilal Dar",
            trade = Trade.TAILOR,
            note = "Pashmina shawl border tear near pallu",
            budget = 850,
            status = "Requested",
            createdAt = "Just now",
            platformFeeInr = 2,
            feeStatus = "Payment Claimed",
            upiTxnRef = "UPI98765",
            bookingType = "Repair",
            repairCategory = "Shawl / Carpet Repair",
            urgency = "Same Day",
            preferredDateTime = "Tomorrow AM",
            serviceAddress = "Nowshera, Srinagar",
            customerPhone = "9906012345",
            paymentMode = "Booking Amount",
            paymentAmountInr = 850,
            approvalStatus = "Pending Approval"
        )
        val msg = SmsNotificationHelper.buildBookingSmsMessage(repairBooking, "Sana")
        assertTrue(msg.contains("Repair Booking Alert"))
        assertTrue(msg.contains("Shawl / Carpet Repair"))
        assertTrue(msg.contains("Same Day"))
        assertTrue(msg.contains("Tomorrow AM"))
        assertTrue(msg.contains("Nowshera, Srinagar"))
        assertTrue(msg.contains("Rs.850"))
        assertTrue(msg.contains("APPROVE"))

        val waUri = SmsNotificationHelper.buildWhatsAppUriString("94190 55555", msg)
        assertTrue(waUri.startsWith("https://wa.me/919419055555?text="))

        val approved = SmsNotificationHelper.buildApprovalReplyMessage(repairBooking, approved = true)
        assertTrue(approved.contains("APPROVED"))
        assertTrue(approved.contains("DMR77"))

        val declined = SmsNotificationHelper.buildApprovalReplyMessage(repairBooking, approved = false)
        assertTrue(declined.contains("unavailable"))
    }
}
