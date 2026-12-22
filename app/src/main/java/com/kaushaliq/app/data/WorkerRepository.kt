package com.kaushaliq.app.data

import android.content.Context
import com.kaushaliq.app.model.BookingRequest
import com.kaushaliq.app.model.Review
import com.kaushaliq.app.model.SampleData
import com.kaushaliq.app.model.Trade
import com.kaushaliq.app.model.WorkerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class KaushalIqState(
    val workers: List<WorkerProfile> = SampleData.workers,
    val savedIds: Set<String> = setOf("w1", "w2"),
    val bookings: List<BookingRequest> = SampleData.initialBookings
)

/**
 * Local JSON-backed repository so worker profiles created for masons, barbers,
 * and others persist offline right on the device.
 */
class WorkerRepository(context: Context) {

    private val storageFile = File(context.filesDir, "kaushaliq_state.json")
    private val _state = MutableStateFlow(loadFromDisk())
    val state: StateFlow<KaushalIqState> = _state.asStateFlow()

    fun toggleSaved(workerId: String) {
        val current = _state.value
        val updated = if (workerId in current.savedIds) {
            current.savedIds - workerId
        } else {
            current.savedIds + workerId
        }
        updateAndPersist(current.copy(savedIds = updated))
    }

    fun addWorker(profile: WorkerProfile) {
        val current = _state.value
        updateAndPersist(
            current.copy(
                workers = listOf(profile) + current.workers,
                savedIds = current.savedIds + profile.id
            )
        )
    }

    fun deleteWorker(workerId: String) {
        val current = _state.value
        updateAndPersist(
            current.copy(
                workers = current.workers.filterNot { it.id == workerId },
                savedIds = current.savedIds - workerId
            )
        )
    }

    fun addBooking(booking: BookingRequest) {
        val current = _state.value
        updateAndPersist(current.copy(bookings = listOf(booking) + current.bookings))
    }

    fun addReview(workerId: String, review: Review) {
        val current = _state.value
        val updatedWorkers = current.workers.map { w ->
            if (w.id != workerId) w
            else {
                val baseJobs = w.jobsDone.coerceAtLeast(1)
                val newRating = ((w.rating * baseJobs) + review.stars) / (baseJobs + 1)
                w.copy(
                    reviews = listOf(review) + w.reviews,
                    rating = newRating.coerceAtMost(5.0)
                )
            }
        }
        updateAndPersist(current.copy(workers = updatedWorkers))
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
            if (workers.isEmpty()) return KaushalIqState()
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
                        put("note", b.note)
                        put("budget", b.budget)
                        put("status", b.status)
                        put("createdAt", b.createdAt)
                        put("platformFeeInr", b.platformFeeInr)
                        put("feeStatus", b.feeStatus)
                        put("upiTxnRef", b.upiTxnRef)
                    })
                }
            })
        }
    }

    private fun encodeWorker(w: WorkerProfile): JSONObject = JSONObject().apply {
        put("id", w.id)
        put("name", w.name)
        put("trade", w.trade.name)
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
                val trade = runCatching { Trade.valueOf(o.optString("trade")) }.getOrDefault(Trade.MASON)
                add(
                    WorkerProfile(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        trade = trade,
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
                        reviews = decodeReviews(o.optJSONArray("reviews"))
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
                val trade = runCatching { Trade.valueOf(o.optString("trade")) }.getOrDefault(Trade.MASON)
                add(
                    BookingRequest(
                        id = o.optString("id"),
                        workerId = o.optString("workerId"),
                        workerName = o.optString("workerName"),
                        trade = trade,
                        note = o.optString("note"),
                        budget = o.optInt("budget"),
                        status = o.optString("status"),
                        createdAt = o.optString("createdAt"),
                        platformFeeInr = o.optInt("platformFeeInr", 2),
                        feeStatus = o.optString("feeStatus", "Fee Pending"),
                        upiTxnRef = o.optString("upiTxnRef", "")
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
}
