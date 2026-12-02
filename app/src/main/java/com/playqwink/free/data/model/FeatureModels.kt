package com.playqwink.free.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class QuizCategory(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val iconUrl: String = "",
    val coinsPerRightAnswer: Long = 0L,
    val enabled: Boolean = true,
    val order: Int = 0
)

@IgnoreExtraProperties
data class QuizQuestion(
    val id: String = "",
    val categoryId: String = "",
    val question: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctOption: String = "A",
    val enabled: Boolean = true,
    val order: Int = 0
)

@IgnoreExtraProperties
data class PromoCodeItem(
    val code: String = "",
    val rewardCoins: Long = 0L,
    val expiresAt: Long = 0L,
    val totalUsersAllowed: Int = 100,
    val usedCount: Int = 0,
    val active: Boolean = true,
    val createdAt: Long = 0L
)

@IgnoreExtraProperties
data class RedeemedPromoRecord(
    val code: String = "",
    val coins: Long = 0L,
    val redeemedAt: Long = 0L
)

@IgnoreExtraProperties
data class PayoutMethodsData(
    val upiId: String = "",
    val upiHolderName: String = "",
    val bankHolderName: String = "",
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val bankName: String = ""
)

@IgnoreExtraProperties
data class WithdrawalRequest(
    val id: String = "",
    val uid: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val coins: Long = 0L,
    val inrAmount: Double = 0.0,
    val method: String = "UPI",
    val maskedDestination: String = "",
    val fullDetails: String = "",
    val status: String = "pending",
    val rejectionReason: String = "",
    val utrNote: String = "",
    val createdAt: Long = 0L,
    val processedAt: Long = 0L
)

@IgnoreExtraProperties
data class LeaderboardEntry(
    val uid: String = "",
    val name: String = "",
    val photoUrl: String = "",
    val coins: Long = 0L,
    val referrals: Long = 0L
)

@IgnoreExtraProperties
data class GameItem(
    val id: String = "",
    val name: String = "",
    val iconUrl: String = "",
    val assetPath: String = "",
    val rewardCoins: Long = 10L,
    val minScoreForReward: Int = 10,
    val dailyCapCoins: Long = 100L,
    val enabled: Boolean = true,
    val order: Int = 0
)

@IgnoreExtraProperties
data class AppNotification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val imageUrl: String = "",
    val deepLink: String = "",
    val read: Boolean = false,
    val isPopup: Boolean = false,
    val createdAt: Long = 0L
)
