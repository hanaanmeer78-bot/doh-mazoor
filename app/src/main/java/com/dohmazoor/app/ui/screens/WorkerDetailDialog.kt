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
    var bookingType by remember { mutableStateOf(if (worker.acceptsRepair) "Repair" else "Service") }
    var repairCategory by remember {
        mutableStateOf(
            worker.repairTypes.firstOrNull()
                ?: KaushalIqEngine.repairTypeOptions(worker.trade).firstOrNull()
                ?: ""
        )
    }
    var urgency by remember { mutableStateOf("Normal") }
    var preferredDateTime by remember { mutableStateOf("Today") }
    var serviceAddress by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var bookNote by remember { mutableStateOf("") }
    var agreedAmountText by remember { mutableStateOf(worker.rate.toString()) }
    var payFullBookingAmount by remember { mutableStateOf(true) }
    var paymentMessage by remember { mutableStateOf("") }
    var pendingBookingId by remember { mutableStateOf("") }
    var completedBooking by remember { mutableStateOf<BookingRequest?>(null) }
    var approvalDispatchStatus by remember { mutableStateOf("") }
    var smsStatus by remember { mutableStateOf("") }
    var reviewText by remember { mutableStateOf("") }

    val agreedAmount = agreedAmountText.toIntOrNull()?.coerceAtLeast(1) ?: worker.rate
    val payAmountInr = if (payFullBookingAmount) agreedAmount else UpiPaymentHelper.PLATFORM_FEE_INR
    val paymentModeLabel = if (payFullBookingAmount) "Booking Amount" else "Platform Fee ₹2"
    val directApprovalTarget = worker.whatsappPhone.ifBlank { worker.phone }
    val isRepairMode = bookingType.contains("Repair", ignoreCase = true)

    fun buildBookingDraft(
        id: String,
        feeStatus: String,
        txnRef: String
    ): BookingRequest = BookingRequest(
        id = id,
        workerId = worker.id,
        workerName = worker.name,
        trade = worker.trade,
        customTrade = worker.customTrade,
        note = bookNote.trim().ifEmpty {
            if (isRepairMode) {
                "${repairCategory.ifBlank { worker.tradeLabel() }} repair requested"
            } else {
                "${worker.tradeLabel()} service requested"
            }
        },
        budget = agreedAmount,
        status = "Requested",
        createdAt = "Just now",
        platformFeeInr = UpiPaymentHelper.PLATFORM_FEE_INR,
        feeStatus = feeStatus,
        upiTxnRef = txnRef,
        workerOwnerId = worker.ownerId,
        bookingType = bookingType,
        repairCategory = if (isRepairMode) repairCategory else "",
        urgency = if (bookingType == "Emergency Repair") "Urgent / Emergency" else urgency,
        preferredDateTime = preferredDateTime.trim(),
        serviceAddress = serviceAddress.trim(),
        customerPhone = customerPhone.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.trim(),
        paymentMode = paymentModeLabel,
        paymentAmountInr = payAmountInr,
        approvalStatus = "Pending Approval"
    )

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val raw = result.data?.getStringExtra("response")
        val parsed = UpiPaymentHelper.parseUpiResponse(raw)
        val bookingId = pendingBookingId.ifBlank { "DM_${System.currentTimeMillis()}" }
        val feeLabel = if (parsed.isSuccess && parsed.txnRef.isNotBlank()) "Payment Claimed" else "Fee Pending"

        val booking = buildBookingDraft(
            id = bookingId,
            feeStatus = feeLabel,
            txnRef = parsed.txnRef
        )
        onBook(booking)
        completedBooking = booking
        showBookForm = false
        smsStatus = ""
        approvalDispatchStatus = SmsNotificationHelper.sendDirectApprovalMessage(
            context = context,
            worker = worker,
            booking = booking,
            customerName = reviewerName
        )
    }

    fun launchUpiPayment(preferGpay: Boolean) {
        playClick()
        val id = "DM${System.currentTimeMillis()}"
        pendingBookingId = id
        val intent = UpiPaymentHelper.buildUpiIntent(
            context = context,
            agreedJobAmount = agreedAmount,
            workerName = worker.name,
            bookingId = id,
            preferGpay = preferGpay,
            amountInr = payAmountInr,
            bookingType = bookingType
        )
        val started = runCatching { upiLauncher.launch(intent) }.isSuccess
        if (!started) {
            paymentMessage = "No UPI app found on this device. You can still send the approval request below."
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
                        "Artisan Digital ID",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                DigitalWorkerIdCard(worker = worker, iqScore = iq.score)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                        Text("Share", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            playClick()
                            if (isSignedIn) {
                                bookingType = "Service"
                                showBookForm = !showBookForm
                            } else {
                                onRequireSignIn()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isSignedIn) "Book" else "Sign In", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            playClick()
                            if (isSignedIn) {
                                bookingType = "Repair"
                                showBookForm = true
                            } else {
                                onRequireSignIn()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Repair", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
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
                                text = "✔ ${booked.bookingType} Saved (${booked.id})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF047857)
                            )
                            Text(
                                text = "Payment to DOH MAZOOR (${UpiPaymentHelper.OWNER_UPI_ID}): ₹${booked.paymentAmountInr} · ${booked.feeStatus}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF065F46)
                            )
                            if (approvalDispatchStatus.isNotBlank()) {
                                Text(
                                    text = "📨 $approvalDispatchStatus",
                                    fontSize = 11.sp,
                                    color = Color(0xFF047857)
                                )
                            } else {
                                Text(
                                    text = "Send the direct approval message to ${worker.name} ($directApprovalTarget) so they can approve your request.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF065F46)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        playClick()
                                        val ok = SmsNotificationHelper.sendBookingWhatsAppApproval(
                                            context = context,
                                            worker = worker,
                                            booking = booked,
                                            customerName = reviewerName
                                        )
                                        smsStatus = if (ok) {
                                            "WhatsApp opened with direct approval message!"
                                        } else {
                                            "WhatsApp unavailable — try SMS below."
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                                ) {
                                    Text("💬 WhatsApp Approval", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        playClick()
                                        val ok = SmsNotificationHelper.sendBookingSms(
                                            context = context,
                                            worker = worker,
                                            booking = booked,
                                            customerName = reviewerName
                                        )
                                        smsStatus = if (ok) {
                                            "SMS app opened with approval alert pre-filled!"
                                        } else {
                                            "No SMS app available or invalid worker phone."
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("📩 SMS", fontSize = 11.sp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { playClick(); onDismiss() }) {
                                    Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                text = if (isRepairMode) "🔧 Repair Booking Request" else "Book Artisan & Pay Owner",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isRepairMode) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurface
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                KaushalIqEngine.bookingTypeOptions.forEach { t ->
                                    androidx.compose.material3.FilterChip(
                                        selected = bookingType == t,
                                        onClick = {
                                            playClick()
                                            bookingType = t
                                            if (t == "Emergency Repair") urgency = "Urgent / Emergency"
                                        },
                                        label = {
                                            Text(
                                                when (t) {
                                                    "Repair" -> "🔧 Repair"
                                                    "Emergency Repair" -> "🚨 Urgent Repair"
                                                    "Custom Order" -> "✨ Custom"
                                                    else -> "Service"
                                                },
                                                fontSize = 11.sp
                                            )
                                        }
                                    )
                                }
                            }

                            if (isRepairMode) {
                                Text("Repair Category", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    (worker.repairTypes + KaushalIqEngine.repairTypeOptions(worker.trade) + KaushalIqEngine.allRepairCategories)
                                        .distinct()
                                        .take(6)
                                        .forEach { cat ->
                                            androidx.compose.material3.FilterChip(
                                                selected = repairCategory == cat,
                                                onClick = { playClick(); repairCategory = cat },
                                                label = { Text(cat, fontSize = 10.sp) }
                                            )
                                        }
                                }
                                Text("Urgency", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    KaushalIqEngine.bookingUrgencyOptions.forEach { u ->
                                        androidx.compose.material3.FilterChip(
                                            selected = urgency == u,
                                            onClick = { playClick(); urgency = u },
                                            label = { Text(u, fontSize = 10.sp) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = bookNote,
                                onValueChange = { bookNote = it },
                                label = { Text(if (isRepairMode) "Describe what needs repair *" else "Describe the job *") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Text("Preferred Time", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Today", "Tomorrow AM", "Tomorrow PM", "This Weekend").forEach { slot ->
                                    androidx.compose.material3.FilterChip(
                                        selected = preferredDateTime == slot,
                                        onClick = { playClick(); preferredDateTime = slot },
                                        label = { Text(slot, fontSize = 10.sp) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = serviceAddress,
                                    onValueChange = { serviceAddress = it },
                                    label = { Text("Address / Area") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = customerPhone,
                                    onValueChange = { customerPhone = it },
                                    label = { Text("Your Phone") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                                )
                            }
                            OutlinedTextField(
                                value = agreedAmountText,
                                onValueChange = { agreedAmountText = it.filter(Char::isDigit) },
                                label = { Text("Booking Amount (₹)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                androidx.compose.material3.FilterChip(
                                    selected = payFullBookingAmount,
                                    onClick = { playClick(); payFullBookingAmount = true },
                                    label = { Text("Pay Booking ₹$agreedAmount", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                )
                                androidx.compose.material3.FilterChip(
                                    selected = !payFullBookingAmount,
                                    onClick = { playClick(); payFullBookingAmount = false },
                                    label = { Text("Pay ₹${UpiPaymentHelper.PLATFORM_FEE_INR} Token Fee", fontSize = 11.sp) }
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x1A4F46E5),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "💰 Booking amount ₹$payAmountInr goes to DOH MAZOOR (${UpiPaymentHelper.OWNER_UPI_ID}).",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF3730A3)
                                    )
                                    Text(
                                        text = "📩 Direct approval message goes straight to ${worker.name} via ${worker.approvalChannel} ($directApprovalTarget).",
                                        fontSize = 11.sp,
                                        color = Color(0xFF3730A3)
                                    )
                                }
                            }
                            Text(
                                text = "Opens GPay / UPI for your PIN approval (UPI never auto-debits silently).",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { launchUpiPayment(preferGpay = true) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8))
                                ) {
                                    Text("Pay ₹$payAmountInr GPay", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { launchUpiPayment(preferGpay = false) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Other UPI", fontSize = 11.sp)
                                }
                            }
                            if (paymentMessage.isNotBlank()) {
                                Text(paymentMessage, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            }
                            TextButton(
                                onClick = {
                                    playClick()
                                    val booking = buildBookingDraft(
                                        id = "DM${System.currentTimeMillis()}",
                                        feeStatus = "Fee Pending",
                                        txnRef = ""
                                    )
                                    onBook(booking)
                                    completedBooking = booking
                                    showBookForm = false
                                    smsStatus = ""
                                    approvalDispatchStatus = SmsNotificationHelper.sendDirectApprovalMessage(
                                        context = context,
                                        worker = worker,
                                        booking = booking,
                                        customerName = reviewerName
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Send Direct Approval Request Now (Pay Later)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Extended Artisan Profile Badges & Details
                val infoChips = buildList {
                    if (worker.craftCategory.isNotBlank()) add("🎨 ${worker.craftCategory}")
                    if (worker.acceptsRepair) add("🔧 Accepts Repairs")
                    if (worker.ownTools) add("🧰 Own Tools")
                    if (worker.offersWarranty) add("🛡️ Warranty")
                    if (worker.freeEstimate) add("🆓 Free Estimate")
                    add("💬 Approval: ${worker.approvalChannel}")
                }
                if (infoChips.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        infoChips.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (badge.startsWith("🔧")) Color(0x26F59E0B) else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = badge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (badge.startsWith("🔧")) Color(0xFFB45309) else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Text(worker.bio, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (worker.acceptsRepair && worker.repairTypes.isNotEmpty()) {
                    Text("Repairs Handled:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = Color(0xFFB45309))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        worker.repairTypes.forEach { rep ->
                            Surface(shape = RoundedCornerShape(99.dp), color = Color(0x1AF59E0B)) {
                                Text(rep, fontSize = 10.sp, color = Color(0xFFB45309), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                }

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
                        if (worker.area.isNotBlank() && worker.area != "Local Area") {
                            Text(
                                text = "Area: ${worker.area}, ${worker.city}" +
                                    if (worker.serviceRadius.isNotBlank()) " · ${worker.serviceRadius}" else "",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (worker.workingHours.isNotBlank() || worker.workingDays.isNotEmpty()) {
                            Text(
                                text = "Hours: ${listOf(worker.workingDays.joinToString(", "), worker.workingHours).filter { it.isNotBlank() }.joinToString(" · ")}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (worker.serviceModes.isNotEmpty()) {
                            Text(
                                text = "Modes: ${worker.serviceModes.joinToString(", ")}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
