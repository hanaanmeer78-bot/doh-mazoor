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

    fun buildBookingSmsMessage(
        booking: BookingRequest,
        customerName: String,
        workerName: String = booking.workerName
    ): String {
        val safeCustomer = customerName.trim().ifBlank { "A DOH MAZOOR user" }
        val roleName = booking.tradeLabel()
        val safeNote = booking.note.trim().ifBlank { "$roleName service requested" }
        return buildString {
            append("DOH MAZOOR Booking Alert!\n")
            append("Hi $workerName, $safeCustomer booked your $roleName profile.\n")
            append("Job: $safeNote\n")
            append("Agreed Amount: Rs.${booking.budget}\n")
            append("Booking ID: ${booking.id}\n")
            append("Fee Status: ${booking.feeStatus}\n")
            append("Please reply or open DOH MAZOOR app to confirm.")
        }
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
}
