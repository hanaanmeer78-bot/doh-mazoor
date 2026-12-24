package com.dohmazoor.app.data

import android.content.Context
import com.dohmazoor.app.model.AdminReviewItem
import com.dohmazoor.app.model.BookingRequest
import com.dohmazoor.app.model.Review
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.UserAccountSummary
import com.dohmazoor.app.model.WorkerProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class KaushalIqState(
    val workers: List<WorkerProfile> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val bookings: List<BookingRequest> = emptyList()
)

/**
 * Offline-first repository synced in real time with Cloud Firestore (`doh-mazoor-db`).
 *
 * - When signed in via Firebase Auth (`bindUser(uid)`), live snapshot listeners sync
 *   workers, per-user bookmarks, bookings (as customer or worker owner), and reviews.
 * - When browsing as a Guest (`uid == null`), Firestore listeners are detached so
 *   unauthenticated reads never hit Firestore rules; data stays in local JSON cache.
 */
class WorkerRepository(context: Context) {

    private val storageFile = File(context.filesDir, "doh_mazoor_state_v2.json")
    private val _state = MutableStateFlow(loadFromDisk())
    val state: StateFlow<KaushalIqState> = _state.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _isCloudConnected = MutableStateFlow(false)
    val isCloudConnected: StateFlow<Boolean> = _isCloudConnected.asStateFlow()

    // Owner-only admin streams (populated only when bindAdmin(true) is active)
    private val _allUsers = MutableStateFlow<List<UserAccountSummary>>(emptyList())
    val allUsers: StateFlow<List<UserAccountSummary>> = _allUsers.asStateFlow()

    private val _allBookings = MutableStateFlow<List<BookingRequest>>(emptyList())
    val allBookings: StateFlow<List<BookingRequest>> = _allBookings.asStateFlow()

    private val _adminReviews = MutableStateFlow<List<AdminReviewItem>>(emptyList())
    val adminReviews: StateFlow<List<AdminReviewItem>> = _adminReviews.asStateFlow()

    private val db: FirebaseFirestore? = runCatching { FirebaseBackend.firestore }.getOrNull()

    private var boundUid: String? = null
    private var isAdminBound = false
    private var workersListener: ListenerRegistration? = null
    private var userListener: ListenerRegistration? = null
    private var customerBookingsListener: ListenerRegistration? = null
    private var ownerBookingsListener: ListenerRegistration? = null
    private var reviewListener: ListenerRegistration? = null
    private var adminUsersListener: ListenerRegistration? = null
    private var adminBookingsListener: ListenerRegistration? = null
    private var adminReviewListener: ListenerRegistration? = null
    private var observedReviewWorkerId: String? = null
    private var observedAdminReviewWorkerId: String? = null

    private var remoteCustomerBookings: List<BookingRequest> = emptyList()
    private var remoteOwnerBookings: List<BookingRequest> = emptyList()
    private val reviewsByWorker: MutableMap<String, List<Review>> = mutableMapOf()

    fun clearSyncError() {
        _syncError.value = null
    }

