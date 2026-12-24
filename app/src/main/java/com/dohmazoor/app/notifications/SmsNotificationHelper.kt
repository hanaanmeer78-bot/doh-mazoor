package com.dohmazoor.app.notifications

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.dohmazoor.app.model.BookingRequest
import com.dohmazoor.app.model.WorkerProfile
import java.net.URLEncoder

/**
 * Builds and launches SMS booking notifications to the worker's phone number.
 *
 * Uses Android's `ACTION_SENDTO` (`smsto:`) intent so messages are sent directly via the
 * booker's own SIM without exposing server API keys or requiring restricted `SEND_SMS`
 * permissions.
 */
object SmsNotificationHelper {

    fun cleanDialablePhone(raw: String): String {
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter(Char::isDigit)
        if (digits.isEmpty()) return ""
        return when {
            hasPlus -> "+$digits"
            digits.length == 10 && digits.first() in '6'..'9' -> "+91$digits"
            else -> digits
        }
    }

    fun cleanWhatsAppDigits(raw: String): String {
        val digits = raw.filter(Char::isDigit)
        return when {
            digits.length == 10 && digits.first() in '6'..'9' -> "91$digits"
            digits.length > 10 -> digits
            else -> digits
        }
    }

    fun buildBookingSmsMessage(
        booking: BookingRequest,
        customerName: String,
        workerName: String = booking.workerName
    ): String {
        val safeCustomer = customerName.trim().ifBlank { "A DOH MAZOOR user" }
        val roleName = booking.tradeLabel()
        val safeNote = booking.note.trim().ifBlank { "$roleName service requested" }
        val isRepair = booking.bookingType.contains("Repair", ignoreCase = true)
        val header = if (isRepair) {
            "DOH MAZOOR Repair Booking Alert!"
        } else {
            "DOH MAZOOR Booking Alert!"
        }
        return buildString {
            append("$header\n")
            append("Hi $workerName, $safeCustomer booked your $roleName profile for approval.\n")
            append("Type: ${booking.bookingType}\n")
            if (booking.repairCategory.isNotBlank()) {
                append("Repair Category: ${booking.repairCategory}\n")
            }
            if (booking.urgency.isNotBlank() && !booking.urgency.equals("Normal", ignoreCase = true)) {
                append("Urgency: ${booking.urgency}\n")
            }
            append("Job: $safeNote\n")
            if (booking.preferredDateTime.isNotBlank()) {
                append("Preferred Time: ${booking.preferredDateTime}\n")
            }
            if (booking.serviceAddress.isNotBlank()) {
                append("Address: ${booking.serviceAddress}\n")
            }
            if (booking.customerPhone.isNotBlank()) {
                append("Customer Phone: ${booking.customerPhone}\n")
            }
            append("Agreed Amount: Rs.${booking.budget}\n")
            if (booking.paymentAmountInr > 0) {
                append("Booking Payment to DOH MAZOOR: Rs.${booking.paymentAmountInr} (${booking.feeStatus})\n")
            }
            append("Booking ID: ${booking.id}\n")
            append("Fee Status: ${booking.feeStatus}\n")
            if (booking.upiTxnRef.isNotBlank()) {
                append("UPI Ref: ${booking.upiTxnRef}\n")
            }
            append("Please reply YES to APPROVE or NO to decline, or open DOH MAZOOR app to confirm.")
        }
    }

    fun buildApprovalReplyMessage(
        booking: BookingRequest,
        approved: Boolean,
        workerName: String = booking.workerName
    ): String = if (approved) {
        "Hi! $workerName has APPROVED your DOH MAZOOR ${booking.bookingType} request (${booking.id}) for Rs.${booking.budget}." +
            (if (booking.preferredDateTime.isNotBlank()) " Time: ${booking.preferredDateTime}." else "") +
            " We will contact you shortly."
    } else {
        "Hi, sorry $workerName is currently unavailable to approve your DOH MAZOOR request (${booking.id}). Please try another artisan in the app."
    }

    fun buildWhatsAppUriString(phone: String, message: String): String {
        val target = cleanWhatsAppDigits(phone)
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://wa.me/$target?text=$encoded"
    }

