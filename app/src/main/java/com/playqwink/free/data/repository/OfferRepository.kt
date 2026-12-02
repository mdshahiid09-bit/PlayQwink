package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.core.common.Constants
import com.playqwink.free.data.model.AdditionalDayProgress
import com.playqwink.free.data.model.OfferItem
import com.playqwink.free.data.model.UserOfferState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfferRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase
) {
    fun observePublishedOffers(): Flow<List<OfferItem>> = callbackFlow {
        val ref = db.getReference("offers").orderByChild("order")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(OfferItem::class.java)?.copy(id = child.key.orEmpty())
                }.filter { it.published }.sortedBy { it.order }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeUserOffers(): Flow<Map<String, UserOfferState>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("userOffers/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val now = System.currentTimeMillis()
                val map = mutableMapOf<String, UserOfferState>()
                snapshot.children.forEach { child ->
                    val state = child.getValue(UserOfferState::class.java)?.copy(offerId = child.key.orEmpty())
                    if (state != null) {
                        val expired = state.status == "ongoing" && (now - state.startedAt) > Constants.SEVEN_DAYS_MILLIS
                        if (expired) {
                            child.ref.removeValue()
                        } else {
                            map[state.offerId] = state
                        }
                    }
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyMap())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun startOffer(offer: OfferItem): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val existing = db.getReference("userOffers/$uid/${offer.id}").get().await()
        if (existing.exists()) {
            val status = existing.child("status").getValue(String::class.java)
            if (status == "completed" || status == "pending") {
                error("Offer already $status")
            }
        }
        val state = UserOfferState(
            offerId = offer.id,
            offerName = offer.name,
            logoUrl = offer.logoUrl,
            rewardCoins = offer.rewardCoins,
            status = "ongoing",
            startedAt = System.currentTimeMillis()
        )
        db.getReference("userOffers/$uid/${offer.id}").setValue(state).await()
    }

    suspend fun submitOfferForVerification(
        offer: OfferItem,
        installTime: Long,
        usageSeconds: Long
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        db.getReference("userOffers/$uid/${offer.id}").updateChildren(
            mapOf(
                "status" to "pending",
                "submittedAt" to System.currentTimeMillis(),
                "installTime" to installTime,
                "usageSeconds" to usageSeconds
            )
        ).await()
    }

    suspend fun hideCompletedOffer(offerId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        db.getReference("userOffers/$uid/$offerId/hiddenFromHistory").setValue(true).await()
    }

    fun observeAdditionalProgress(offerId: String): Flow<Map<Int, AdditionalDayProgress>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("additionalProgress/$uid/$offerId")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<Int, AdditionalDayProgress>()
                snapshot.children.forEach { child ->
                    val day = child.getValue(AdditionalDayProgress::class.java)
                    val keyInt = child.key?.toIntOrNull()
                    if (day != null && keyInt != null) {
                        map[keyInt] = day.copy(dayNumber = keyInt)
                    }
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyMap())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun submitAdditionalDay(
        offerId: String,
        dayNumber: Int,
        usageSeconds: Long,
        rewardCoins: Long
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val progress = AdditionalDayProgress(
            dayNumber = dayNumber,
            status = "submitted",
            usageSeconds = usageSeconds,
            submittedAt = System.currentTimeMillis(),
            rewardCoins = rewardCoins
        )
        db.getReference("additionalProgress/$uid/$offerId/$dayNumber").setValue(progress).await()
    }
}
