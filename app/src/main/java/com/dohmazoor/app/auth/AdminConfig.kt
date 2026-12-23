package com.dohmazoor.app.auth

/**
 * Single-owner admin identity check for the DOH MAZOOR Owner Admin Panel.
 *
 * Defense-in-depth note: this client-side gate only controls UI visibility;
 * Firestore Security Rules (`firestore.rules`) independently enforce the exact same
 * verified email check (`request.auth.token.email_verified == true &&
 * request.auth.token.email == 'hanaanmeer78@gmail.com'`) on the server.
 */
object AdminConfig {
    const val OWNER_EMAIL = "hanaanmeer78@gmail.com"

    fun isOwnerEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return email.trim().equals(OWNER_EMAIL, ignoreCase = true)
    }

    fun isOwnerAdmin(session: UserSession?): Boolean {
        if (session == null) return false
        if (!session.isSignedIn || !session.firebaseBacked) return false
        if (!session.emailVerified) return false
        return session.method == AuthMethod.GMAIL && isOwnerEmail(session.contact)
    }
}
