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
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Firebase-backed authentication repository supporting:
 * 1) Live Google Sign-In via Android Credential Manager + Firebase Auth
 * 2) Live Indian (+91) Phone OTP via Firebase PhoneAuthProvider (when enabled in Firebase Console)
 * 3) Offline Guest browsing (local-only, unauthenticated in Firebase)
 */
class AuthRepository(private val context: Context) {

    private val sessionFile = File(context.filesDir, "doh_mazoor_auth.json")
    private val auth: FirebaseAuth? = runCatching { FirebaseBackend.auth }.getOrNull()

    private val _session = MutableStateFlow(resolveInitialSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private var pendingVerificationId: String? = null
    private var pendingResendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var pendingPhoneNumber: String? = null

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
                syncUserDocument(user, mapped.displayName, mapped.contact, AuthMethod.GMAIL)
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

    fun requestPhoneOtp(
        activity: Activity,
        rawPhone: String,
        displayName: String,
        onCodeSent: (normalizedPhone: String) -> Unit,
        onAutoVerified: (UserSession) -> Unit,
        onError: (String) -> Unit
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onError("Firebase Auth is not initialized.")
            return
        }
        val normalized = AuthValidator.normalizeIndianPhone(rawPhone)
        if (normalized == null) {
            onError("Enter a valid 10-digit Indian mobile number (starts with 6–9).")
            return
        }
        pendingPhoneNumber = normalized

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                firebaseAuth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        val user = result.user
                        if (user != null) {
                            val name = displayName.trim().ifBlank { "User ${normalized.takeLast(4)}" }
                            updateFirebaseDisplayNameIfBlank(user, name)
                            val mapped = UserSession(
                                userId = user.uid,
                                displayName = name,
                                contact = user.phoneNumber ?: normalized,
                                method = AuthMethod.PHONE,
                                verifiedAtMillis = System.currentTimeMillis()
                            )
                            syncUserDocumentAsync(user, mapped.displayName, mapped.contact, AuthMethod.PHONE)
                            saveSession(mapped)
                            onAutoVerified(mapped)
                        }
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Auto-verification failed.")
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val msg = when {
                    e is FirebaseAuthException && e.errorCode == "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Phone OTP is not enabled yet in Firebase Console. Enable Phone sign-in (and add SHA-1/SHA-256), or use Continue with Google."
                    e is FirebaseAuthException && e.errorCode == "ERROR_INVALID_PHONE_NUMBER" ->
                        "Invalid Indian mobile number."
                    e is FirebaseAuthException && e.errorCode == "ERROR_TOO_MANY_REQUESTS" ->
                        "Too many OTP requests. Please wait a moment and try again."
                    else -> e.message ?: "Could not send SMS OTP."
                }
                onError(msg)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                pendingVerificationId = verificationId
                pendingResendToken = token
                onCodeSent(normalized)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(normalized)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        pendingResendToken?.let { optionsBuilder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    }

    suspend fun verifyPhoneOtp(
        rawPhone: String,
        enteredCode: String,
        displayName: String
    ): AuthResult {
        val firebaseAuth = auth
            ?: return AuthResult.Error("Firebase Auth is not initialized.")
        val normalized = AuthValidator.normalizeIndianPhone(rawPhone)
            ?: return AuthResult.Error("Invalid phone number.")
        val verificationId = pendingVerificationId
            ?: return AuthResult.Error("Please request an SMS OTP first.")
        if (pendingPhoneNumber != null && pendingPhoneNumber != normalized) {
            return AuthResult.Error("Phone number changed — request a new OTP.")
        }
        val cleanCode = enteredCode.filter(Char::isDigit)
        if (cleanCode.length != 6) {
            return AuthResult.Error("Enter the 6-digit SMS OTP.")
        }
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val user = result.user
                ?: return AuthResult.Error("OTP verification returned no user account.")
            val name = displayName.trim()
                .ifBlank { user.displayName.orEmpty() }
                .ifBlank { "User ${normalized.takeLast(4)}" }
            updateFirebaseDisplayNameIfBlank(user, name)
            val mapped = UserSession(
                userId = user.uid,
                displayName = name,
                contact = user.phoneNumber ?: normalized,
                method = AuthMethod.PHONE,
                verifiedAtMillis = System.currentTimeMillis()
            )
            syncUserDocument(user, mapped.displayName, mapped.contact, AuthMethod.PHONE)
            pendingVerificationId = null
            pendingResendToken = null
            pendingPhoneNumber = null
            saveSession(mapped)
            AuthResult.Success(mapped)
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Incorrect 6-digit OTP. Please check and try again.")
        }
    }

