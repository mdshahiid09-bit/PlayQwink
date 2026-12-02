package com.playqwink.free.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.FirebaseDatabase
import com.playqwink.free.core.security.AntiCheatManager
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.PasswordMeta
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.model.UserProfileInfo
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

sealed interface SignInOutcome {
    data class Success(val isNewUser: Boolean, val needsReferralPrompt: Boolean) : SignInOutcome
    data class Blocked(val reason: String) : SignInOutcome
    data class Error(val message: String) : SignInOutcome
}

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val antiCheat: AntiCheatManager,
    private val userRepo: UserRepository
) {
    fun currentUser(): FirebaseUser? = auth.currentUser

    suspend fun signInWithGoogleToken(idToken: String, config: AppConfigState): SignInOutcome {
        if (!config.features.authEnabled) {
            return SignInOutcome.Error(config.features.authDisabledMessage)
        }
        val report = antiCheat.inspect()
        if (config.features.blockRooted && report.isRooted) {
            return SignInOutcome.Blocked("Rooted devices are not permitted.")
        }
        if (config.features.blockEmulator && report.isEmulator) {
            return SignInOutcome.Blocked("Emulators are not permitted.")
        }
        if (config.features.blockVpn && report.isVpnActive) {
            return SignInOutcome.Blocked("Please disable VPN/Proxy to continue.")
        }

        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val firebaseUser = result.user ?: return SignInOutcome.Error("Google sign-in failed.")
            val uid = firebaseUser.uid

            val userRef = db.getReference("users/$uid")
            val existingSnap = userRef.get().await()
            val isNew = !existingSnap.exists()

            if (isNew && !config.features.registrationsEnabled) {
                auth.signOut()
                return SignInOutcome.Error(config.features.registrationsDisabledMessage)
            }

            if (config.features.strictDeviceLock) {
                val lockRef = db.getReference("deviceLocks/${report.deviceHash}")
                val lockSnap = lockRef.get().await()
                val lockedUid = lockSnap.child("uid").getValue(String::class.java)
                if (!lockedUid.isNullOrBlank() && lockedUid != uid) {
                    auth.signOut()
                    return SignInOutcome.Blocked("Only one account per device is allowed on Play Qwink.")
                }
                if (lockedUid.isNullOrBlank()) {
                    lockRef.setValue(
                        mapOf("uid" to uid, "createdAt" to System.currentTimeMillis())
                    ).await()
                }
            }

            if (isNew) {
                val code = generateUniqueReferralCode(uid)
                val account = UserAccount(
                    uid = uid,
                    profile = UserProfileInfo(
                        name = firebaseUser.displayName.orEmpty().ifBlank { "Player" },
                        email = firebaseUser.email.orEmpty(),
                        photoUrl = firebaseUser.photoUrl?.toString().orEmpty()
                    ),
                    balance = 0L,
                    referralCode = code,
                    referralLocked = false,
                    deviceId = report.deviceHash,
                    flagged = report.hasFlags,
                    flagReasons = report.flagSummary(),
                    createdAt = System.currentTimeMillis()
                )
                userRef.setValue(account).await()
                SignInOutcome.Success(isNewUser = true, needsReferralPrompt = true)
            } else {
                val blocked = existingSnap.child("blocked").getValue(Boolean::class.java) ?: false
                if (blocked) {
                    val reason = existingSnap.child("blockReason").getValue(String::class.java)
                        ?: "Your account has been suspended by admin."
                    return SignInOutcome.Blocked(reason)
                }
                val referralLocked = existingSnap.child("referralLocked").getValue(Boolean::class.java) ?: true
                SignInOutcome.Success(isNewUser = false, needsReferralPrompt = !referralLocked)
            }
        } catch (e: Exception) {
            SignInOutcome.Error(e.localizedMessage ?: "Authentication failed.")
        }
    }

    private suspend fun generateUniqueReferralCode(uid: String): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return try {
            repeat(6) {
                val candidate = (1..7).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                val check = db.getReference("users")
                    .orderByChild("referralCode")
                    .equalTo(candidate)
                    .limitToFirst(1)
                    .get()
                    .await()
                if (!check.exists()) return candidate
            }
            "QW${uid.take(5).uppercase()}"
        } catch (_: Exception) {
            "QW${uid.take(5).uppercase()}"
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun sendEmailVerification(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        user.sendEmailVerification().await()
    }

    suspend fun reloadAndCheckEmailVerified(): Boolean {
        val user = auth.currentUser ?: return false
        user.reload().await()
        return user.isEmailVerified
    }

    suspend fun linkOrChangePassword(
        oldPassword: String,
        newPassword: String,
        limit: Int,
        cooldownHours: Int
    ): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        val email = user.email ?: error("No email linked")

        val metaRef = db.getReference("users/${user.uid}/passwordMeta")
        val meta = metaRef.get().await().getValue(PasswordMeta::class.java) ?: PasswordMeta()
        val now = System.currentTimeMillis()
        val windowMs = cooldownHours.toLong() * 3_600_000L
        val inWindow = (now - meta.windowStartAt) < windowMs
        if (inWindow && meta.changesInWindow >= limit) {
            val remainingMin = ((windowMs - (now - meta.windowStartAt)) / 60_000L).coerceAtLeast(1L)
            error("Password change limit reached. Try again in $remainingMin minutes.")
        }

        val hasPasswordProvider = user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
        if (hasPasswordProvider) {
            if (oldPassword.isBlank()) error("Enter your current password")
            val cred = EmailAuthProvider.getCredential(email, oldPassword)
            user.reauthenticate(cred).await()
            user.updatePassword(newPassword).await()
        } else {
            val cred = EmailAuthProvider.getCredential(email, newPassword)
            user.linkWithCredential(cred).await()
        }

        val nextMeta = if (inWindow) {
            meta.copy(changesInWindow = meta.changesInWindow + 1, lastChangedAt = now)
        } else {
            PasswordMeta(changesInWindow = 1, windowStartAt = now, lastChangedAt = now)
        }
        metaRef.setValue(nextMeta).await()
    }

    fun signOut() {
        auth.signOut()
    }
}
