package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.data.model.LedgerEntry
import com.playqwink.free.data.model.UserAccount
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class UserRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase
) {
    fun currentUid(): String? = auth.currentUser?.uid

    fun observeCurrentUser(): Flow<UserAccount?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val ref = db.getReference("users/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(UserAccount::class.java)?.copy(uid = uid)
                trySend(user)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeLedger(limit: Int = 100): Flow<List<LedgerEntry>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = db.getReference("ledger/$uid").orderByChild("timestamp").limitToLast(limit)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { child ->
                    child.getValue(LedgerEntry::class.java)?.copy(id = child.key.orEmpty())
                }.sortedByDescending { it.timestamp }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    suspend fun creditCoins(
        uid: String,
        amount: Long,
        category: String,
        title: String,
        note: String = ""
    ): Result<Long> {
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val userRef = db.getReference("users/$uid")
        val newBalance = runBalanceTransaction(userRef, amount)
            ?: return Result.failure(IllegalStateException("Balance transaction failed"))

        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayKey()
        val statsRef = userRef.child("stats")
        val statsSnap = statsRef.get().await()
        val prevTotal = statsSnap.child("totalEarned").getValue(Long::class.java) ?: 0L
        val prevTodayKey = statsSnap.child("todayKey").getValue(String::class.java).orEmpty()
        val prevTodayEarned = if (prevTodayKey == today) {
            statsSnap.child("todayEarned").getValue(Long::class.java) ?: 0L
        } else 0L

        statsRef.updateChildren(
            mapOf(
                "totalEarned" to (prevTotal + amount),
                "todayEarned" to (prevTodayEarned + amount),
                "todayKey" to today
            )
        ).await()

        val ledgerRef = db.getReference("ledger/$uid").push()
        ledgerRef.setValue(
            LedgerEntry(
                id = ledgerRef.key.orEmpty(),
                type = "credit",
                category = category,
                amount = amount,
                title = title,
                note = note,
                timestamp = now
            )
        ).await()

        val profileSnap = userRef.child("profile").get().await()
        val name = profileSnap.child("name").getValue(String::class.java).orEmpty()
        val photo = profileSnap.child("photoUrl").getValue(String::class.java).orEmpty()
        listOf("daily", "weekly", "allTime").forEach { period ->
            val lbRef = db.getReference("leaderboard/$period/$uid")
            val prevLb = lbRef.child("coins").get().await().getValue(Long::class.java) ?: 0L
            lbRef.updateChildren(
                mapOf(
                    "uid" to uid,
                    "name" to name,
                    "photoUrl" to photo,
                    "coins" to (prevLb + amount)
                )
            )
        }

        return Result.success(newBalance)
    }

    suspend fun debitCoins(
        uid: String,
        amount: Long,
        category: String,
        title: String,
        note: String = ""
    ): Result<Long> {
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val userRef = db.getReference("users/$uid")
        val newBalance = runBalanceTransaction(userRef, -amount)
            ?: return Result.failure(IllegalStateException("Insufficient balance"))

        val ledgerRef = db.getReference("ledger/$uid").push()
        ledgerRef.setValue(
            LedgerEntry(
                id = ledgerRef.key.orEmpty(),
                type = "debit",
                category = category,
                amount = amount,
                title = title,
                note = note,
                timestamp = System.currentTimeMillis()
            )
        ).await()
        return Result.success(newBalance)
    }

    private suspend fun runBalanceTransaction(
        userRef: com.google.firebase.database.DatabaseReference,
        delta: Long
    ): Long? = suspendCancellableCoroutine { cont ->
        userRef.child("balance").runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                val current = currentData.getValue(Long::class.java) ?: 0L
                val next = current + delta
                if (next < 0L) return Transaction.abort()
                currentData.value = next
                return Transaction.success(currentData)
            }

            override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                currentData: DataSnapshot?
            ) {
                if (error == null && committed) {
                    cont.resume(currentData?.getValue(Long::class.java) ?: 0L)
                } else {
                    cont.resume(null)
                }
            }
        })
    }

    suspend fun clearOldHistory(olderThanDays: Int): Result<Int> = runCatching {
        val uid = currentUid() ?: error("Not signed in")
        val cutoff = System.currentTimeMillis() - olderThanDays.toLong() * 86_400_000L
        val snap = db.getReference("ledger/$uid").get().await()
        var deleted = 0
        snap.children.forEach { child ->
            val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
            if (ts < cutoff) {
                child.ref.removeValue().await()
                deleted++
            }
        }
        deleted
    }

    suspend fun submitDeletionRequest(reason: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        db.getReference("deletionRequests/${user.uid}").setValue(
            mapOf(
                "uid" to user.uid,
                "email" to user.email.orEmpty(),
                "name" to user.displayName.orEmpty(),
                "reason" to reason.trim(),
                "status" to "pending",
                "createdAt" to System.currentTimeMillis()
            )
        ).await()
    }
}
