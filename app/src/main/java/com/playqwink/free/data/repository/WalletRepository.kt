package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.data.model.EconomicsConfig
import com.playqwink.free.data.model.PayoutMethodsData
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.model.WithdrawalRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WalletRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val userRepo: UserRepository
) {
    fun observePayoutMethods(): Flow<PayoutMethodsData> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(PayoutMethodsData())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("payoutMethods/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(PayoutMethodsData::class.java) ?: PayoutMethodsData())
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(PayoutMethodsData())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun savePayoutMethods(data: PayoutMethodsData): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        db.getReference("payoutMethods/$uid").setValue(data).await()
    }

    fun observeWithdrawals(): Flow<List<WithdrawalRequest>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = db.getReference("withdrawals").orderByChild("uid").equalTo(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(WithdrawalRequest::class.java)?.copy(id = child.key.orEmpty())
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    suspend fun submitWithdrawal(
        user: UserAccount,
        coins: Long,
        method: String,
        payout: PayoutMethodsData,
        economics: EconomicsConfig
    ): Result<Unit> = runCatching {
        if (coins < economics.minWithdrawalCoins) {
            error("Minimum withdrawal is ${economics.minWithdrawalCoins} coins")
        }
        if (coins > economics.maxWithdrawalCoins) {
            error("Maximum withdrawal is ${economics.maxWithdrawalCoins} coins")
        }
        if (user.balance < coins) error("Insufficient coin balance")

        val existingSnap = db.getReference("withdrawals")
            .orderByChild("uid")
            .equalTo(user.uid)
            .get()
            .await()

        val todayStart = DateTimeUtils.startOfTodayMillis()
        val cooldownMs = economics.withdrawalCooldownHours.toLong() * 3_600_000L
        val now = System.currentTimeMillis()
        val existingList = existingSnap.children.mapNotNull {
            it.getValue(WithdrawalRequest::class.java)
        }
        val todayCount = existingList.count { it.createdAt >= todayStart }
        if (todayCount >= economics.dailyWithdrawalLimit) {
            error("Daily withdrawal limit (${economics.dailyWithdrawalLimit}) reached")
        }
        val latest = existingList.maxOfOrNull { it.createdAt } ?: 0L
        if (latest > 0L && (now - latest) < cooldownMs) {
            val minsLeft = ((cooldownMs - (now - latest)) / 60_000L).coerceAtLeast(1L)
            error("Please wait $minsLeft minutes before your next withdrawal")
        }

        val (masked, full) = when (method) {
            "UPI" -> {
                if (payout.upiId.isBlank()) error("Add UPI details first")
                CompactFormat.maskUpi(payout.upiId) to "${payout.upiHolderName} | ${payout.upiId}"
            }
            "BANK" -> {
                if (payout.bankAccountNumber.isBlank() || payout.bankIfsc.isBlank()) {
                    error("Add bank details first")
                }
                CompactFormat.maskAccount(payout.bankAccountNumber) to
                    "${payout.bankHolderName} | ${payout.bankName} | ${payout.bankAccountNumber} | ${payout.bankIfsc}"
            }
            else -> error("Unsupported payment method")
        }

        userRepo.debitCoins(
            uid = user.uid,
            amount = coins,
            category = "withdrawal",
            title = "Withdrawal ($method)",
            note = masked
        ).getOrThrow()

        val rate = if (economics.coinsPerInr <= 0.0) 100.0 else economics.coinsPerInr
        val inr = coins.toDouble() / rate
        val reqRef = db.getReference("withdrawals").push()
        val request = WithdrawalRequest(
            id = reqRef.key.orEmpty(),
            uid = user.uid,
            userName = user.profile.name,
            userEmail = user.profile.email,
            coins = coins,
            inrAmount = inr,
            method = method,
            maskedDestination = masked,
            fullDetails = full,
            status = "pending",
            createdAt = now
        )
        reqRef.setValue(request).await()
    }
}
