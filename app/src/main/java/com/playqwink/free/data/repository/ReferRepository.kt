package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.data.model.EconomicsConfig
import com.playqwink.free.data.model.ReferralFriend
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReferRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val userRepo: UserRepository
) {
    fun observeReferredFriends(): Flow<List<ReferralFriend>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("referrals/$uid").orderByChild("createdAt")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(ReferralFriend::class.java)?.copy(friendUid = child.key.orEmpty())
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun applyReferralCode(rawCode: String, economics: EconomicsConfig): Result<Long> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val code = rawCode.trim().uppercase()
        if (code.length < 4) error("Enter a valid referral code")

        val myRef = db.getReference("users/$uid")
        val mySnap = myRef.get().await()
        if (mySnap.child("referralLocked").getValue(Boolean::class.java) == true) {
            error("Referral option is already locked on this account")
        }
        val myCode = mySnap.child("referralCode").getValue(String::class.java).orEmpty()
        if (myCode.equals(code, ignoreCase = true)) {
            error("You cannot use your own referral code")
        }

        val querySnap = db.getReference("users")
            .orderByChild("referralCode")
            .equalTo(code)
            .limitToFirst(1)
            .get()
            .await()
        val referrerSnap = querySnap.children.firstOrNull() ?: error("Referral code not found")
        val referrerUid = referrerSnap.key ?: error("Invalid referrer")
        if (referrerUid == uid) error("Self-referral is not allowed")

        myRef.updateChildren(
            mapOf(
                "referralLocked" to true,
                "referral/referredBy" to referrerUid,
                "referral/referredByCode" to code
            )
        ).await()

        val myName = mySnap.child("profile/name").getValue(String::class.java).orEmpty()
        val myEmail = mySnap.child("profile/email").getValue(String::class.java).orEmpty()
        db.getReference("referrals/$referrerUid/$uid").setValue(
            ReferralFriend(
                friendUid = uid,
                name = myName,
                email = myEmail,
                bonusEarned = economics.referrerBonus,
                createdAt = System.currentTimeMillis()
            )
        ).await()

        val prevRefCount = referrerSnap.child("stats/totalReferrals").getValue(Long::class.java) ?: 0L
        db.getReference("users/$referrerUid/stats/totalReferrals").setValue(prevRefCount + 1).await()

        val refName = referrerSnap.child("profile/name").getValue(String::class.java).orEmpty()
        val refPhoto = referrerSnap.child("profile/photoUrl").getValue(String::class.java).orEmpty()
        listOf("daily", "weekly", "allTime").forEach { period ->
            val lbRef = db.getReference("leaderboard/$period/$referrerUid")
            val prevLbRef = lbRef.child("referrals").get().await().getValue(Long::class.java) ?: 0L
            lbRef.updateChildren(
                mapOf(
                    "uid" to referrerUid,
                    "name" to refName,
                    "photoUrl" to refPhoto,
                    "referrals" to (prevLbRef + 1L)
                )
            )
        }

        if (economics.signupBonus > 0L) {
            userRepo.creditCoins(
                uid = uid,
                amount = economics.signupBonus,
                category = "referral",
                title = "Signup Referral Bonus",
                note = code
            )
        }
        if (economics.referrerBonus > 0L) {
            userRepo.creditCoins(
                uid = referrerUid,
                amount = economics.referrerBonus,
                category = "referral",
                title = "Friend Joined ($myName)",
                note = uid
            )
        }
        economics.signupBonus
    }

    suspend fun lockReferralPermanently(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        db.getReference("users/$uid/referralLocked").setValue(true).await()
    }
}
