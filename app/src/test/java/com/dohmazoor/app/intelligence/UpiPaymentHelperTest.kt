package com.dohmazoor.app.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiPaymentHelperTest {

    @Test
    fun buildsValidTwoRupeeUpiDeepLink() {
        val uri = UpiPaymentHelper.buildUpiUriString(
            agreedJobAmount = 950,
            workerName = "Rajesh Verma",
            bookingId = "DM12345"
        )
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("pa=hanaanmeer78-1@okicici"))
        assertTrue(uri.contains("pn=DOH%20MAZOOR"))
        assertTrue(uri.contains("am=2.00"))
        assertTrue(uri.contains("cu=INR"))
        assertTrue(uri.contains("tr=DM12345"))
    }

    @Test
    fun parsesSuccessfulUpiResponse() {
        val res = UpiPaymentHelper.parseUpiResponse(
            "txnId=UPI123&responseCode=00&Status=SUCCESS&txnRef=DM12345&ApprovalRefNo=456789"
        )
        assertTrue(res.isSuccess)
        assertEquals("SUCCESS", res.status)
        assertEquals("456789", res.txnRef)
    }

    @Test
    fun parsesCancelledOrFailedUpiResponse() {
        val cancelled = UpiPaymentHelper.parseUpiResponse(null)
        assertFalse(cancelled.isSuccess)
        assertEquals("CANCELLED", cancelled.status)

        val failed = UpiPaymentHelper.parseUpiResponse("Status=FAILURE&txnRef=DM99")
        assertFalse(failed.isSuccess)
        assertEquals("FAILURE", failed.status)
        assertEquals("DM99", failed.txnRef)
    }

    @Test
    fun buildsBookingAmountUpiDeepLinkToOwner() {
        val uri = UpiPaymentHelper.buildBookingAmountUpiUri(
            bookingAmountInr = 1200,
            workerName = "Fayaz Ahmad",
            bookingId = "DMR900",
            bookingType = "Repair"
        )
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("pa=hanaanmeer78-1@okicici"))
        assertTrue(uri.contains("pn=DOH%20MAZOOR"))
        assertTrue(uri.contains("am=1200.00"))
        assertTrue(uri.contains("cu=INR"))
        assertTrue(uri.contains("tr=DMR900"))
        assertTrue(uri.contains("Repair"))
    }
}
