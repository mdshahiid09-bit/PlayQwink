package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.data.model.AppNotification
import com.playqwink.free.data.model.GameItem
import com.playqwink.free.data.model.LeaderboardEntry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LeaderboardRepository @Inject constructor(
    private val db: FirebaseDatabase
) {
    fun observeLeaderboard(period: String, sortByCoins: Boolean): Flow<List<LeaderboardEntry>> = callbackFlow {
        val field = if (sortByCoins) "coins" else "referrals"
        val query = db.getReference("leaderboard/$period").orderByChild(field).limitToLast(50)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(LeaderboardEntry::class.java)?.copy(uid = child.key.orEmpty())
                }.sortedByDescending { if (sortByCoins) it.coins else it.referrals }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }
}

@Singleton
class GameRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val userRepo: UserRepository
) {
    fun observeGames(): Flow<List<GameItem>> = callbackFlow {
        val ref = db.getReference("games").orderByChild("order")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(GameItem::class.java)?.copy(id = child.key.orEmpty())
                }.filter { it.enabled }.sortedBy { it.order }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun rewardGameScore(game: GameItem, score: Int): Result<Long> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        if (score < game.minScoreForReward) {
            error("Score $score is below minimum ${game.minScoreForReward}")
        }
        val today = DateTimeUtils.todayKey()
        val capRef = db.getReference("gameCaps/$uid/${game.id}/$today")
        val earnedToday = capRef.get().await().getValue(Long::class.java) ?: 0L
        if (earnedToday + game.rewardCoins > game.dailyCapCoins) {
            error("Daily coin cap reached for ${game.name}")
        }
        capRef.setValue(earnedToday + game.rewardCoins).await()
        userRepo.creditCoins(
            uid = uid,
            amount = game.rewardCoins,
            category = "game",
            title = "Game Reward: ${game.name}",
            note = "Score: $score"
        ).getOrThrow()
        game.rewardCoins
    }
}

@Singleton
class NotificationRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase
) {
    fun observeUserNotifications(): Flow<List<AppNotification>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("notifications/users/$uid").orderByChild("createdAt").limitToLast(50)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(AppNotification::class.java)?.copy(id = child.key.orEmpty())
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

    fun observeGlobalNotifications(): Flow<List<AppNotification>> = callbackFlow {
        val ref = db.getReference("notifications/global").orderByChild("createdAt").limitToLast(30)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(AppNotification::class.java)?.copy(id = child.key.orEmpty())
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

    suspend fun markAsRead(notificationId: String) {
        val uid = auth.currentUser?.uid ?: return
        db.getReference("notifications/users/$uid/$notificationId/read").setValue(true).await()
    }
}
