package com.dohmazoor.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.model.BookingRequest
import com.dohmazoor.app.model.WorkerProfile
import com.dohmazoor.app.ui.components.WorkerAvatar

@Composable
fun SavedScreen(
    workers: List<WorkerProfile>,
    savedIds: Set<String>,
    bookings: List<BookingRequest>,
    currentUserId: String? = null,
    onOpenWorker: (WorkerProfile) -> Unit,
    onDeleteWorker: (String) -> Unit,
    onUpdateBookingStatus: (String, String) -> Unit = { _, _ -> },
    onSendSms: (BookingRequest) -> Unit = {}
) {
    val created = workers.filter { it.createdByUser }
    val saved = workers.filter { it.id in savedIds }
    val incomingRequests = bookings.filter {
        currentUserId != null && it.workerOwnerId == currentUserId && it.status == "Requested"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Saved, Bookings & Alerts", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Manage your worker profiles, live booking alerts & SMS notifications.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (incomingRequests.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x1F10B981),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔔 ${incomingRequests.size} new booking request(s) for your profile! Confirm below or send an SMS reply.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF047857),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Text(
                "PROFILES YOU CREATED (${created.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (created.isEmpty()) {
            item {
                Text(
                    "No profiles created yet. Use the Create tab (Google Sign-In required) to help a local worker get online!",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(created, key = { "created_${it.id}" }) { worker ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWorker(worker) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WorkerAvatar(worker = worker, size = 40.dp, cornerRadius = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(worker.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${worker.tradeLabel()} · ${worker.city} · ₹${worker.rate}/${worker.trade.unit}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onDeleteWorker(worker.id) }) {
                            Text("Delete", color = Color(0xFFE11D48), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "BOOKING REQUESTS (${bookings.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (bookings.isEmpty()) {
            item {
                Text(
                    "No booking requests yet.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(bookings, key = { it.id }) { booking ->
                val isWorkerOwner = currentUserId != null && booking.workerOwnerId == currentUserId
                val isCustomer = currentUserId != null && booking.customerId == currentUserId
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${booking.trade.emoji} ${booking.workerName} · ${booking.tradeLabel()}" +
                                    if (isWorkerOwner) " (Incoming)" else "",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = booking.status,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (booking.status) {
                                    "Cancelled" -> Color(0xFFE11D48)
                                    "Completed" -> Color(0xFF2563EB)
                                    else -> Color(0xFF059669)
                                }
                            )
                        }
                        Text(booking.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val feePaid = booking.feeStatus.contains("Paid", ignoreCase = true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Agreed ₹${booking.budget} · ${booking.createdAt}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "₹${booking.platformFeeInr} Fee: ${booking.feeStatus}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (feePaid) Color(0xFF059669) else Color(0xFFD97706)
                            )
                        }
                        if (booking.upiTxnRef.isNotBlank()) {
                            Text(
                                "UPI Ref: ${booking.upiTxnRef}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isWorkerOwner && booking.status == "Requested") {
                                Button(
                                    onClick = { onUpdateBookingStatus(booking.id, "Confirmed") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                                ) {
                                    Text("Confirm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (isWorkerOwner && booking.status == "Confirmed") {
                                val feeSettledOrClaimed = booking.feeStatus in setOf("Payment Claimed", "Paid ₹2")
                                Button(
                                    onClick = { onUpdateBookingStatus(booking.id, "Completed") },
                                    enabled = feeSettledOrClaimed,
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (feeSettledOrClaimed) "Mark Done" else "Awaiting ₹2 Fee",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if ((isCustomer || isWorkerOwner) && booking.status in setOf("Requested", "Confirmed")) {
                                OutlinedButton(
                                    onClick = { onUpdateBookingStatus(booking.id, "Cancelled") },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Cancel", fontSize = 11.sp, color = Color(0xFFE11D48))
                                }
                            }
                            OutlinedButton(
                                onClick = { onSendSms(booking) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("📩 Send SMS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "BOOKMARKED WORKERS (${saved.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (saved.isEmpty()) {
            item {
                Text(
                    "No saved profiles yet. Tap the heart icon on any worker to keep them handy.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(saved, key = { "saved_${it.id}" }) { worker ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWorker(worker) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WorkerAvatar(worker = worker, size = 40.dp, cornerRadius = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(worker.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${worker.tradeLabel()} · ${worker.city} · ★ ${"%.1f".format(worker.rating)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("₹${worker.rate}", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
