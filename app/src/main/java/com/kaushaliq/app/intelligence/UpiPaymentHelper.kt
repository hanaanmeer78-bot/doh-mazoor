package com.kaushaliq.app.intelligence

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

data class UpiTxnResult(
    val isSuccess: Boolean,
    val status: String,
    val txnRef: String
)

/**
 * Builds standard NPCI `upi://pay` deep links for the ₹2 DOH MAZOOR platform fee.
 * Note: For user safety and RBI/NPCI rules, apps cannot silently auto-debit a bank
 * account; the customer must approve the ₹2 transfer with their UPI PIN in GPay or
 * another UPI app.
 */
object UpiPaymentHelper {
    const val OWNER_UPI_ID = "hanaanmeer78-1@okicici"
    const val OWNER_NAME = "DOH MAZOOR"
    const val PLATFORM_FEE_INR = 2
    const val GPAY_PACKAGE = "com.google.android.apps.nbu.paisa.user"

    fun buildUpiUriString(
        agreedJobAmount: Int,
        workerName: String,
        bookingId: String
    ): String {
        val safeNote = "DOH MAZOOR ₹$PLATFORM_FEE_INR fee for ${workerName.take(24)} (Job ₹$agreedJobAmount)"
        val encodedName = encode(OWNER_NAME)
        val encodedNote = encode(safeNote)
        val encodedRef = encode(bookingId.take(30))
        return "upi://pay?pa=$OWNER_UPI_ID&pn=$encodedName&am=$PLATFORM_FEE_INR.00&cu=INR&tn=$encodedNote&tr=$encodedRef"
    }

    fun buildUpiIntent(
        context: Context,
        agreedJobAmount: Int,
        workerName: String,
        bookingId: String,
        preferGpay: Boolean
    ): Intent {
        val uri = Uri.parse(buildUpiUriString(agreedJobAmount, workerName, bookingId))
        val baseIntent = Intent(Intent.ACTION_VIEW, uri)
        if (preferGpay) {
            val gpayIntent = Intent(baseIntent).apply { setPackage(GPAY_PACKAGE) }
            if (gpayIntent.resolveActivity(context.packageManager) != null) {
                return gpayIntent
            }
        }
        return Intent.createChooser(baseIntent, "Pay ₹$PLATFORM_FEE_INR via GPay or UPI")
    }

    fun parseUpiResponse(rawResponse: String?): UpiTxnResult {
        if (rawResponse.isNullOrBlank()) {
            return UpiTxnResult(isSuccess = false, status = "CANCELLED", txnRef = "")
        }
        val params = rawResponse.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else pair.substring(0, idx).lowercase() to pair.substring(idx + 1)
        }.toMap()

        val status = params["status"]?.uppercase() ?: "UNKNOWN"
        val ref = params["approvalrefno"] ?: params["txnref"] ?: params["txnid"] ?: ""
        return UpiTxnResult(
            isSuccess = status == "SUCCESS",
            status = status,
            txnRef = ref
        )
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
}
