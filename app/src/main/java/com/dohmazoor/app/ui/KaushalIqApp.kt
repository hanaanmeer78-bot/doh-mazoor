package com.dohmazoor.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dohmazoor.app.R
import com.dohmazoor.app.auth.AdminConfig
import com.dohmazoor.app.auth.AuthRepository
import com.dohmazoor.app.data.WorkerRepository
import com.dohmazoor.app.media.LocalPlayClick
import com.dohmazoor.app.media.SoundEffects
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.share.AppShareHelper
import com.dohmazoor.app.ui.screens.AccountDialog
import com.dohmazoor.app.ui.screens.AdminPanelDialog
import com.dohmazoor.app.ui.screens.CreateProfileScreen
import com.dohmazoor.app.ui.screens.DiscoverScreen
import com.dohmazoor.app.ui.screens.HelpDialog
import com.dohmazoor.app.ui.screens.InsightsScreen
import com.dohmazoor.app.ui.screens.KashmirDirectoryScreen
import com.dohmazoor.app.ui.screens.LoginScreen
import com.dohmazoor.app.ui.screens.RepairRequestDialog
import com.dohmazoor.app.ui.screens.SavedScreen
import com.dohmazoor.app.ui.screens.WorkerDetailDialog
import kotlinx.coroutines.launch

private enum class AppTab(val labelEn: String, val labelHi: String, val icon: ImageVector) {
    DISCOVER("Match", "खोजें", Icons.Rounded.Search),
    CREATE("Create", "बनाएँ", Icons.Rounded.AutoAwesome),
    KASHMIR("Kashmir", "कश्मीर", Icons.Rounded.LocalHospital),
    INSIGHTS("Stats", "आँकड़े", Icons.Rounded.Insights),
    SAVED("Saved", "सेव", Icons.Rounded.Bookmark)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaushalIqApp(
    repository: WorkerRepository,
    authRepository: AuthRepository,
    soundEffects: SoundEffects? = null
) {
    val scope = rememberCoroutineScope()
    val session by authRepository.session.collectAsState()
    val state by repository.state.collectAsState()
    val syncError by repository.syncError.collectAsState()
    val isCloudConnected by repository.isCloudConnected.collectAsState()
    val allUsers by repository.allUsers.collectAsState()
    val allBookings by repository.allBookings.collectAsState()
    val adminReviews by repository.adminReviews.collectAsState()
    val soundEnabled = soundEffects?.enabled?.collectAsState()?.value ?: false
    val playClick: () -> Unit = { soundEffects?.playClick() }

    var activeTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var hindiLabels by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTrade by remember { mutableStateOf<Trade?>(null) }
    var openWorkerId by remember { mutableStateOf<String?>(null) }
    var showRepairDialog by remember { mutableStateOf(false) }
    var pendingPayBookingId by remember { mutableStateOf<String?>(null) }
    var showHelp by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }

