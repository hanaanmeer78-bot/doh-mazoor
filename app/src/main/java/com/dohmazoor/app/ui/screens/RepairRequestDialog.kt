package com.dohmazoor.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import com.dohmazoor.app.notifications.SmsNotificationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepairRequestDialog(
    workers: List<WorkerProfile>,
    customerName: String,
    isSignedIn: Boolean,
    onRequireSignIn: () -> Unit,
    onDismiss: () -> Unit,
    onSubmitBooking: (BookingRequest) -> Unit
) {
    val context = LocalContext.current
    val playClick = LocalPlayClick.current

    var repairCategory by remember { mutableStateOf(KaushalIqEngine.allRepairCategories.first()) }
    var urgency by remember { mutableStateOf("Same Day") }
    var preferredTime by remember { mutableStateOf("Today") }
    var issueNote by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("500") }
    var payFullBooking by remember { mutableStateOf(true) }
    var selectedWorkerId by remember {
        mutableStateOf(workers.firstOrNull { it.acceptsRepair }?.id ?: workers.firstOrNull()?.id ?: "")
    }
    var pendingBookingId by remember { mutableStateOf("") }
    var completedBooking by remember { mutableStateOf<BookingRequest?>(null) }
    var statusText by remember { mutableStateOf("") }

    val matchingWorkers = remember(workers, repairCategory) {
        val catLower = repairCategory.lowercase()
        workers.sortedByDescending { w ->
            var s = 0
            if (w.acceptsRepair) s += 4
            if (w.repairTypes.any { it.lowercase().contains(catLower.substringBefore(" ")) }) s += 3
            if (w.bio.lowercase().contains(catLower.substringBefore(" "))) s += 1
            if (w.availableNow) s += 2
            s
        }
    }
    val chosenWorker = matchingWorkers.firstOrNull { it.id == selectedWorkerId }
    val bookingAmount = amountText.toIntOrNull()?.coerceAtLeast(1) ?: 500
    val payAmount = if (payFullBooking) bookingAmount else UpiPaymentHelper.PLATFORM_FEE_INR

    fun inferredTrade(category: String): Trade = when {
        category.contains("Shawl", true) || category.contains("Carpet", true) || category.contains("Garment", true) -> Trade.TAILOR
        category.contains("Electrical", true) || category.contains("Appliance", true) -> Trade.ELECTRICIAN
        category.contains("Plumbing", true) || category.contains("Geyser", true) -> Trade.PLUMBER
        category.contains("Furniture", true) || category.contains("Wood", true) -> Trade.CARPENTER
        category.contains("Wall", true) || category.contains("Tile", true) -> Trade.MASON
        category.contains("Paint", true) || category.contains("Seepage", true) -> Trade.PAINTER
        else -> Trade.MECHANIC
    }

    fun buildRepairBooking(id: String, feeStatus: String, txnRef: String): BookingRequest {
        val trade = chosenWorker?.trade ?: inferredTrade(repairCategory)
        return BookingRequest(
            id = id,
            workerId = chosenWorker?.id ?: "repair_dispatch",
            workerName = chosenWorker?.name ?: "DOH MAZOOR Repair Team",
            trade = trade,
            customTrade = chosenWorker?.customTrade.orEmpty(),
            note = issueNote.trim().ifEmpty { "$repairCategory request" },
            budget = bookingAmount,
            status = "Requested",
            createdAt = "Just now",
            platformFeeInr = UpiPaymentHelper.PLATFORM_FEE_INR,
            feeStatus = feeStatus,
            upiTxnRef = txnRef,
            workerOwnerId = chosenWorker?.ownerId.orEmpty(),
            bookingType = if (urgency == "Urgent / Emergency") "Emergency Repair" else "Repair",
            repairCategory = repairCategory,
            urgency = urgency,
            preferredDateTime = preferredTime,
            serviceAddress = address.trim(),
            customerPhone = customerPhone.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.trim(),
            paymentMode = if (payFullBooking) "Booking Amount" else "Platform Fee ₹2",
            paymentAmountInr = payAmount,
            approvalStatus = "Pending Approval"
        )
    }

    fun dispatchApproval(booking: BookingRequest): String {
        return if (chosenWorker != null) {
            SmsNotificationHelper.sendDirectApprovalMessage(
                context = context,
                worker = chosenWorker,
                booking = booking,
                customerName = customerName
            )
        } else {
            val ok = SmsNotificationHelper.sendRepairAlertToOwnerWhatsApp(
                context = context,
                booking = booking,
                customerName = customerName
            )
            if (ok) "Repair request sent directly to DOH MAZOOR team (+919622470351)!"
            else "Saved! Tap WhatsApp/SMS below to alert DOH MAZOOR team."
        }
    }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val raw = result.data?.getStringExtra("response")
        val parsed = UpiPaymentHelper.parseUpiResponse(raw)
        val bookingId = pendingBookingId.ifBlank { "DMR${System.currentTimeMillis()}" }
        val feeStatus = if (parsed.isSuccess && parsed.txnRef.isNotBlank()) "Payment Claimed" else "Fee Pending"
        val booking = buildRepairBooking(bookingId, feeStatus, parsed.txnRef)
        if (chosenWorker != null && isSignedIn) {
            onSubmitBooking(booking)
        } else {
            onSubmitBooking(booking)
        }
        completedBooking = booking
        statusText = dispatchApproval(booking)
    }

    fun startUpi(preferGpay: Boolean) {
        playClick()
        val id = "DMR${System.currentTimeMillis()}"
        pendingBookingId = id
        val intent = UpiPaymentHelper.buildUpiIntent(
            context = context,
            agreedJobAmount = bookingAmount,
            workerName = chosenWorker?.name ?: "Repair Team",
            bookingId = id,
            preferGpay = preferGpay,
            amountInr = payAmount,
            bookingType = if (urgency == "Urgent / Emergency") "Emergency Repair" else "Repair"
        )
        val started = runCatching { upiLauncher.launch(intent) }.isSuccess
        if (!started) {
            statusText = "No UPI app found. Tap 'Send Repair Approval Request' below to dispatch directly."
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
                        text = "🔧 Repair Booking Request",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color(0xFFB45309)
                    )
                    TextButton(onClick = { playClick(); onDismiss() }) {
                        Text("Close")
                    }
                }

                if (!isSignedIn) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Sign in with Google to save repair bookings & sync live approval updates.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(
                                onClick = { playClick(); onDismiss(); onRequireSignIn() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Sign In with Google", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                completedBooking?.let { booked ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x1F10B981),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "✔ Repair Request Sent (${booked.id})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF047857)
                            )
                            Text(
                                text = "${booked.repairCategory} · ${booked.urgency} · Payment ₹${booked.paymentAmountInr} to ${UpiPaymentHelper.OWNER_UPI_ID} (${booked.feeStatus})",
                                fontSize = 11.sp,
                                color = Color(0xFF065F46)
                            )
                            if (statusText.isNotBlank()) {
                                Text(statusText, fontSize = 11.sp, color = Color(0xFF047857))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        playClick()
                                        statusText = dispatchApproval(booked)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                                ) {
                                    Text("Resend Direct Msg", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { playClick(); onDismiss() }, shape = RoundedCornerShape(10.dp)) {
                                    Text("Done", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    return@Column
                }

                Text("What needs repair?", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KaushalIqEngine.allRepairCategories.forEach { cat ->
                        FilterChip(
                            selected = repairCategory == cat,
                            onClick = { playClick(); repairCategory = cat },
                            label = { Text(cat, fontSize = 10.sp) }
                        )
                    }
                }

                Text("Urgency", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KaushalIqEngine.bookingUrgencyOptions.forEach { u ->
                        FilterChip(
                            selected = urgency == u,
                            onClick = { playClick(); urgency = u },
                            label = { Text(u, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Assign to Artisan (Approval msg goes to them)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (matchingWorkers.isEmpty()) {
                    Text(
                        "No live artisans listed yet — request will go straight to DOH MAZOOR Repair Dispatch (+919622470351).",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        matchingWorkers.take(5).forEach { w ->
                            FilterChip(
                                selected = selectedWorkerId == w.id,
                                onClick = {
                                    playClick()
                                    selectedWorkerId = w.id
                                    amountText = w.rate.toString()
                                },
                                label = { Text("${w.trade.emoji} ${w.name}", fontSize = 11.sp) }
                            )
                        }
                        FilterChip(
                            selected = selectedWorkerId.isBlank(),
                            onClick = { playClick(); selectedWorkerId = "" },
                            label = { Text("Dispatch to Team", fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = issueNote,
                    onValueChange = { issueNote = it },
                    label = { Text("Describe the repair issue *") },
                    placeholder = { Text("e.g. Pashmina shawl tear near border / MCB tripping / pipe leak", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Text("Preferred Visit Time", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Today", "Tomorrow AM", "Tomorrow PM", "This Weekend").forEach { slot ->
                        FilterChip(
                            selected = preferredTime == slot,
                            onClick = { playClick(); preferredTime = slot },
                            label = { Text(slot, fontSize = 10.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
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
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Repair Booking Amount (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = payFullBooking,
                        onClick = { playClick(); payFullBooking = true },
                        label = { Text("Pay Booking ₹$bookingAmount", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = !payFullBooking,
                        onClick = { playClick(); payFullBooking = false },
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
                            text = "💰 ₹$payAmount goes to DOH MAZOOR (${UpiPaymentHelper.OWNER_UPI_ID}).",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF3730A3)
                        )
                        Text(
                            text = if (chosenWorker != null) {
                                "📩 Direct approval msg goes to ${chosenWorker.name} (${chosenWorker.approvalChannel})."
                            } else {
                                "📩 Direct repair alert goes to DOH MAZOOR team (+919622470351)."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF3730A3)
                        )
                    }
                }

                Text(
                    text = "Opens GPay / UPI for your PIN approval.",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (isSignedIn) startUpi(preferGpay = true) else { onDismiss(); onRequireSignIn() }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8))
                    ) {
                        Text("Pay ₹$payAmount GPay", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            if (isSignedIn) startUpi(preferGpay = false) else { onDismiss(); onRequireSignIn() }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Other UPI", fontSize = 11.sp)
                    }
                }

                TextButton(
                    onClick = {
                        playClick()
                        if (!isSignedIn) {
                            onDismiss()
                            onRequireSignIn()
                            return@TextButton
                        }
                        val booking = buildRepairBooking(
                            id = "DMR${System.currentTimeMillis()}",
                            feeStatus = "Fee Pending",
                            txnRef = ""
                        )
                        onSubmitBooking(booking)
                        completedBooking = booking
                        statusText = dispatchApproval(booking)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Repair Approval Request Now (Pay Later)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                if (statusText.isNotBlank()) {
                    Text(statusText, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
