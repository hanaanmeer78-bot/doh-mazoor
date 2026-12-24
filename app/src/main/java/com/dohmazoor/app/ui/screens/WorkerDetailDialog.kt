package com.dohmazoor.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.dohmazoor.app.intelligence.KaushalIqEngine
import com.dohmazoor.app.intelligence.UpiPaymentHelper
import com.dohmazoor.app.media.LocalPlayClick
import com.dohmazoor.app.model.BookingRequest
import com.dohmazoor.app.model.Review
import com.dohmazoor.app.model.WorkerProfile
import com.dohmazoor.app.notifications.SmsNotificationHelper
import com.dohmazoor.app.ui.components.DigitalWorkerIdCard
import com.dohmazoor.app.ui.components.IqScoreRing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkerDetailDialog(
    worker: WorkerProfile,
    reviewerName: String = "Community Member",
    isSignedIn: Boolean = false,
    onRequireSignIn: () -> Unit = {},
    onDismiss: () -> Unit,
    onBook: (BookingRequest) -> Unit,
    onAddReview: (Review) -> Unit
) {
    val context = LocalContext.current
    val playClick = LocalPlayClick.current
    val iq = KaushalIqEngine.computeProfileIq(worker)
    val rateAssess = KaushalIqEngine.assessRate(worker.trade, worker.yearsExp, worker.rate)

    var showBookForm by remember { mutableStateOf(false) }
    var bookNote by remember { mutableStateOf("") }
    var agreedAmountText by remember { mutableStateOf(worker.rate.toString()) }
    var paymentMessage by remember { mutableStateOf("") }
    var pendingBookingId by remember { mutableStateOf("") }
    var completedBooking by remember { mutableStateOf<BookingRequest?>(null) }
    var smsStatus by remember { mutableStateOf("") }
    var reviewText by remember { mutableStateOf("") }

    val agreedAmount = agreedAmountText.toIntOrNull()?.coerceAtLeast(1) ?: worker.rate

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val raw = result.data?.getStringExtra("response")
        val parsed = UpiPaymentHelper.parseUpiResponse(raw)
        val bookingId = pendingBookingId.ifBlank { "DM_${System.currentTimeMillis()}" }
        val feeLabel = if (parsed.isSuccess) "Paid ₹${UpiPaymentHelper.PLATFORM_FEE_INR}" else "Fee Pending"
        val statusLabel = if (parsed.isSuccess) "Confirmed" else "Requested"

        val booking = BookingRequest(
            id = bookingId,
            workerId = worker.id,
            workerName = worker.name,
            trade = worker.trade,
            customTrade = worker.customTrade,
            note = bookNote.trim().ifEmpty { "${worker.tradeLabel()} service requested" },
            budget = agreedAmount,
            status = statusLabel,
            createdAt = "Just now",
            platformFeeInr = UpiPaymentHelper.PLATFORM_FEE_INR,
            feeStatus = feeLabel,
            upiTxnRef = parsed.txnRef,
            workerOwnerId = worker.ownerId
        )
        onBook(booking)
        completedBooking = booking
        showBookForm = false
        smsStatus = ""
    }

    fun launchUpiFee(preferGpay: Boolean) {
        playClick()
        val id = "DM${System.currentTimeMillis()}"
        pendingBookingId = id
        val intent = UpiPaymentHelper.buildUpiIntent(
            context = context,
            agreedJobAmount = agreedAmount,
            workerName = worker.name,
            bookingId = id,
            preferGpay = preferGpay
        )
        val started = runCatching { upiLauncher.launch(intent) }.isSuccess
        if (!started) {
            paymentMessage = "No UPI app found on this device. You can still save the request below."
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Worker Digital ID",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                DigitalWorkerIdCard(worker = worker, iqScore = iq.score)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            playClick()
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${worker.phone}"))
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Text("Call", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            playClick()
                            com.dohmazoor.app.share.AppShareHelper.shareOnWhatsApp(
                                context = context,
                                message = KaushalIqEngine.formatShareCard(worker),
                                fallbackChooserTitle = "Share Worker ID"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("WhatsApp", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            playClick()
                            if (isSignedIn) {
                                showBookForm = !showBookForm
                            } else {
                                onRequireSignIn()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isSignedIn) "Book" else "Sign In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                completedBooking?.let { booked ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x1F10B981),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "✔ Booking Saved (${booked.id})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF047857)
                            )
                            Text(
                                text = "${worker.name} gets a live in-app alert when signed in. Tap below to send an instant SMS notification to ${worker.phone} from your SIM.",
                                fontSize = 11.sp,
                                color = Color(0xFF065F46)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        playClick()
                                        val ok = SmsNotificationHelper.sendBookingSms(
                                            context = context,
                                            worker = worker,
                                            booking = booked,
                                            customerName = reviewerName
                                        )
                                        smsStatus = if (ok) {
                                            "SMS app opened with booking alert pre-filled!"
                                        } else {
                                            "No SMS app available or invalid worker phone."
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                                ) {
                                    Text("📩 Send SMS Notification", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { playClick(); onDismiss() },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Done", fontSize = 12.sp)
                                }
                            }
                            if (smsStatus.isNotBlank()) {
                                Text(smsStatus, fontSize = 11.sp, color = Color(0xFF047857), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (showBookForm && isSignedIn) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Agree Job Amount & Pay ₹${UpiPaymentHelper.PLATFORM_FEE_INR} Fee",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            OutlinedTextField(
                                value = bookNote,
                                onValueChange = { bookNote = it },
                                label = { Text("Describe the job") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = agreedAmountText,
                                onValueChange = { agreedAmountText = it.filter(Char::isDigit) },
                                label = { Text("Decided Amount for Worker (₹)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Text(
                                text = "Worker gets ₹$agreedAmount directly · DOH MAZOOR platform fee: ₹${UpiPaymentHelper.PLATFORM_FEE_INR} to ${UpiPaymentHelper.OWNER_UPI_ID}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Opens GPay / UPI for your PIN approval (UPI never auto-debits silently).",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { launchUpiFee(preferGpay = true) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8))
                                ) {
                                    Text("Pay ₹2 GPay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { launchUpiFee(preferGpay = false) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Other UPI", fontSize = 12.sp)
                                }
                            }
                            if (paymentMessage.isNotBlank()) {
                                Text(paymentMessage, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            }
                            TextButton(
                                onClick = {
                                    playClick()
                                    val booking = BookingRequest(
                                        id = "DM${System.currentTimeMillis()}",
                                        workerId = worker.id,
                                        workerName = worker.name,
                                        trade = worker.trade,
                                        customTrade = worker.customTrade,
                                        note = bookNote.trim().ifEmpty { "${worker.tradeLabel()} service requested" },
                                        budget = agreedAmount,
                                        status = "Requested",
                                        createdAt = "Just now",
                                        platformFeeInr = UpiPaymentHelper.PLATFORM_FEE_INR,
                                        feeStatus = "Fee Pending",
                                        workerOwnerId = worker.ownerId
                                    )
                                    onBook(booking)
                                    completedBooking = booking
                                    showBookForm = false
                                    smsStatus = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Request & Send SMS Alert", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Text(worker.bio, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    worker.skills.forEach { skill ->
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = skill,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "● ${rateAssess.label}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (rateAssess.isFair) Color(0xFF059669) else Color(0xFFD97706)
                        )
                        Text(
                            text = "Benchmark ₹${rateAssess.benchmark.min}–₹${rateAssess.benchmark.max}/${worker.trade.unit}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Languages: ${worker.languages.joinToString(", ")}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IqScoreRing(score = iq.score, size = 42.dp)
                }

                HorizontalDivider()

                Text("Community Reviews (${worker.reviews.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                worker.reviews.forEach { r ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(r.author, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text("★".repeat(r.stars), color = Color(0xFFF59E0B), fontSize = 12.sp)
                            }
                            Text(r.text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                if (isSignedIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = reviewText,
                            onValueChange = { reviewText = it },
                            placeholder = { Text("Add a review...", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = {
                            playClick()
                            if (reviewText.isNotBlank()) {
                                onAddReview(Review(reviewerName, 5, reviewText.trim()))
                                reviewText = ""
                            }
                        }) {
                            Text("Post", fontSize = 12.sp)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { playClick(); onRequireSignIn() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Sign in with Google to book or post a review", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