    fun buildSmsUriString(phone: String, message: String): String {
        val target = cleanDialablePhone(phone)
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "smsto:$target?body=$encoded"
    }

    fun buildSmsIntent(phone: String, message: String): Intent {
        val target = cleanDialablePhone(phone)
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$target")
            putExtra("sms_body", message)
        }
    }

    fun sendBookingSms(
        context: Context,
        worker: WorkerProfile,
        booking: BookingRequest,
        customerName: String
    ): Boolean {
        val phone = cleanDialablePhone(worker.phone)
        if (phone.length < 7) return false
        val body = buildBookingSmsMessage(booking, customerName, worker.name)
        val intent = buildSmsIntent(phone, body)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun sendWhatsAppApprovalMessage(
        context: Context,
        phone: String,
        message: String
    ): Boolean {
        val target = cleanWhatsAppDigits(phone)
        if (target.length < 7) return false
        val waUri = Uri.parse(buildWhatsAppUriString(phone, message))
        val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in waPackages) {
            val intent = Intent(Intent.ACTION_VIEW, waUri).apply { setPackage(pkg) }
            if (runCatching { context.startActivity(intent) }.isSuccess) return true
        }
        val genericView = Intent(Intent.ACTION_VIEW, waUri)
        if (runCatching { context.startActivity(genericView) }.isSuccess) return true
        return false
    }

    fun sendBookingWhatsAppApproval(
        context: Context,
        worker: WorkerProfile,
        booking: BookingRequest,
        customerName: String
    ): Boolean {
        val targetPhone = worker.whatsappPhone.ifBlank { worker.phone }
        val body = buildBookingSmsMessage(booking, customerName, worker.name)
        return sendWhatsAppApprovalMessage(context, targetPhone, body)
    }

    /**
     * Dispatches a direct approval request to the artisan using their preferred
     * channel (WhatsApp -> SMS fallback, SMS -> WhatsApp fallback, or Call).
     * Returns a short human-readable status message describing what opened.
     */
    fun sendDirectApprovalMessage(
        context: Context,
        worker: WorkerProfile,
        booking: BookingRequest,
        customerName: String
    ): String {
        val channel = worker.approvalChannel.trim()
        return when {
            channel.equals("SMS", ignoreCase = true) -> {
                if (sendBookingSms(context, worker, booking, customerName)) {
                    "SMS opened with direct approval message for ${worker.name}!"
                } else if (sendBookingWhatsAppApproval(context, worker, booking, customerName)) {
                    "WhatsApp opened with direct approval message for ${worker.name}!"
                } else {
                    "Could not open SMS or WhatsApp. Tap below to retry."
                }
            }
            channel.equals("Call", ignoreCase = true) -> {
                val phone = cleanDialablePhone(worker.phone)
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                if (phone.length >= 7 && runCatching { context.startActivity(dialIntent) }.isSuccess) {
                    "Dialer opened to request approval from ${worker.name}!"
                } else if (sendBookingSms(context, worker, booking, customerName)) {
                    "SMS opened with direct approval message for ${worker.name}!"
                } else {
                    "Could not open dialer. Tap WhatsApp or SMS below."
                }
            }
            else -> {
                if (sendBookingWhatsAppApproval(context, worker, booking, customerName)) {
                    "WhatsApp opened with direct approval message for ${worker.name}!"
                } else if (sendBookingSms(context, worker, booking, customerName)) {
                    "WhatsApp unavailable — SMS opened with approval message for ${worker.name}!"
                } else {
                    "No messaging app available. Please call ${worker.phone}."
                }
            }
        }
    }

    fun sendRepairAlertToOwnerWhatsApp(
        context: Context,
        ownerPhone: String = "+919622470351",
        booking: BookingRequest,
        customerName: String
    ): Boolean {
        val msg = buildBookingSmsMessage(booking, customerName, "DOH MAZOOR Team")
        return sendWhatsAppApprovalMessage(context, ownerPhone, msg) || run {
            val cleanPhone = cleanDialablePhone(ownerPhone)
            if (cleanPhone.length < 7) false
            else runCatching { context.startActivity(buildSmsIntent(cleanPhone, msg)) }.isSuccess
        }
    }
}