    val savedPayLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val bookingId = pendingPayBookingId ?: return@rememberLauncherForActivityResult
        pendingPayBookingId = null
        val parsed = com.dohmazoor.app.intelligence.UpiPaymentHelper.parseUpiResponse(
            result.data?.getStringExtra("response")
        )
        if (parsed.isSuccess && parsed.txnRef.isNotBlank()) {
            repository.claimBookingPayment(bookingId, parsed.txnRef)
        }
    }

    val activeSession = session
    val firebaseUid = activeSession?.takeIf { it.isSignedIn && it.firebaseBacked }?.userId
    val isOwnerAdmin = AdminConfig.isOwnerAdmin(activeSession)

    LaunchedEffect(firebaseUid, isOwnerAdmin) {
        repository.bindUser(firebaseUid)
        repository.bindAdmin(isOwnerAdmin && firebaseUid != null)
        if (!isOwnerAdmin) showAdminPanel = false
    }

    LaunchedEffect(openWorkerId) {
        repository.observeWorkerReviews(openWorkerId)
    }

    CompositionLocalProvider(LocalPlayClick provides playClick) {
        if (activeSession == null) {
            LoginScreen(
                authRepository = authRepository,
                onAuthenticated = {
                    playClick()
                    activeTab = AppTab.DISCOVER
                }
            )
            return@CompositionLocalProvider
        }

        val incomingCount = state.bookings.count {
            firebaseUid != null && it.workerOwnerId == firebaseUid && it.status == "Requested"
        }
        val requireSignIn: () -> Unit = {
            scope.launch {
                repository.bindUser(null)
                authRepository.signOut()
            }
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        val shareApp: () -> Unit = {
            playClick()
            AppShareHelper.shareOnWhatsApp(
                context = context,
                message = AppShareHelper.buildInviteMessage(
                    hindi = hindiLabels,
                    workerCount = state.workers.size
                )
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.doh_mazoor_logo),
                                contentDescription = "DOH MAZOOR Logo",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column {
                                Text(
                                    text = "DOH MAZOOR",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = if (isCloudConnected) "● Cloud Sync Live" else "○ Offline Guest Mode",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCloudConnected) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        if (isOwnerAdmin) {
                            IconButton(onClick = { playClick(); showAdminPanel = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Owner Admin Panel",
                                    tint = Color(0xFF4F46E5),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        IconButton(onClick = shareApp) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share DOH MAZOOR on WhatsApp",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (soundEffects != null) {
                            IconButton(onClick = { soundEffects.toggle() }) {
                                Icon(
                                    imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = if (soundEnabled) "Mute click sound" else "Enable click sound",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        TextButton(onClick = { playClick(); hindiLabels = !hindiLabels }) {
                            Text(if (hindiLabels) "EN" else "हिन्दी", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { playClick(); showHelp = true }) {
                            Text("Help", fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { playClick(); showAccount = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeSession.initials,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        val labelText = when {
                            tab == AppTab.SAVED && incomingCount > 0 ->
                                (if (hindiLabels) tab.labelHi else tab.labelEn) + " ($incomingCount)"
                            else -> if (hindiLabels) tab.labelHi else tab.labelEn
                        }
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = {
                                playClick()
                                activeTab = tab
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.labelEn) },
                            label = { Text(labelText, fontSize = 11.sp) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding)) {
                if (!syncError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sync issue: ${syncError!!.take(140)}",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { playClick(); repository.clearSyncError() }) {
                                Text("Dismiss", fontSize = 11.sp)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        AppTab.DISCOVER -> DiscoverScreen(
                            workers = state.workers,
                            savedIds = state.savedIds,
                            query = searchQuery,
                            selectedTrade = selectedTrade,
                            hindiLabels = hindiLabels,
                            onQueryChange = { searchQuery = it },
                            onTradeChange = { playClick(); selectedTrade = it },
                            onToggleSave = { playClick(); repository.toggleSaved(it) },
                            onOpenWorker = { playClick(); openWorkerId = it.id },
                            onGoCreate = { playClick(); activeTab = AppTab.CREATE },
                            isSignedIn = activeSession.isSignedIn && activeSession.firebaseBacked,
                            onRequireSignIn = requireSignIn,
                            onShareApp = shareApp,
                            onOpenRepairRequest = { playClick(); showRepairDialog = true }
                        )

                        AppTab.CREATE -> CreateProfileScreen(
                            hindiLabels = hindiLabels,
                            isSignedIn = activeSession.isSignedIn && activeSession.firebaseBacked,
                            defaultHelperName = if (activeSession.isSignedIn) activeSession.displayName else "Community Helper",
                            onRequireSignIn = requireSignIn,
                            onBulkImport = { profiles ->
                                if (activeSession.isSignedIn && activeSession.firebaseBacked) {
                                    repository.addWorkersBatch(profiles)
                                } else {
                                    requireSignIn()
                                    0
                                }
                            },
                            onCreateProfile = { newWorker ->
                                playClick()
                                if (activeSession.isSignedIn && activeSession.firebaseBacked) {
                                    repository.addWorker(newWorker)
                                    openWorkerId = newWorker.id
                                    activeTab = AppTab.DISCOVER
                                } else {
                                    requireSignIn()
                                }
                            }
                        )

                        AppTab.KASHMIR -> KashmirDirectoryScreen(
                            hindiLabels = hindiLabels,
                            onOpenAiImporter = {
                                playClick()
                                activeTab = AppTab.CREATE
                            }
                        )

                        AppTab.INSIGHTS -> InsightsScreen(workers = state.workers)

                        AppTab.SAVED -> SavedScreen(
                            workers = state.workers,
                            savedIds = state.savedIds,
                            bookings = state.bookings,
                            currentUserId = firebaseUid,
                            onOpenWorker = { playClick(); openWorkerId = it.id },
                            onDeleteWorker = { playClick(); repository.deleteWorker(it) },
                            onUpdateBookingStatus = { bookingId, status ->
                                playClick()
                                repository.updateBookingStatus(bookingId, status)
                            },
                            onSendSms = { booking ->
                                playClick()
                                val targetWorker = state.workers.firstOrNull { it.id == booking.workerId }
                                if (targetWorker != null) {
                                    com.dohmazoor.app.notifications.SmsNotificationHelper.sendBookingSms(
                                        context = context,
                                        worker = targetWorker,
                                        booking = booking,
                                        customerName = if (activeSession.isSignedIn) activeSession.displayName else "DOH MAZOOR User"
                                    )
                                }
                            },
                            onSendWhatsAppApproval = { booking ->
                                playClick()
                                val targetWorker = state.workers.firstOrNull { it.id == booking.workerId }
                                val isWorkerOwner = firebaseUid != null && booking.workerOwnerId == firebaseUid
                                if (isWorkerOwner && booking.customerPhone.isNotBlank()) {
                                    val reply = com.dohmazoor.app.notifications.SmsNotificationHelper.buildApprovalReplyMessage(
                                        booking = booking,
                                        approved = booking.status == "Confirmed" || booking.status == "Completed"
                                    )
                                    com.dohmazoor.app.notifications.SmsNotificationHelper.sendWhatsAppApprovalMessage(
                                        context = context,
                                        phone = booking.customerPhone,
                                        message = reply
                                    )
                                } else if (targetWorker != null) {
                                    com.dohmazoor.app.notifications.SmsNotificationHelper.sendBookingWhatsAppApproval(
                                        context = context,
                                        worker = targetWorker,
                                        booking = booking,
                                        customerName = if (activeSession.isSignedIn) activeSession.displayName else "DOH MAZOOR User"
                                    )
                                } else {
                                    com.dohmazoor.app.notifications.SmsNotificationHelper.sendRepairAlertToOwnerWhatsApp(
                                        context = context,
                                        booking = booking,
                                        customerName = if (activeSession.isSignedIn) activeSession.displayName else "DOH MAZOOR User"
                                    )
                                }
                            },
                            onPayPendingBooking = { booking ->
                                playClick()
                                pendingPayBookingId = booking.id
                                val payIntent = com.dohmazoor.app.intelligence.UpiPaymentHelper.buildUpiIntent(
                                    context = context,
                                    agreedJobAmount = booking.budget,
                                    workerName = booking.workerName,
                                    bookingId = booking.id,
                                    preferGpay = true,
                                    amountInr = booking.paymentAmountInr.coerceAtLeast(1),
                                    bookingType = booking.bookingType
                                )
                                runCatching { savedPayLauncher.launch(payIntent) }
                            }
                        )
                    }
                }
            }
        }

        if (showRepairDialog) {
            RepairRequestDialog(
                workers = state.workers,
                customerName = if (activeSession.isSignedIn) activeSession.displayName else "DOH MAZOOR User",
                isSignedIn = activeSession.isSignedIn && activeSession.firebaseBacked,
                onRequireSignIn = requireSignIn,
                onDismiss = { playClick(); showRepairDialog = false },
                onSubmitBooking = { booking ->
                    playClick()
                    if (activeSession.isSignedIn && activeSession.firebaseBacked) {
                        repository.addBooking(booking)
                    }
                }
            )
        }

        val openWorker = state.workers.firstOrNull { it.id == openWorkerId }
        if (openWorker != null) {
            WorkerDetailDialog(
                worker = openWorker,
                reviewerName = if (activeSession.isSignedIn) activeSession.displayName else "Community Member",
                isSignedIn = activeSession.isSignedIn && activeSession.firebaseBacked,
                onRequireSignIn = {
                    openWorkerId = null
                    requireSignIn()
                },
                onDismiss = { playClick(); openWorkerId = null },
                onBook = { booking ->
                    playClick()
                    if (activeSession.isSignedIn && activeSession.firebaseBacked) {
                        repository.addBooking(booking)
                    }
                },
                onAddReview = { review ->
                    playClick()
                    if (activeSession.isSignedIn && activeSession.firebaseBacked) {
                        repository.addReview(openWorker.id, review)
                    } else {
                        openWorkerId = null
                        requireSignIn()
                    }
                }
            )
        }

        if (showHelp) {
            HelpDialog(
                onDismiss = { playClick(); showHelp = false },
                onCreateProfile = { playClick(); activeTab = AppTab.CREATE }
            )
        }

        if (showAccount) {
            AccountDialog(
                session = activeSession,
                onDismiss = { playClick(); showAccount = false },
                onSignOut = {
                    playClick()
                    requireSignIn()
                },
                isOwnerAdmin = isOwnerAdmin,
                onOpenAdminPanel = {
                    playClick()
                    showAdminPanel = true
                },
                onShareApp = shareApp
            )
        }

        if (showAdminPanel && isOwnerAdmin && firebaseUid != null) {
            AdminPanelDialog(
                ownerUid = firebaseUid,
                ownerEmail = activeSession.contact,
                workers = state.workers,
                bookings = allBookings,
                users = allUsers,
                moderatedReviews = adminReviews,
                onDismiss = { playClick(); showAdminPanel = false },
                onToggleWorkerVerified = { id, verified ->
                    playClick()
                    repository.adminToggleWorkerVerified(id, verified)
                },
                onToggleWorkerAvailability = { id, available ->
                    playClick()
                    repository.adminToggleWorkerAvailability(id, available)
                },
                onUpdateWorkerRate = { id, newRate ->
                    playClick()
                    repository.adminUpdateWorkerRate(id, newRate)
                },
                onDeleteWorker = { id ->
                    playClick()
                    repository.adminDeleteWorker(id)
                },
                onObserveWorkerReviews = { id ->
                    repository.adminObserveWorkerReviews(id)
                },
                onDeleteReview = { workerId, reviewId ->
                    playClick()
                    repository.adminDeleteReview(workerId, reviewId)
                },
                onUpdateBookingFeeStatus = { bookingId, feeStatus ->
                    playClick()
                    repository.adminUpdateBookingFeeStatus(bookingId, feeStatus)
                },
                onUpdateBookingStatus = { bookingId, status ->
                    playClick()
                    repository.adminUpdateBookingStatus(bookingId, status)
                },
                onDeleteBooking = { bookingId ->
                    playClick()
                    repository.adminDeleteBooking(bookingId)
                },
                onDeleteUser = { userId ->
                    playClick()
                    repository.adminDeleteUser(userId)
                }
            )
        }
    }
}
