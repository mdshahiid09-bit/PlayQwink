package com.playqwink.free.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.data.model.QuizCategory
import com.playqwink.free.data.model.QuizQuestion
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuizRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val userRepo: UserRepository
) {
    fun observeCategories(): Flow<List<QuizCategory>> = callbackFlow {
        val ref = db.getReference("quiz/categories").orderByChild("order")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(QuizCategory::class.java)?.copy(id = child.key.orEmpty())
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

    fun observeQuestions(categoryId: String): Flow<List<QuizQuestion>> = callbackFlow {
        val ref = db.getReference("quiz/questions/$categoryId").orderByChild("order")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(QuizQuestion::class.java)?.copy(
                        id = child.key.orEmpty(),
                        categoryId = categoryId
                    )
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

    fun observeClaimedQuestions(): Flow<Set<String>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val ref = db.getReference("quizProgress/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val set = snapshot.children.mapNotNull { it.key }.toSet()
                trySend(set)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptySet())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun claimQuestionReward(
        questionId: String,
        coins: Long,
        categoryName: String
    ): Result<Long> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val progressRef = db.getReference("quizProgress/$uid/$questionId")
        if (progressRef.get().await().exists()) {
            error("Reward already claimed for this question.")
        }
        progressRef.setValue(
            mapOf("claimedAt" to System.currentTimeMillis(), "coins" to coins)
        ).await()
        userRepo.creditCoins(
            uid = uid,
            amount = coins,
            category = "quiz",
            title = "Quiz Reward ($categoryName)"
        ).getOrThrow()
    }
}
