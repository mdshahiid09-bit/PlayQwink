package com.playqwink.free.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class AdditionalTaskDay(
    val dayNumber: Int = 1,
    val requiredMinutes: Int = 5,
    val instructions: String = "",
    val rewardCoins: Long = 0L
)

@IgnoreExtraProperties
data class OfferItem(
    val id: String = "",
    val name: String = "",
    val title: String = "",
    val playStoreUrl: String = "",
    val packageName: String = "",
    val logoUrl: String = "",
    val rewardCoins: Long = 0L,
    val badge: String = "",
    val terms: String = "",
    val minUsageMinutes: Int = 2,
    val steps: List<String> = emptyList(),
    val additionalEnabled: Boolean = false,
    val additionalDays: List<AdditionalTaskDay> = emptyList(),
    val enabled: Boolean = true,
    val published: Boolean = true,
    val order: Int = 0
)

@IgnoreExtraProperties
data class UserOfferState(
    val offerId: String = "",
    val offerName: String = "",
    val logoUrl: String = "",
    val rewardCoins: Long = 0L,
    val status: String = "ongoing",
    val startedAt: Long = 0L,
    val submittedAt: Long = 0L,
    val completedAt: Long = 0L,
    val installTime: Long = 0L,
    val usageSeconds: Long = 0L,
    val rejectionReason: String = "",
    val hiddenFromHistory: Boolean = false
)

@IgnoreExtraProperties
data class AdditionalDayProgress(
    val dayNumber: Int = 1,
    val status: String = "locked",
    val usageSeconds: Long = 0L,
    val submittedAt: Long = 0L,
    val reviewedAt: Long = 0L,
    val rejectionReason: String = "",
    val rewardCoins: Long = 0L
)
