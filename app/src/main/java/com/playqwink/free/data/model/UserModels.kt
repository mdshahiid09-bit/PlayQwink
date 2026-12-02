package com.playqwink.free.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class UserProfileInfo(
    val name: String = "",
    val email: String = "",
    val photoUrl: String = ""
)

@IgnoreExtraProperties
data class UserStats(
    val totalEarned: Long = 0L,
    val totalWithdrawn: Long = 0L,
    val totalReferrals: Long = 0L,
    val completedOffers: Long = 0L,
    val todayEarned: Long = 0L,
    val todayKey: String = ""
)

@IgnoreExtraProperties
data class UserReferralInfo(
    val referredBy: String = "",
    val referredByCode: String = "",
    val milestoneFirstTaskPaid: Boolean = false,
    val milestoneFirstWithdrawPaid: Boolean = false
)

@IgnoreExtraProperties
data class PasswordMeta(
    val changesInWindow: Int = 0,
    val windowStartAt: Long = 0L,
    val lastChangedAt: Long = 0L
)

@IgnoreExtraProperties
data class UserAccount(
    val uid: String = "",
    val profile: UserProfileInfo = UserProfileInfo(),
    val balance: Long = 0L,
    val stats: UserStats = UserStats(),
    val referralCode: String = "",
    val referralLocked: Boolean = false,
    val referral: UserReferralInfo = UserReferralInfo(),
    val deviceId: String = "",
    val blocked: Boolean = false,
    val blockReason: String = "",
    val flagged: Boolean = false,
    val flagReasons: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val passwordMeta: PasswordMeta = PasswordMeta()
)

@IgnoreExtraProperties
data class LedgerEntry(
    val id: String = "",
    val type: String = "credit",
    val category: String = "bonus",
    val amount: Long = 0L,
    val title: String = "",
    val note: String = "",
    val timestamp: Long = 0L
)

@IgnoreExtraProperties
data class ReferralFriend(
    val friendUid: String = "",
    val name: String = "",
    val email: String = "",
    val bonusEarned: Long = 0L,
    val createdAt: Long = 0L
)