    fun bindUser(uid: String?) {
        val cleanUid = uid?.takeIf { it.isNotBlank() && it != "guest" }
        if (cleanUid == boundUid) return
        detachListeners()
        boundUid = cleanUid

        if (cleanUid == null || db == null) {
            _isCloudConnected.value = false
            return
        }

        _isCloudConnected.value = true

        workersListener = db.collection(FirebaseBackend.COLLECTION_WORKERS)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "list",
                        path = FirebaseBackend.COLLECTION_WORKERS,
                        error = error
                    )
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents.orEmpty()
                val workers = docs.mapNotNull { doc ->
                    docToWorker(doc, cleanUid)?.let { w ->
                        val cachedReviews = reviewsByWorker[w.id]
                        if (cachedReviews != null) {
                            w.copy(
                                reviews = cachedReviews,
                                rating = computeEffectiveRating(w.rating, w.jobsDone, cachedReviews)
                            )
                        } else {
                            w
                        }
                    }
                }.sortedByDescending { it.id }
                updateAndPersist(_state.value.copy(workers = workers))
            }

        userListener = db.collection(FirebaseBackend.COLLECTION_USERS)
            .document(cleanUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "get",
                        path = "${FirebaseBackend.COLLECTION_USERS}/$cleanUid",
                        error = error
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val savedList = (snapshot.get("savedWorkerIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.toSet()
                        .orEmpty()
                    updateAndPersist(_state.value.copy(savedIds = savedList))
                }
            }

        customerBookingsListener = db.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .whereEqualTo("customerId", cleanUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "list",
                        path = "${FirebaseBackend.COLLECTION_BOOKINGS}?customerId=$cleanUid",
                        error = error
                    )
                    return@addSnapshotListener
                }
                remoteCustomerBookings = snapshot?.documents.orEmpty().mapNotNull(::docToBooking)
                mergeAndPersistBookings()
            }

        ownerBookingsListener = db.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .whereEqualTo("workerOwnerId", cleanUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "list",
                        path = "${FirebaseBackend.COLLECTION_BOOKINGS}?workerOwnerId=$cleanUid",
                        error = error
                    )
                    return@addSnapshotListener
                }
                remoteOwnerBookings = snapshot?.documents.orEmpty().mapNotNull(::docToBooking)
                mergeAndPersistBookings()
            }
    }

    fun observeWorkerReviews(workerId: String?) {
        val uid = boundUid
        if (workerId == observedReviewWorkerId) return
        reviewListener?.remove()
        reviewListener = null
        observedReviewWorkerId = workerId

        if (workerId.isNullOrBlank() || uid == null || db == null) return

        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId/${FirebaseBackend.COLLECTION_REVIEWS}"
        reviewListener = db.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .collection(FirebaseBackend.COLLECTION_REVIEWS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "list",
                        path = path,
                        error = error
                    )
                    return@addSnapshotListener
                }
                val reviews = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val author = doc.getString("author") ?: return@mapNotNull null
                    val stars = (doc.getLong("stars") ?: 5L).toInt().coerceIn(1, 5)
                    val text = doc.getString("text") ?: ""
                    Review(author = author, stars = stars, text = text)
                }
                reviewsByWorker[workerId] = reviews
                val updatedWorkers = _state.value.workers.map { w ->
                    if (w.id != workerId) w
                    else w.copy(
                        reviews = reviews,
                        rating = computeEffectiveRating(0.0, w.jobsDone, reviews)
                    )
                }
                updateAndPersist(_state.value.copy(workers = updatedWorkers))
            }
    }

    fun toggleSaved(workerId: String) {
        val current = _state.value
        val adding = workerId !in current.savedIds
        val updated = if (adding) current.savedIds + workerId else current.savedIds - workerId
        updateAndPersist(current.copy(savedIds = updated))

        val uid = boundUid ?: return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_USERS}/$uid"
        val arrayOp = if (adding) FieldValue.arrayUnion(workerId) else FieldValue.arrayRemove(workerId)
        firestore.collection(FirebaseBackend.COLLECTION_USERS)
            .document(uid)
            .update(
                mapOf(
                    "savedWorkerIds" to arrayOp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun addWorker(profile: WorkerProfile) {
        val uid = boundUid
        val cleanId = profile.id.replace(Regex("[^A-Za-z0-9_-]"), "").take(100)
            .ifBlank { "w_${System.currentTimeMillis()}" }
        val ownedProfile = if (uid != null) {
            profile.copy(
                id = cleanId,
                ownerId = uid,
                createdByUser = true,
                verified = false,
                rating = 0.0,
                jobsDone = 0,
                responseMins = 15
            )
        } else {
            profile.copy(id = cleanId, createdByUser = true)
        }
        val current = _state.value
        updateAndPersist(
            current.copy(
                workers = listOf(ownedProfile) + current.workers.filterNot { it.id == ownedProfile.id },
                savedIds = current.savedIds + ownedProfile.id
            )
        )

        if (uid == null || db == null) return
        val safePhone = normalizePhone(ownedProfile.phone).let { if (it.length >= 7) it else "9800000000" }
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$cleanId"
        val payload = hashMapOf<String, Any?>(
            "id" to cleanId,
            "ownerId" to uid,
            "name" to ownedProfile.name.take(100),
            "trade" to ownedProfile.trade.name,
            "city" to ownedProfile.city.take(80),
            "area" to ownedProfile.area.take(80),
            "yearsExp" to ownedProfile.yearsExp.coerceIn(0, 60),
            "rate" to ownedProfile.rate.coerceIn(1, 100000),
            "phone" to safePhone,
            "languages" to ownedProfile.languages.take(15).map { it.take(40) },
            "skills" to ownedProfile.skills.take(25).map { it.take(60) },
            "bio" to ownedProfile.bio.take(1000),
            "availableNow" to ownedProfile.availableNow,
            "verified" to false,
            "rating" to 0.0,
            "jobsDone" to 0,
            "responseMins" to 15,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ownedProfile.helpedBy?.takeIf { it.isNotBlank() }?.let {
            payload["helpedBy"] = it.take(100)
        }
        ownedProfile.photoBase64.takeIf { it.isNotBlank() && it.length <= 45_000 }?.let {
            payload["photoBase64"] = it
        }
        if (ownedProfile.trade == Trade.OTHER && ownedProfile.customTrade.isNotBlank()) {
            payload["customTrade"] = ownedProfile.customTrade.trim().take(60)
        }
        val safeWhatsapp = normalizePhone(ownedProfile.whatsappPhone)
        if (safeWhatsapp.length >= 7) {
            payload["whatsappPhone"] = safeWhatsapp
        }
        ownedProfile.craftCategory.takeIf { it.isNotBlank() }?.let {
            payload["craftCategory"] = it.take(80)
        }
        if (ownedProfile.serviceModes.isNotEmpty()) {
            payload["serviceModes"] = ownedProfile.serviceModes.take(10).map { it.take(40) }
        }
        if (ownedProfile.workingDays.isNotEmpty()) {
            payload["workingDays"] = ownedProfile.workingDays.take(7).map { it.take(30) }
        }
        ownedProfile.workingHours.takeIf { it.isNotBlank() }?.let {
            payload["workingHours"] = it.take(60)
        }
        ownedProfile.serviceRadius.takeIf { it.isNotBlank() }?.let {
            payload["serviceRadius"] = it.take(40)
        }
        payload["acceptsRepair"] = ownedProfile.acceptsRepair
        if (ownedProfile.repairTypes.isNotEmpty()) {
            payload["repairTypes"] = ownedProfile.repairTypes.take(15).map { it.take(60) }
        }
        payload["ownTools"] = ownedProfile.ownTools
        payload["offersWarranty"] = ownedProfile.offersWarranty
        payload["freeEstimate"] = ownedProfile.freeEstimate
        val safeChannel = ownedProfile.approvalChannel.takeIf { it in setOf("WhatsApp", "SMS", "Call") } ?: "WhatsApp"
        payload["approvalChannel"] = safeChannel
        db.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(cleanId)
            .set(payload)
            .addOnSuccessListener {
                db.collection(FirebaseBackend.COLLECTION_USERS)
                    .document(uid)
                    .update(
                        mapOf(
                            "savedWorkerIds" to FieldValue.arrayUnion(cleanId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
            }
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("create", path, err)
            }
    }

    fun deleteWorker(workerId: String) {
        val current = _state.value
        updateAndPersist(
            current.copy(
                workers = current.workers.filterNot { it.id == workerId },
                savedIds = current.savedIds - workerId
            )
        )

        val uid = boundUid ?: return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId"
        firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .delete()
            .addOnSuccessListener {
                firestore.collection(FirebaseBackend.COLLECTION_USERS)
                    .document(uid)
                    .update(
                        mapOf(
                            "savedWorkerIds" to FieldValue.arrayRemove(workerId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
            }
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("delete", path, err)
            }
    }

    fun addBooking(booking: BookingRequest) {
        val uid = boundUid
        val targetWorker = _state.value.workers.firstOrNull { it.id == booking.workerId }
        val workerOwnerId = booking.workerOwnerId.ifBlank { targetWorker?.ownerId.orEmpty() }
        val cleanId = booking.id.replace(Regex("[^A-Za-z0-9_-]"), "").take(100)
            .ifBlank { "DM${System.currentTimeMillis()}" }
        val safeBudget = booking.budget.coerceIn(1, 10_000_000)
        val claimedRef = booking.upiTxnRef.trim().replace(Regex("[^A-Za-z0-9._-]"), "").take(100)
        val hasClaimedPayment = claimedRef.matches(Regex("^[A-Za-z0-9._-]{8,100}$")) &&
            (booking.feeStatus.contains("Paid", ignoreCase = true) || booking.feeStatus.contains("Claimed", ignoreCase = true))
        val safePaymentMode = if (booking.paymentMode == "Booking Amount") "Booking Amount" else "Platform Fee ₹2"
        val safePaymentAmount = if (safePaymentMode == "Booking Amount") safeBudget else 2
        val safeBookingType = booking.bookingType.takeIf {
            it in setOf("Service", "Repair", "Emergency Repair", "Custom Order")
        } ?: "Service"
        val safeUrgency = booking.urgency.takeIf {
            it in setOf("Normal", "Same Day", "Urgent / Emergency")
        } ?: "Normal"
        val enriched = booking.copy(
            id = cleanId,
            customerId = uid ?: booking.customerId,
            workerOwnerId = workerOwnerId,
            workerName = targetWorker?.name ?: booking.workerName,
            trade = targetWorker?.trade ?: booking.trade,
            customTrade = targetWorker?.customTrade ?: booking.customTrade,
            budget = safeBudget,
            status = "Requested",
            feeStatus = if (hasClaimedPayment) "Payment Claimed" else "Fee Pending",
            upiTxnRef = if (hasClaimedPayment) claimedRef else "",
            bookingType = safeBookingType,
            urgency = safeUrgency,
            paymentMode = safePaymentMode,
            paymentAmountInr = safePaymentAmount,
            approvalStatus = "Pending Approval"
        )
        val current = _state.value
        updateAndPersist(
            current.copy(
                bookings = listOf(enriched) + current.bookings.filterNot { it.id == enriched.id }
            )
        )

        val firestore = db ?: return
        if (uid == null || workerOwnerId.isBlank() || workerOwnerId == uid) return
        val path = "${FirebaseBackend.COLLECTION_BOOKINGS}/$cleanId"
        val payload = hashMapOf<String, Any>(
            "id" to cleanId,
            "customerId" to uid,
            "workerId" to enriched.workerId,
            "workerOwnerId" to workerOwnerId,
            "workerName" to enriched.workerName.take(100),
            "trade" to enriched.trade.name,
            "note" to enriched.note.take(500),
            "budget" to safeBudget,
            "status" to "Requested",
            "createdAt" to enriched.createdAt.take(50),
            "createdAtTs" to FieldValue.serverTimestamp(),
            "platformFeeInr" to 2,
            "feeStatus" to "Fee Pending",
            "upiTxnRef" to "",
            "bookingType" to safeBookingType,
            "urgency" to safeUrgency,
            "paymentMode" to safePaymentMode,
            "paymentAmountInr" to safePaymentAmount,
            "approvalStatus" to "Pending Approval"
        )
        if (enriched.trade == Trade.OTHER && enriched.customTrade.isNotBlank()) {
            payload["customTrade"] = enriched.customTrade.trim().take(60)
        }
        enriched.repairCategory.takeIf { it.isNotBlank() }?.let {
            payload["repairCategory"] = it.take(80)
        }
        enriched.preferredDateTime.takeIf { it.isNotBlank() }?.let {
            payload["preferredDateTime"] = it.take(80)
        }
        enriched.serviceAddress.takeIf { it.isNotBlank() }?.let {
            payload["serviceAddress"] = it.take(200)
        }
        val safeCustPhone = normalizePhone(enriched.customerPhone)
        if (safeCustPhone.length >= 7) {
            payload["customerPhone"] = safeCustPhone
        }
        val docRef = firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS).document(cleanId)
        docRef.set(payload)
            .addOnSuccessListener {
                if (hasClaimedPayment) {
                    docRef.update(
                        mapOf(
                            "feeStatus" to "Payment Claimed",
                            "upiTxnRef" to claimedRef
                        )
                    ).addOnFailureListener { err ->
                        _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
                    }
                }
            }
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("create", path, err)
            }
    }

    /**
     * Batch-adds AI-parsed worker profiles (e.g. Srinagar artisan contacts) when signed in.
     * Skips duplicates matching an existing phone number or exact lowercase name+city.
     * Returns the number of newly added profiles.
     */
    fun addWorkersBatch(profiles: List<WorkerProfile>): Int {
        val uid = boundUid ?: return 0
        if (profiles.isEmpty()) return 0
        val existingPhones = _state.value.workers
            .map { it.phone.filter(Char::isDigit).takeLast(10) }
            .filter { it.length >= 7 }
            .toMutableSet()
        val existingKeys = _state.value.workers
            .map { "${it.name.trim().lowercase()}|${it.city.trim().lowercase()}" }
            .toMutableSet()

        var added = 0
        profiles.forEach { raw ->
            val phoneKey = raw.phone.filter(Char::isDigit).takeLast(10)
            val nameKey = "${raw.name.trim().lowercase()}|${raw.city.trim().lowercase()}"
            if ((phoneKey.length >= 7 && phoneKey in existingPhones) || nameKey in existingKeys) {
                return@forEach
            }
            if (phoneKey.length >= 7) existingPhones += phoneKey
            existingKeys += nameKey
            val uniqueId = "w_ai_${System.currentTimeMillis()}_${added}_${(100..999).random()}"
            addWorker(
                raw.copy(
                    id = uniqueId,
                    ownerId = uid,
                    createdByUser = true,
                    verified = false,
                    rating = 0.0,
                    jobsDone = 0,
                    responseMins = 15
                )
            )
            added++
        }
        return added
    }

    fun updateBookingStatus(bookingId: String, newStatus: String) {
        val uid = boundUid ?: return
        val allowed = setOf("Confirmed", "Completed", "Cancelled")
        if (newStatus !in allowed) return
        val current = _state.value
        val target = current.bookings.firstOrNull { it.id == bookingId } ?: return
        val isCustomer = target.customerId == uid
        val isWorkerOwner = target.workerOwnerId == uid
        val validTransition = when {
            isWorkerOwner && target.status == "Requested" && newStatus in setOf("Confirmed", "Cancelled") -> true
            isWorkerOwner && target.status == "Confirmed" && newStatus in setOf("Completed", "Cancelled") -> true
            isCustomer && target.status in setOf("Requested", "Confirmed") && newStatus == "Cancelled" -> true
            else -> false
        }
        if (!validTransition) return

        val nextApproval = when {
            isWorkerOwner && target.status == "Requested" && newStatus == "Confirmed" -> "Approved"
            isWorkerOwner && target.status == "Requested" && newStatus == "Cancelled" -> "Declined"
            else -> target.approvalStatus
        }

        val updatedBookings = current.bookings.map { b ->
            if (b.id == bookingId) b.copy(status = newStatus, approvalStatus = nextApproval) else b
        }
        updateAndPersist(current.copy(bookings = updatedBookings))

        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_BOOKINGS}/$bookingId"
        val updates = mutableMapOf<String, Any>("status" to newStatus)
        if (isWorkerOwner && target.status == "Requested" && nextApproval != target.approvalStatus) {
            updates["approvalStatus"] = nextApproval
        }
        firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .document(bookingId)
            .update(updates)
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun claimBookingPayment(bookingId: String, upiTxnRef: String) {
        val uid = boundUid ?: return
        val cleanRef = upiTxnRef.trim().replace(Regex("[^A-Za-z0-9._-]"), "").take(100)
        if (!cleanRef.matches(Regex("^[A-Za-z0-9._-]{8,100}$"))) return
        val current = _state.value
        val target = current.bookings.firstOrNull { it.id == bookingId } ?: return
        if (target.customerId != uid || target.feeStatus != "Fee Pending") return
        if (target.status !in setOf("Requested", "Confirmed")) return

        val updatedBookings = current.bookings.map { b ->
            if (b.id == bookingId) b.copy(feeStatus = "Payment Claimed", upiTxnRef = cleanRef) else b
        }
        updateAndPersist(current.copy(bookings = updatedBookings))

        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_BOOKINGS}/$bookingId"
        firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .document(bookingId)
            .update(
                mapOf(
                    "feeStatus" to "Payment Claimed",
                    "upiTxnRef" to cleanRef
                )
            )
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun addReview(workerId: String, review: Review) {
        val uid = boundUid
        val targetWorker = _state.value.workers.firstOrNull { it.id == workerId }
        if (uid != null && targetWorker?.ownerId == uid) {
            _syncError.value = "You cannot review a worker profile you created."
            return
        }
        val current = _state.value
        val updatedWorkers = current.workers.map { w ->
            if (w.id != workerId) w
            else {
                val updatedReviews = listOf(review) + w.reviews
                reviewsByWorker[workerId] = updatedReviews
                w.copy(
                    reviews = updatedReviews,
                    rating = computeEffectiveRating(0.0, w.jobsDone, updatedReviews)
                )
            }
        }
        updateAndPersist(current.copy(workers = updatedWorkers))

        val firestore = db ?: return
        if (uid == null) return
        val reviewId = uid
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId/${FirebaseBackend.COLLECTION_REVIEWS}/$reviewId"
        val revRef = firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .collection(FirebaseBackend.COLLECTION_REVIEWS)
            .document(reviewId)
        revRef.get().addOnSuccessListener { existing ->
            if (existing.exists()) {
                revRef.update(
                    mapOf(
                        "stars" to review.stars.coerceIn(1, 5),
                        "text" to review.text.take(500)
                    )
                ).addOnFailureListener { err ->
                    _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
                }
            } else {
                firestore.collection(FirebaseBackend.COLLECTION_USERS)
                    .document(uid)
                    .get()
                    .addOnSuccessListener { userDoc ->
                        val verifiedAuthor = userDoc.getString("displayName")
                            ?.takeIf { it.isNotBlank() }
                            ?: review.author.take(100)
                        val payload = hashMapOf<String, Any>(
                            "id" to reviewId,
                            "authorId" to uid,
                            "author" to verifiedAuthor,
                            "stars" to review.stars.coerceIn(1, 5),
                            "text" to review.text.take(500),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        revRef.set(payload)
                            .addOnFailureListener { err ->
                                _syncError.value = FirebaseBackend.formatFirestoreError("create", path, err)
                            }
                    }
                    .addOnFailureListener { err ->
                        _syncError.value = FirebaseBackend.formatFirestoreError(
                            "get",
                            "${FirebaseBackend.COLLECTION_USERS}/$uid",
                            err
                        )
                    }
            }
        }.addOnFailureListener { err ->
            _syncError.value = FirebaseBackend.formatFirestoreError("get", path, err)
        }
    }

    fun bindAdmin(enabled: Boolean) {
        val canBind = enabled && boundUid != null && db != null
        if (canBind == isAdminBound && canBind) return
        detachAdminListeners()
        isAdminBound = canBind
        if (!canBind) return

        val firestore = db ?: return
        adminUsersListener = firestore.collection(FirebaseBackend.COLLECTION_USERS)
            .limit(200)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "list",
                        path = FirebaseBackend.COLLECTION_USERS,
                        error = error
                    )
                    return@addSnapshotListener
                }
                _allUsers.value = snapshot?.documents.orEmpty().map { doc ->
                    val saved = (doc.get("savedWorkerIds") as? List<*>).orEmpty()
                    UserAccountSummary(
                        uid = doc.getString("uid") ?: doc.id,
                        displayName = doc.getString("displayName") ?: "User",
                        contact = doc.getString("contact") ?: "",
                        authMethod = doc.getString("authMethod") ?: "GMAIL",
                        savedCount = saved.size
                    )
                }.sortedBy { it.displayName.lowercase() }
            }

        adminBookingsListener = firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .limit(200)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError(
                        operationType = "list",
                        path = FirebaseBackend.COLLECTION_BOOKINGS,
                        error = error
                    )
                    return@addSnapshotListener
                }
                _allBookings.value = snapshot?.documents.orEmpty()
                    .mapNotNull(::docToBooking)
                    .sortedByDescending { it.id }
            }
    }

    fun adminObserveWorkerReviews(workerId: String?) {
        if (workerId == observedAdminReviewWorkerId) return
        adminReviewListener?.remove()
        adminReviewListener = null
        observedAdminReviewWorkerId = workerId
        _adminReviews.value = emptyList()

        if (!isAdminBound || workerId.isNullOrBlank() || db == null) return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId/${FirebaseBackend.COLLECTION_REVIEWS}"
        adminReviewListener = db.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .collection(FirebaseBackend.COLLECTION_REVIEWS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncError.value = FirebaseBackend.formatFirestoreError("list", path, error)
                    return@addSnapshotListener
                }
                _adminReviews.value = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val author = doc.getString("author") ?: return@mapNotNull null
                    AdminReviewItem(
                        id = doc.getString("id") ?: doc.id,
                        authorId = doc.getString("authorId") ?: "",
                        author = author,
                        stars = (doc.getLong("stars") ?: 5L).toInt().coerceIn(1, 5),
                        text = doc.getString("text") ?: ""
                    )
                }
            }
    }

    fun adminToggleWorkerVerified(workerId: String, verified: Boolean) {
        if (!isAdminBound || boundUid == null) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId"
        val current = _state.value
        updateAndPersist(
            current.copy(workers = current.workers.map { w ->
                if (w.id == workerId) w.copy(verified = verified) else w
            })
        )
        firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .update(
                mapOf(
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun adminToggleWorkerAvailability(workerId: String, availableNow: Boolean) {
        if (!isAdminBound || boundUid == null) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId"
        val current = _state.value
        updateAndPersist(
            current.copy(workers = current.workers.map { w ->
                if (w.id == workerId) w.copy(availableNow = availableNow) else w
            })
        )
        firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .update(
                mapOf(
                    "availableNow" to availableNow,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun adminUpdateWorkerRate(workerId: String, newRate: Int) {
        if (!isAdminBound || boundUid == null) return
        val safeRate = newRate.coerceIn(1, 100_000)
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId"
        val current = _state.value
        updateAndPersist(
            current.copy(workers = current.workers.map { w ->
                if (w.id == workerId) w.copy(rate = safeRate) else w
            })
        )
        firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .update(
                mapOf(
                    "rate" to safeRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun adminDeleteWorker(workerId: String) {
        if (!isAdminBound || boundUid == null) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId"
        val current = _state.value
        updateAndPersist(
            current.copy(
                workers = current.workers.filterNot { it.id == workerId },
                savedIds = current.savedIds - workerId
            )
        )
        firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .delete()
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("delete", path, err)
            }
    }

    fun adminDeleteReview(workerId: String, reviewId: String) {
        if (!isAdminBound || boundUid == null) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_WORKERS}/$workerId/${FirebaseBackend.COLLECTION_REVIEWS}/$reviewId"
        _adminReviews.value = _adminReviews.value.filterNot { it.id == reviewId }
        firestore.collection(FirebaseBackend.COLLECTION_WORKERS)
            .document(workerId)
            .collection(FirebaseBackend.COLLECTION_REVIEWS)
            .document(reviewId)
            .delete()
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("delete", path, err)
            }
    }

    fun adminUpdateBookingFeeStatus(bookingId: String, newFeeStatus: String) {
        if (!isAdminBound || boundUid == null) return
        if (newFeeStatus !in setOf("Fee Pending", "Payment Claimed", "Paid ₹2")) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_BOOKINGS}/$bookingId"
        _allBookings.value = _allBookings.value.map { b ->
            if (b.id == bookingId) b.copy(feeStatus = newFeeStatus) else b
        }
        firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .document(bookingId)
            .update(mapOf("feeStatus" to newFeeStatus))
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun adminUpdateBookingStatus(bookingId: String, newStatus: String) {
        if (!isAdminBound || boundUid == null) return
        if (newStatus !in setOf("Requested", "Confirmed", "Completed", "Cancelled")) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_BOOKINGS}/$bookingId"
        val currentTarget = _allBookings.value.firstOrNull { it.id == bookingId }
        val nextApproval = when {
            currentTarget?.status == "Requested" && newStatus == "Confirmed" -> "Approved"
            currentTarget?.status == "Requested" && newStatus == "Cancelled" -> "Declined"
            else -> currentTarget?.approvalStatus
        }
        _allBookings.value = _allBookings.value.map { b ->
            if (b.id == bookingId) b.copy(status = newStatus, approvalStatus = nextApproval ?: b.approvalStatus) else b
        }
        val updates = mutableMapOf<String, Any>("status" to newStatus)
        if (nextApproval != null && currentTarget != null && nextApproval != currentTarget.approvalStatus) {
            updates["approvalStatus"] = nextApproval
        }
        firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .document(bookingId)
            .update(updates)
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("update", path, err)
            }
    }

    fun adminDeleteBooking(bookingId: String) {
        if (!isAdminBound || boundUid == null) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_BOOKINGS}/$bookingId"
        _allBookings.value = _allBookings.value.filterNot { it.id == bookingId }
        firestore.collection(FirebaseBackend.COLLECTION_BOOKINGS)
            .document(bookingId)
            .delete()
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("delete", path, err)
            }
    }

    fun adminDeleteUser(userId: String) {
        if (!isAdminBound || boundUid == null || userId == boundUid) return
        val firestore = db ?: return
        val path = "${FirebaseBackend.COLLECTION_USERS}/$userId"
        _allUsers.value = _allUsers.value.filterNot { it.uid == userId }
        firestore.collection(FirebaseBackend.COLLECTION_USERS)
            .document(userId)
            .delete()
            .addOnFailureListener { err ->
                _syncError.value = FirebaseBackend.formatFirestoreError("delete", path, err)
            }
    }

    fun release() {
        detachListeners()
    }

    private fun detachAdminListeners() {
        adminUsersListener?.remove()
        adminUsersListener = null
        adminBookingsListener?.remove()
        adminBookingsListener = null
        adminReviewListener?.remove()
        adminReviewListener = null
        observedAdminReviewWorkerId = null
        isAdminBound = false
        _allUsers.value = emptyList()
        _allBookings.value = emptyList()
        _adminReviews.value = emptyList()
    }

    private fun detachListeners() {
        detachAdminListeners()
        workersListener?.remove()
        workersListener = null
        userListener?.remove()
        userListener = null
        customerBookingsListener?.remove()
        customerBookingsListener = null
        ownerBookingsListener?.remove()
        ownerBookingsListener = null
        reviewListener?.remove()
        reviewListener = null
        observedReviewWorkerId = null
        remoteCustomerBookings = emptyList()
        remoteOwnerBookings = emptyList()
    }

    private fun mergeAndPersistBookings() {
        val merged = (remoteCustomerBookings + remoteOwnerBookings)
            .distinctBy { it.id }
            .sortedByDescending { it.id }
        updateAndPersist(_state.value.copy(bookings = merged))
    }

    private fun computeEffectiveRating(baseRating: Double, jobsDone: Int, reviews: List<Review>): Double {
        if (reviews.isEmpty()) return baseRating.coerceIn(0.0, 5.0)
        val total = reviews.sumOf { it.stars }.toDouble()
        val avg = total / reviews.size
        return if (jobsDone <= 0) avg.coerceIn(0.0, 5.0)
        else ((avg * reviews.size + baseRating * jobsDone) / (reviews.size + jobsDone)).coerceIn(0.0, 5.0)
    }

    private fun docToWorker(doc: DocumentSnapshot, currentUid: String): WorkerProfile? {
        val id = doc.getString("id") ?: doc.id
        val name = doc.getString("name") ?: return null
        val ownerId = doc.getString("ownerId") ?: ""
        val trade = runCatching { Trade.valueOf(doc.getString("trade") ?: "") }
            .getOrDefault(Trade.OTHER)
        val customTrade = doc.getString("customTrade")?.trim().orEmpty()
        val languages = (doc.get("languages") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val skills = (doc.get("skills") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val serviceModes = (doc.get("serviceModes") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val workingDays = (doc.get("workingDays") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val repairTypes = (doc.get("repairTypes") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return WorkerProfile(
            id = id,
            name = name,
            trade = trade,
            customTrade = customTrade,
            city = doc.getString("city") ?: "",
            area = doc.getString("area") ?: "Local Area",
            yearsExp = (doc.getLong("yearsExp") ?: 1L).toInt(),
            rate = (doc.getLong("rate") ?: trade.baseRate.toLong()).toInt(),
            phone = doc.getString("phone") ?: "",
            languages = languages,
            skills = skills,
            bio = doc.getString("bio") ?: "",
            availableNow = doc.getBoolean("availableNow") ?: true,
            verified = doc.getBoolean("verified") ?: false,
            rating = doc.getDouble("rating") ?: 5.0,
            jobsDone = (doc.getLong("jobsDone") ?: 0L).toInt(),
            responseMins = (doc.getLong("responseMins") ?: 15L).toInt(),
            helpedBy = doc.getString("helpedBy")?.takeIf { it.isNotBlank() },
            createdByUser = ownerId == currentUid,
            ownerId = ownerId,
            photoBase64 = doc.getString("photoBase64") ?: "",
            reviews = emptyList(),
            whatsappPhone = doc.getString("whatsappPhone") ?: "",
            craftCategory = doc.getString("craftCategory") ?: "",
            serviceModes = serviceModes,
            workingDays = workingDays,
            workingHours = doc.getString("workingHours") ?: "",
            serviceRadius = doc.getString("serviceRadius") ?: "",
            acceptsRepair = doc.getBoolean("acceptsRepair") ?: false,
            repairTypes = repairTypes,
            ownTools = doc.getBoolean("ownTools") ?: true,
            offersWarranty = doc.getBoolean("offersWarranty") ?: false,
            freeEstimate = doc.getBoolean("freeEstimate") ?: false,
            approvalChannel = doc.getString("approvalChannel") ?: "WhatsApp"
        )
    }

    private fun docToBooking(doc: DocumentSnapshot): BookingRequest? {
        val id = doc.getString("id") ?: doc.id
        val workerId = doc.getString("workerId") ?: return null
        val trade = runCatching { Trade.valueOf(doc.getString("trade") ?: "") }
            .getOrDefault(Trade.OTHER)
        val customTrade = doc.getString("customTrade")?.trim().orEmpty()
        val platformFee = (doc.getLong("platformFeeInr") ?: 2L).toInt()
        val budget = (doc.getLong("budget") ?: 0L).toInt()
        return BookingRequest(
            id = id,
            workerId = workerId,
            workerName = doc.getString("workerName") ?: "",
            trade = trade,
            customTrade = customTrade,
            note = doc.getString("note") ?: "",
            budget = budget,
            status = doc.getString("status") ?: "Requested",
            createdAt = doc.getString("createdAt") ?: "",
            platformFeeInr = platformFee,
            feeStatus = doc.getString("feeStatus") ?: "Fee Pending",
            upiTxnRef = doc.getString("upiTxnRef") ?: "",
            customerId = doc.getString("customerId") ?: "",
            workerOwnerId = doc.getString("workerOwnerId") ?: "",
            bookingType = doc.getString("bookingType") ?: "Service",
            repairCategory = doc.getString("repairCategory") ?: "",
            urgency = doc.getString("urgency") ?: "Normal",
            preferredDateTime = doc.getString("preferredDateTime") ?: "",
            serviceAddress = doc.getString("serviceAddress") ?: "",
            customerPhone = doc.getString("customerPhone") ?: "",
            paymentMode = doc.getString("paymentMode") ?: "Platform Fee ₹2",
            paymentAmountInr = (doc.getLong("paymentAmountInr") ?: platformFee.toLong()).toInt(),
            approvalStatus = doc.getString("approvalStatus") ?: "Pending Approval"
        )
    }

    private fun updateAndPersist(newState: KaushalIqState) {
        _state.value = newState
        runCatching {
            storageFile.writeText(encodeState(newState).toString())
        }
    }

    private fun loadFromDisk(): KaushalIqState {
        return runCatching {
            if (!storageFile.exists()) return KaushalIqState()
            val root = JSONObject(storageFile.readText())
            val workers = decodeWorkers(root.optJSONArray("workers"))
            val savedArr = root.optJSONArray("savedIds") ?: JSONArray()
            val saved = buildSet {
                for (i in 0 until savedArr.length()) add(savedArr.optString(i))
            }
            val bookings = decodeBookings(root.optJSONArray("bookings"))
            KaushalIqState(workers = workers, savedIds = saved, bookings = bookings)
        }.getOrElse { KaushalIqState() }
    }

    private fun encodeState(state: KaushalIqState): JSONObject {
        return JSONObject().apply {
            put("workers", JSONArray().apply {
                state.workers.forEach { w -> put(encodeWorker(w)) }
            })
            put("savedIds", JSONArray(state.savedIds.toList()))
            put("bookings", JSONArray().apply {
                state.bookings.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("workerId", b.workerId)
                        put("workerName", b.workerName)
                        put("trade", b.trade.name)
                        put("customTrade", b.customTrade)
                        put("note", b.note)
                        put("budget", b.budget)
                        put("status", b.status)
                        put("createdAt", b.createdAt)
                        put("platformFeeInr", b.platformFeeInr)
                        put("feeStatus", b.feeStatus)
                        put("upiTxnRef", b.upiTxnRef)
                        put("customerId", b.customerId)
                        put("workerOwnerId", b.workerOwnerId)
                        put("bookingType", b.bookingType)
                        put("repairCategory", b.repairCategory)
                        put("urgency", b.urgency)
                        put("preferredDateTime", b.preferredDateTime)
                        put("serviceAddress", b.serviceAddress)
                        put("customerPhone", b.customerPhone)
                        put("paymentMode", b.paymentMode)
                        put("paymentAmountInr", b.paymentAmountInr)
                        put("approvalStatus", b.approvalStatus)
                    })
                }
            })
        }
    }

    private fun encodeWorker(w: WorkerProfile): JSONObject = JSONObject().apply {
        put("id", w.id)
        put("name", w.name)
        put("trade", w.trade.name)
        put("customTrade", w.customTrade)
        put("city", w.city)
        put("area", w.area)
        put("yearsExp", w.yearsExp)
        put("rate", w.rate)
        put("phone", w.phone)
        put("languages", JSONArray(w.languages))
        put("skills", JSONArray(w.skills))
        put("bio", w.bio)
        put("availableNow", w.availableNow)
        put("verified", w.verified)
        put("rating", w.rating)
        put("jobsDone", w.jobsDone)
        put("responseMins", w.responseMins)
        put("helpedBy", w.helpedBy ?: JSONObject.NULL)
        put("createdByUser", w.createdByUser)
        put("ownerId", w.ownerId)
        put("photoBase64", w.photoBase64)
        put("whatsappPhone", w.whatsappPhone)
        put("craftCategory", w.craftCategory)
        put("serviceModes", JSONArray(w.serviceModes))
        put("workingDays", JSONArray(w.workingDays))
        put("workingHours", w.workingHours)
        put("serviceRadius", w.serviceRadius)
        put("acceptsRepair", w.acceptsRepair)
        put("repairTypes", JSONArray(w.repairTypes))
        put("ownTools", w.ownTools)
        put("offersWarranty", w.offersWarranty)
        put("freeEstimate", w.freeEstimate)
        put("approvalChannel", w.approvalChannel)
        put("reviews", JSONArray().apply {
            w.reviews.forEach { r ->
                put(JSONObject().apply {
                    put("author", r.author)
                    put("stars", r.stars)
                    put("text", r.text)
                })
            }
        })
    }

    private fun decodeWorkers(arr: JSONArray?): List<WorkerProfile> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val trade = runCatching { Trade.valueOf(o.optString("trade")) }.getOrDefault(Trade.OTHER)
                add(
                    WorkerProfile(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        trade = trade,
                        customTrade = o.optString("customTrade", ""),
                        city = o.optString("city"),
                        area = o.optString("area", "Local Area"),
                        yearsExp = o.optInt("yearsExp", 1),
                        rate = o.optInt("rate", trade.baseRate),
                        phone = o.optString("phone"),
                        languages = decodeStrings(o.optJSONArray("languages")),
                        skills = decodeStrings(o.optJSONArray("skills")),
                        bio = o.optString("bio"),
                        availableNow = o.optBoolean("availableNow", true),
                        verified = o.optBoolean("verified", false),
                        rating = o.optDouble("rating", 5.0),
                        jobsDone = o.optInt("jobsDone", 0),
                        responseMins = o.optInt("responseMins", 15),
                        helpedBy = o.optString("helpedBy").takeIf { it.isNotBlank() && it != "null" },
                        createdByUser = o.optBoolean("createdByUser", false),
                        ownerId = o.optString("ownerId", ""),
                        photoBase64 = o.optString("photoBase64", ""),
                        reviews = decodeReviews(o.optJSONArray("reviews")),
                        whatsappPhone = o.optString("whatsappPhone", ""),
                        craftCategory = o.optString("craftCategory", ""),
                        serviceModes = decodeStrings(o.optJSONArray("serviceModes")),
                        workingDays = decodeStrings(o.optJSONArray("workingDays")),
                        workingHours = o.optString("workingHours", ""),
                        serviceRadius = o.optString("serviceRadius", ""),
                        acceptsRepair = o.optBoolean("acceptsRepair", false),
                        repairTypes = decodeStrings(o.optJSONArray("repairTypes")),
                        ownTools = o.optBoolean("ownTools", true),
                        offersWarranty = o.optBoolean("offersWarranty", false),
                        freeEstimate = o.optBoolean("freeEstimate", false),
                        approvalChannel = o.optString("approvalChannel", "WhatsApp")
                    )
                )
            }
        }
    }

    private fun decodeBookings(arr: JSONArray?): List<BookingRequest> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val trade = runCatching { Trade.valueOf(o.optString("trade")) }.getOrDefault(Trade.OTHER)
                val platformFee = o.optInt("platformFeeInr", 2)
                add(
                    BookingRequest(
                        id = o.optString("id"),
                        workerId = o.optString("workerId"),
                        workerName = o.optString("workerName"),
                        trade = trade,
                        customTrade = o.optString("customTrade", ""),
                        note = o.optString("note"),
                        budget = o.optInt("budget"),
                        status = o.optString("status"),
                        createdAt = o.optString("createdAt"),
                        platformFeeInr = platformFee,
                        feeStatus = o.optString("feeStatus", "Fee Pending"),
                        upiTxnRef = o.optString("upiTxnRef", ""),
                        customerId = o.optString("customerId", ""),
                        workerOwnerId = o.optString("workerOwnerId", ""),
                        bookingType = o.optString("bookingType", "Service"),
                        repairCategory = o.optString("repairCategory", ""),
                        urgency = o.optString("urgency", "Normal"),
                        preferredDateTime = o.optString("preferredDateTime", ""),
                        serviceAddress = o.optString("serviceAddress", ""),
                        customerPhone = o.optString("customerPhone", ""),
                        paymentMode = o.optString("paymentMode", "Platform Fee ₹2"),
                        paymentAmountInr = o.optInt("paymentAmountInr", platformFee),
                        approvalStatus = o.optString("approvalStatus", "Pending Approval")
                    )
                )
            }
        }
    }

    private fun decodeReviews(arr: JSONArray?): List<Review> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(Review(o.optString("author"), o.optInt("stars", 5), o.optString("text")))
            }
        }
    }

    private fun decodeStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i)
                if (v.isNotBlank()) add(v)
            }
        }
    }

    private fun normalizePhone(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.trim()
        val normalizedPlus = if (filtered.startsWith("+")) {
            "+" + filtered.drop(1).replace("+", "")
        } else {
            filtered.replace("+", "")
        }
        val trimmed = normalizedPlus.take(20)
        return if (trimmed.count(Char::isDigit) >= 7) trimmed else ""
    }
}
