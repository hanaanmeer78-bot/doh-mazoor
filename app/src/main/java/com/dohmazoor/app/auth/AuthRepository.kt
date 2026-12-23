package com.dohmazoor.app.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.dohmazoor.app.R
import com.dohmazoor.app.data.FirebaseBackend
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.io.File

/**
 * Firebase-backed authentication repository supporting:
 * 1) Live Google Sign-In via Android Credential Manager + Firebase Auth
 * 2) Offline Guest browsing (local-only, unauthenticated in Firebase)
 */
class AuthRepository(private val context: Context) {

    private val sessionFile = File(context.filesDir, "doh_mazoor_auth.json")
    private val auth: FirebaseAuth? = runCatching { FirebaseBackend.auth }.getOrNull()

    private val _session = MutableStateFlow(resolveInitialSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            val mapped = mapFirebaseUser(user)
            saveSession(mapped)
        }
    }

    init {
        auth?.addAuthStateListener(authListener)
    }

    fun release() {
        auth?.removeAuthStateListener(authListener)
    }

    suspend fun signInWithGoogle(activity: Activity): AuthResult {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Auth is not initialized on this device.")
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = firebaseAuth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return AuthResult.Error("Google sign-in returned no user account.")
                val mapped = mapFirebaseUser(user, fallbackName = googleCred.displayName)
                syncUserDocument(user, mapped.displayName, mapped.contact)
                saveSession(mapped)
                AuthResult.Success(mapped)
            } else {
                AuthResult.Error("Unexpected credential type received from Google Sign-In.")
            }
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Error("Google Sign-In was cancelled.")
        } catch (e: GetCredentialException) {
            val detail = e.message ?: "Google Sign-In failed."
            AuthResult.Error(
                if (detail.contains("DEVELOPER_ERROR", ignoreCase = true) || detail.contains("10")) {
                    "Google Sign-In needs this build's SHA-1 fingerprint added in Firebase Console."
                } else {
                    detail
                }
            )
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Could not complete Google Sign-In.")
        }
    }

    fun continueAsGuest(): UserSession {
        val guest = UserSession(
            userId = "guest",
            displayName = "Guest",
            contact = "Offline Guest Mode",
            method = AuthMethod.GUEST,
            verifiedAtMillis = System.currentTimeMillis(),
            firebaseBacked = false
        )
        saveSession(guest)
        return guest
    }

    suspend fun signOut() {
        runCatching { auth?.signOut() }
        runCatching {
            CredentialManager.create(context)
                .clearCredentialState(ClearCredentialStateRequest())
        }
        _session.value = null
        runCatching { if (sessionFile.exists()) sessionFile.delete() }
    }

    private suspend fun syncUserDocument(
        user: FirebaseUser,
        displayName: String,
        contact: String
    ) {
        val path = "${FirebaseBackend.COLLECTION_USERS}/${user.uid}"
        runCatching {
            val ref = FirebaseBackend.firestore
                .collection(FirebaseBackend.COLLECTION_USERS)
                .document(user.uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val doc = hashMapOf(
                    "uid" to user.uid,
                    "displayName" to displayName.take(100),
                    "contact" to contact.take(254),
                    "authMethod" to AuthMethod.GMAIL.name,
                    "savedWorkerIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(doc).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "displayName" to displayName.take(100),
                    "contact" to contact.take(254),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
        }.onFailure { err ->
            FirebaseBackend.formatFirestoreError("write", path, err)
        }
    }

    private fun mapFirebaseUser(user: FirebaseUser, fallbackName: String? = null): UserSession {
        val contact = user.email?.takeIf { it.isNotBlank() } ?: user.uid
        val name = user.displayName
            ?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: if (!user.email.isNullOrBlank()) AuthValidator.defaultNameFromEmail(user.email!!)
            else "DOH MAZOOR User"
        return UserSession(
            userId = user.uid,
            displayName = name,
            contact = contact,
            method = AuthMethod.GMAIL,
            verifiedAtMillis = System.currentTimeMillis(),
            firebaseBacked = true,
            emailVerified = user.isEmailVerified
        )
    }

    private fun resolveInitialSession(): UserSession? {
        val liveUser = runCatching { auth?.currentUser }.getOrNull()
        if (liveUser != null) return mapFirebaseUser(liveUser)
        val cached = loadSession()
        // Only restore cached GUEST session automatically; real signed-in sessions come from Firebase Auth.
        return cached?.takeIf { it.method == AuthMethod.GUEST }
    }

    private fun saveSession(user: UserSession) {
        _session.value = user
        runCatching {
            val obj = JSONObject().apply {
                put("userId", user.userId)
                put("displayName", user.displayName)
                put("contact", user.contact)
                put("method", user.method.name)
                put("verifiedAtMillis", user.verifiedAtMillis)
                put("firebaseBacked", user.firebaseBacked)
            }
            sessionFile.writeText(obj.toString())
        }
    }

    private fun loadSession(): UserSession? {
        return runCatching {
            if (!sessionFile.exists()) return null
            val o = JSONObject(sessionFile.readText())
            val method = runCatching { AuthMethod.valueOf(o.optString("method")) }
                .getOrDefault(AuthMethod.GUEST)
            UserSession(
                userId = o.optString("userId"),
                displayName = o.optString("displayName"),
                contact = o.optString("contact"),
                method = method,
                verifiedAtMillis = o.optLong("verifiedAtMillis", 0L),
                firebaseBacked = o.optBoolean("firebaseBacked", false)
            )
        }.getOrNull()
    }
}