    fun signInWithPhoneEmail(
        phoneUser: PhoneEmailUser,
        displayName: String
    ): AuthResult {
        val fullPhone = phoneUser.fullPhone
        val digits = fullPhone.filter(Char::isDigit)
        if (digits.length < 7) {
            return AuthResult.Error("Invalid verified phone number.")
        }
        val name = displayName.trim().ifBlank { "User ${digits.takeLast(4)}" }
        val session = UserSession(
            userId = "pe_$digits",
            displayName = name,
            contact = fullPhone,
            method = AuthMethod.PHONE,
            verifiedAtMillis = System.currentTimeMillis(),
            firebaseBacked = false
        )
        saveSession(session)
        return AuthResult.Success(session)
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
        pendingVerificationId = null
        pendingResendToken = null
        pendingPhoneNumber = null
        runCatching { auth?.signOut() }
        runCatching {
            CredentialManager.create(context)
                .clearCredentialState(ClearCredentialStateRequest())
        }
        _session.value = null
        runCatching { if (sessionFile.exists()) sessionFile.delete() }
    }

    fun signOutImmediate() {
        pendingVerificationId = null
        pendingResendToken = null
        pendingPhoneNumber = null
        runCatching { auth?.signOut() }
        _session.value = null
        runCatching { if (sessionFile.exists()) sessionFile.delete() }
    }

    private suspend fun syncUserDocument(
        user: FirebaseUser,
        displayName: String,
        contact: String,
        method: AuthMethod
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
                    "authMethod" to method.name,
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

    private fun syncUserDocumentAsync(
        user: FirebaseUser,
        displayName: String,
        contact: String,
        method: AuthMethod
    ) {
        val ref = runCatching {
            FirebaseBackend.firestore
                .collection(FirebaseBackend.COLLECTION_USERS)
                .document(user.uid)
        }.getOrNull() ?: return

        ref.get().addOnSuccessListener { snap ->
            if (!snap.exists()) {
                ref.set(
                    hashMapOf(
                        "uid" to user.uid,
                        "displayName" to displayName.take(100),
                        "contact" to contact.take(254),
                        "authMethod" to method.name,
                        "savedWorkerIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                ref.update(
                    hashMapOf<String, Any>(
                        "displayName" to displayName.take(100),
                        "contact" to contact.take(254),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
    }

    private fun updateFirebaseDisplayNameIfBlank(user: FirebaseUser, name: String) {
        if (user.displayName.isNullOrBlank() && name.isNotBlank()) {
            runCatching {
                user.updateProfile(userProfileChangeRequest { displayName = name })
            }
        }
    }

    private fun mapFirebaseUser(user: FirebaseUser, fallbackName: String? = null): UserSession {
        val isPhone = !user.phoneNumber.isNullOrBlank() && user.email.isNullOrBlank()
        val contact = when {
            !user.email.isNullOrBlank() -> user.email!!
            !user.phoneNumber.isNullOrBlank() -> user.phoneNumber!!
            else -> user.uid
        }
        val name = user.displayName
            ?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: if (!user.email.isNullOrBlank()) AuthValidator.defaultNameFromEmail(user.email!!)
            else "User ${contact.takeLast(4)}"
        return UserSession(
            userId = user.uid,
            displayName = name,
            contact = contact,
            method = if (isPhone) AuthMethod.PHONE else AuthMethod.GMAIL,
            verifiedAtMillis = System.currentTimeMillis(),
            firebaseBacked = true
        )
    }

    private fun resolveInitialSession(): UserSession? {
        val liveUser = runCatching { auth?.currentUser }.getOrNull()
        if (liveUser != null) return mapFirebaseUser(liveUser)
        val cached = loadSession()
        // Restore local GUEST or Phone.Email sessions (firebaseBacked == false); Firebase sessions come live from SDK.
        return cached?.takeIf { !it.firebaseBacked && (it.method == AuthMethod.GUEST || it.userId.startsWith("pe_")) }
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
