package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.data.model.PromoCodeItem
import com.playqwink.free.data.model.RedeemedPromoRecord
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class PromoRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val userRepo: UserRepository
) {
    fun observeMyRedeemedCodes(): Flow<List<RedeemedPromoRecord>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("ledger/$uid").orderByChild("category").equalTo("promo")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { child ->
                    val note = child.child("note").getValue(String::class.java).orEmpty()
                    val coins = child.child("amount").getValue(Long::class.java) ?: 0L
                    val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    if (note.isBlank()) null else RedeemedPromoRecord(note, coins, ts)
                }.sortedByDescending { it.redeemedAt }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun redeemCode(rawCode: String): Result<Long> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val code = rawCode.trim().uppercase()
        if (code.isBlank()) error("Enter a promo code")

        val promoRef = db.getReference("promoCodes/$code")
        val promoSnap = promoRef.get().await()
        if (!promoSnap.exists()) error("Invalid promo code")

        val promo = promoSnap.getValue(PromoCodeItem::class.java) ?: error("Invalid promo code")
        if (!promo.active) error("This promo code has been revoked")
        if (promo.expiresAt > 0L && System.currentTimeMillis() > promo.expiresAt) {
            error("This promo code has expired")
        }

        val useRef = db.getReference("promoUse/$code/$uid")
        if (useRef.get().await().exists()) error("You have already redeemed this code")

        val incremented = suspendCancellableCoroutine { cont ->
            promoRef.child("usedCount").runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val used = currentData.getValue(Int::class.java) ?: 0
                    if (used >= promo.totalUsersAllowed) return Transaction.abort()
                    currentData.value = used + 1
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, data: DataSnapshot?) {
                    cont.resume(error == null && committed)
                }
            })
        }
        if (!incremented) error("Promo code usage limit reached")

        useRef.setValue(
            mapOf("uid" to uid, "redeemedAt" to System.currentTimeMillis(), "coins" to promo.rewardCoins)
        ).await()

        userRepo.creditCoins(
            uid = uid,
            amount = promo.rewardCoins,
            category = "promo",
            title = "Promo Code: $code",
            note = code
        ).getOrThrow()

        promo.rewardCoins
    }
}
