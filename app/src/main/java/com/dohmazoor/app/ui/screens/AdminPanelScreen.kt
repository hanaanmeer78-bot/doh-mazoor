package com.dohmazoor.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dohmazoor.app.auth.AdminConfig
import com.dohmazoor.app.intelligence.UpiPaymentHelper
import com.dohmazoor.app.model.AdminReviewItem
import com.dohmazoor.app.model.BookingRequest
import com.dohmazoor.app.model.UserAccountSummary
import com.dohmazoor.app.model.WorkerProfile

private val Emerald = Color(0xFF059669)
private val Amber = Color(0xFFD97706)
private val Rose = Color(0xFFE11D48)
private val Indigo = Color(0xFF4F46E5)

@Composable
fun AdminPanelDialog(
    ownerUid: String,
    ownerEmail: String,
    workers: List<WorkerProfile>,
    bookings: List<BookingRequest>,
    users: List<UserAccountSummary>,
    moderatedReviews: List<AdminReviewItem>,
    onDismiss: () -> Unit,
    onToggleWorkerVerified: (workerId: String, verified: Boolean) -> Unit,
    onToggleWorkerAvailability: (workerId: String, available: Boolean) -> Unit,
    onUpdateWorkerRate: (workerId: String, newRate: Int) -> Unit,
    onDeleteWorker: (workerId: String) -> Unit,
    onObserveWorkerReviews: (workerId: String?) -> Unit,
    onDeleteReview: (workerId: String, reviewId: String) -> Unit,
    onUpdateBookingFeeStatus: (bookingId: String, newFeeStatus: String) -> Unit,
    onUpdateBookingStatus: (bookingId: String, newStatus: String) -> Unit,
    onDeleteBooking: (bookingId: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var workerQuery by remember { mutableStateOf("") }
    var feeFilter by remember { mutableStateOf("All") }

    var pendingDeleteWorker by remember { mutableStateOf<WorkerProfile?>(null) }
    var pendingDeleteBooking by remember { mutableStateOf<BookingRequest?>(null) }
    var pendingDeleteUser by remember { mutableStateOf<UserAccountSummary?>(null) }
    var editingRateWorker by remember { mutableStateOf<WorkerProfile?>(null) }
    var moderatingWorker by remember { mutableStateOf<WorkerProfile?>(null) }

    val verifiedCount = workers.count { it.verified }
    val paidCount = bookings.count { it.feeStatus == "Paid ₹2" }
    val claimedBookings = bookings.filter { it.feeStatus == "Payment Claimed" }
    val verifiedRevenue = paidCount * UpiPaymentHelper.PLATFORM_FEE_INR

    Dialog(
        onDismissRequest = {
            onObserveWorkerReviews(null)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Indigo.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Owner Admin",
                                        tint = Indigo,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Owner Admin Panel",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp
                                        )
                                        Surface(
                                            color = Emerald.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "VERIFIED",
                                                color = Emerald,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = ownerEmail.ifBlank { AdminConfig.OWNER_EMAIL },
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onObserveWorkerReviews(null)
                                    onDismiss()
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close Admin Panel")
                            }
                        }

                        val tabs = listOf(
                            "Overview",
                            "Workers (${workers.size})",
                            if (claimedBookings.isNotEmpty()) "Fees (${claimedBookings.size}!)" else "Fees (${bookings.size})",
                            "Users (${users.size})"
                        )
                        TabRow(selectedTabIndex = selectedTab) {
                            tabs.forEachIndexed { idx, title ->
                                Tab(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    text = {
                                        Text(
                                            text = title,
                                            fontSize = 11.sp,
                                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Body Content
                when (selectedTab) {
                    0 -> OverviewTab(
                        workers = workers,
                        verifiedCount = verifiedCount,
                        usersCount = users.size,
                        bookingsCount = bookings.size,
                        verifiedRevenue = verifiedRevenue,
                        claimedBookings = claimedBookings,
                        ownerEmail = ownerEmail.ifBlank { AdminConfig.OWNER_EMAIL },
                        onApprovePaid = { bookingId -> onUpdateBookingFeeStatus(bookingId, "Paid ₹2") },
                        onRejectClaim = { bookingId -> onUpdateBookingFeeStatus(bookingId, "Fee Pending") },
                        onJumpToWorkers = { selectedTab = 1 },
                        onJumpToBookings = { selectedTab = 2 },
                        onJumpToUsers = { selectedTab = 3 }
                    )

                    1 -> WorkersTab(
                        workers = workers,
                        query = workerQuery,
                        onQueryChange = { workerQuery = it },
                        onToggleVerified = onToggleWorkerVerified,
                        onToggleAvailability = onToggleWorkerAvailability,
                        onEditRate = { editingRateWorker = it },
                        onModerateReviews = { w ->
                            moderatingWorker = w
                            onObserveWorkerReviews(w.id)
                        },
                        onDelete = { pendingDeleteWorker = it }
                    )

                    2 -> BookingsAndFeesTab(
                        bookings = bookings,
                        activeFilter = feeFilter,
                        onFilterChange = { feeFilter = it },
                        onUpdateFeeStatus = onUpdateBookingFeeStatus,
                        onUpdateStatus = onUpdateBookingStatus,
                        onDelete = { pendingDeleteBooking = it }
                    )

                    3 -> UsersTab(
                        users = users,
                        ownerUid = ownerUid,
                        onDelete = { pendingDeleteUser = it }
                    )
                }
            }
        }
    }

    // Confirm Delete Worker
    pendingDeleteWorker?.let { worker ->
        ConfirmDeleteDialog(
            title = "Delete Worker Profile?",
            message = "Permanently remove \"${worker.name}\" (${worker.tradeLabel()}, ${worker.city}) from Firestore? This cannot be undone.",
            onDismiss = { pendingDeleteWorker = null },
            onConfirm = {
                onDeleteWorker(worker.id)
                pendingDeleteWorker = null
            }
        )
    }

    // Confirm Delete Booking
    pendingDeleteBooking?.let { booking ->
        ConfirmDeleteDialog(
            title = "Delete Booking?",
            message = "Permanently delete booking ${booking.id} for \"${booking.workerName}\" (₹${booking.budget})?",
            onDismiss = { pendingDeleteBooking = null },
            onConfirm = {
                onDeleteBooking(booking.id)
                pendingDeleteBooking = null
            }
        )
    }

    // Confirm Delete User
    pendingDeleteUser?.let { user ->
        ConfirmDeleteDialog(
            title = "Delete User Record?",
            message = "Delete Firestore profile for \"${user.displayName}\" (${user.contact})? Their Firebase Auth login itself is managed in Firebase Console.",
            onDismiss = { pendingDeleteUser = null },
            onConfirm = {
                onDeleteUser(user.uid)
                pendingDeleteUser = null
            }
        )
    }

    // Edit Worker Rate Dialog
    editingRateWorker?.let { worker ->
        var rateText by remember(worker.id) { mutableStateOf(worker.rate.toString()) }
        val parsed = rateText.toIntOrNull()
        val isValid = parsed != null && parsed in 1..100000
        AlertDialog(
            onDismissRequest = { editingRateWorker = null },
            title = { Text("Update Rate — ${worker.name}") },
            text = {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Rate in INR (per ${worker.trade.unit})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !isValid && rateText.isNotEmpty(),
                    supportingText = { Text("Allowed range: ₹1 – ₹100,000") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (parsed != null && isValid) {
                            onUpdateWorkerRate(worker.id, parsed)
                            editingRateWorker = null
                        }
                    },
                    enabled = isValid
                ) {
                    Text("Save Rate")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRateWorker = null }) { Text("Cancel") }
            }
        )
    }

    // Moderate Worker Reviews Dialog
    moderatingWorker?.let { worker ->
        Dialog(
            onDismissRequest = {
                onObserveWorkerReviews(null)
                moderatingWorker = null
            }
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Moderate Reviews", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text(
                                text = worker.name,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                onObserveWorkerReviews(null)
                                moderatingWorker = null
                            }
                        ) { Text("Done") }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    if (moderatedReviews.isEmpty()) {
                        Text(
                            text = "No cloud reviews found for this worker.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.height(300.dp)
                        ) {
                            items(moderatedReviews, key = { it.id }) { rev ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(rev.author, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Icon(
                                                    Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = Amber,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text("${rev.stars}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Text(rev.text, fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = { onDeleteReview(worker.id, rev.id) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete Review",
                                                tint = Rose,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(
    workers: List<WorkerProfile>,
    verifiedCount: Int,
    usersCount: Int,
    bookingsCount: Int,
    verifiedRevenue: Int,
    claimedBookings: List<BookingRequest>,
    ownerEmail: String,
    onApprovePaid: (String) -> Unit,
    onRejectClaim: (String) -> Unit,
    onJumpToWorkers: () -> Unit,
    onJumpToBookings: () -> Unit,
    onJumpToUsers: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminKpiCard(
                    title = "Workers",
                    value = "${workers.size}",
                    subtitle = "$verifiedCount verified",
                    icon = Icons.Rounded.Verified,
                    accent = Indigo,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToWorkers() }
                )
                AdminKpiCard(
                    title = "Users",
                    value = "$usersCount",
                    subtitle = "registered accounts",
                    icon = Icons.Rounded.People,
                    accent = Color(0xFF0891B2),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToUsers() }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminKpiCard(
                    title = "Bookings",
                    value = "$bookingsCount",
                    subtitle = "${claimedBookings.size} fee claims",
                    icon = Icons.Rounded.ReceiptLong,
                    accent = Amber,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToBookings() }
                )
                AdminKpiCard(
                    title = "₹2 Revenue",
                    value = "₹$verifiedRevenue",
                    subtitle = "verified paid",
                    icon = Icons.Rounded.CurrencyRupee,
                    accent = Emerald,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToBookings() }
                )
            }
        }

        // Security Lock Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
                        Text("Single-Owner Admin Lock Active", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                    Text(
                        text = "Only your verified Google account ($ownerEmail) can access this panel or perform admin writes in Firestore. UPI payouts go to ${UpiPaymentHelper.OWNER_UPI_ID}.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Pending ₹2 Payment Claims Queue
        item {
            Text(
                text = "Pending ₹2 Fee Claims (${claimedBookings.size})",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (claimedBookings.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald)
                        Text(
                            text = "All caught up — no pending ₹2 UPI payment claims right now.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(claimedBookings, key = { it.id }) { booking ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(booking.workerName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    text = "Booking ${booking.id} · Job ₹${booking.budget}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = Amber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Payment Claimed",
                                    color = Amber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "UPI Ref: ${booking.upiTxnRef.ifBlank { "—" }}",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onApprovePaid(booking.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Approve Paid ₹2", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onRejectClaim(booking.id) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Reject", fontSize = 12.sp, color = Rose)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkersTab(
    workers: List<WorkerProfile>,
    query: String,
    onQueryChange: (String) -> Unit,
    onToggleVerified: (String, Boolean) -> Unit,
    onToggleAvailability: (String, Boolean) -> Unit,
    onEditRate: (WorkerProfile) -> Unit,
    onModerateReviews: (WorkerProfile) -> Unit,
    onDelete: (WorkerProfile) -> Unit
) {
    val filtered = remember(workers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) workers
        else workers.filter {
            it.name.lowercase().contains(q) ||
                it.city.lowercase().contains(q) ||
                it.tradeLabel().lowercase().contains(q) ||
                it.trade.displayName.lowercase().contains(q) ||
                it.phone.contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search name, trade, city, or phone...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = "No worker profiles match.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(filtered, key = { it.id }) { worker ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${worker.trade.emoji} ${worker.name}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (worker.verified) {
                                            Icon(
                                                Icons.Rounded.Verified,
                                                contentDescription = "Verified",
                                                tint = Emerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${worker.tradeLabel()} · ${worker.city} · ₹${worker.rate}/${worker.trade.unit}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Phone: ${worker.phone} · Owner: ${worker.ownerId.take(8)}…",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = worker.verified,
                                        onClick = { onToggleVerified(worker.id, !worker.verified) },
                                        label = {
                                            Text(if (worker.verified) "Verified ✓" else "Verify", fontSize = 11.sp)
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = worker.availableNow,
                                        onClick = { onToggleAvailability(worker.id, !worker.availableNow) },
                                        label = {
                                            Text(if (worker.availableNow) "Live" else "Hidden", fontSize = 11.sp)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (worker.availableNow) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    )
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { onEditRate(worker) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rate", fontSize = 11.sp)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { onModerateReviews(worker) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reviews", fontSize = 11.sp)
                                    }
                                }
                                item {
                                    OutlinedButton(
                                        onClick = { onDelete(worker) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", fontSize = 11.sp, color = Rose)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingsAndFeesTab(
    bookings: List<BookingRequest>,
    activeFilter: String,
    onFilterChange: (String) -> Unit,
    onUpdateFeeStatus: (String, String) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onDelete: (BookingRequest) -> Unit
) {
    val filters = listOf("All", "Payment Claimed", "Fee Pending", "Paid ₹2")
    val filtered = remember(bookings, activeFilter) {
        if (activeFilter == "All") bookings
        else bookings.filter { it.feeStatus == activeFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter, fontSize = 11.sp) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = "No bookings match this filter.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(filtered, key = { it.id }) { booking ->
                    val feeColor = when (booking.feeStatus) {
                        "Paid ₹2" -> Emerald
                        "Payment Claimed" -> Amber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (booking.bookingType.contains("Repair", true)) "🔧 " else ""}${booking.trade.emoji} ${booking.workerName} · ${booking.tradeLabel()}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "ID: ${booking.id} · ${booking.bookingType} · Job ₹${booking.budget} · Pay ₹${booking.paymentAmountInr} · ${booking.status}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Customer: ${booking.customerId.take(10)}… · UPI Ref: ${booking.upiTxnRef.ifBlank { "—" }}",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (booking.repairCategory.isNotBlank() || booking.preferredDateTime.isNotBlank()) {
                                        Text(
                                            text = listOf(booking.repairCategory, booking.urgency.takeIf { it != "Normal" }.orEmpty(), booking.preferredDateTime)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Amber
                                        )
                                    }
                                }
                                Surface(
                                    color = feeColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = booking.feeStatus,
                                        color = feeColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (booking.note.isNotBlank()) {
                                Text(booking.note, fontSize = 12.sp)
                            }

                            // Fee approval controls
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (booking.feeStatus != "Paid ₹2") {
                                    Button(
                                        onClick = { onUpdateFeeStatus(booking.id, "Paid ₹2") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("Verify Paid", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (booking.feeStatus != "Fee Pending") {
                                    OutlinedButton(
                                        onClick = { onUpdateFeeStatus(booking.id, "Fee Pending") },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("Reset Pending", fontSize = 11.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onDelete(booking) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = Rose, modifier = Modifier.size(14.dp))
                                }
                            }

                            // Booking status overrides
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Requested", "Confirmed", "Completed", "Cancelled").forEach { statusOption ->
                                    item {
                                        FilterChip(
                                            selected = booking.status == statusOption,
                                            onClick = {
                                                if (booking.status != statusOption) {
                                                    onUpdateStatus(booking.id, statusOption)
                                                }
                                            },
                                            label = { Text(statusOption, fontSize = 10.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersTab(
    users: List<UserAccountSummary>,
    ownerUid: String,
    onDelete: (UserAccountSummary) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (users.isEmpty()) {
            item {
                Text(
                    text = "No user documents loaded yet.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(users, key = { it.uid }) { user ->
                val isSelf = user.uid == ownerUid
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isSelf) Emerald.copy(alpha = 0.16f) else Indigo.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.displayName.take(2).uppercase().ifBlank { "DM" },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = if (isSelf) Emerald else Indigo
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(user.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (isSelf) {
                                    Surface(
                                        color = Emerald.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "YOU",
                                            color = Emerald,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = user.contact.ifBlank { "No contact email" },
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${user.authMethod} · ${user.savedCount} saved · ${user.uid.take(8)}…",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isSelf) {
                            IconButton(onClick = { onDelete(user) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete User", tint = Rose)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            }
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(message, fontSize = 13.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Rose)
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
