package com.dohmazoor.app.data

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import org.json.JSONObject

/**
 * Central access point for DOH MAZOOR's Firebase services.
 * Connects specifically to the named Firestore Enterprise database `doh-mazoor-db`.
 */
object FirebaseBackend {
    const val PROJECT_ID = "sunny-backup-x4flp"
    const val DATABASE_ID = "doh-mazoor-db"
    const val COLLECTION_USERS = "users"
    const val COLLECTION_WORKERS = "workers"
    const val COLLECTION_REVIEWS = "reviews"
    const val COLLECTION_BOOKINGS = "bookings"

    private const val TAG = "DohMazoorFirebase"

    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    val firestore: FirebaseFirestore by lazy {
        val db = FirebaseFirestore.getInstance(FirebaseApp.getInstance(), DATABASE_ID)
        runCatching {
            val cache = PersistentCacheSettings.newBuilder().build()
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(cache)
                .build()
            db.firestoreSettings = settings
        }
        db
    }

    fun formatFirestoreError(
        operationType: String,
        path: String,
        error: Throwable?
    ): String {
        val user = runCatching { auth.currentUser }.getOrNull()
        val payload = JSONObject().apply {
            put("error", error?.message ?: "Unknown Firestore error")
            put("operationType", operationType)
            put("path", path)
            put("authInfo", JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
            })
        }
        val json = payload.toString()
        Log.e(TAG, "FirestoreErrorInfo: $json", error)
        return json
    }
}
