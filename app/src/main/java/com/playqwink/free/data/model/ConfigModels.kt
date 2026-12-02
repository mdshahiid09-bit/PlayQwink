package com.playqwink.free.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class BrandingConfig(
    val appName: String = "Play Qwink",
    val appLogoUrl: String = ""
)

@IgnoreExtraProperties
data class FeaturesConfig(
    val authEnabled: Boolean = true,
    val authDisabledMessage: String = "Authentication is temporarily disabled by admin. Please try again later.",
    val registrationsEnabled: Boolean = true,
    val registrationsDisabledMessage: String = "New registrations are currently paused.",
    val homeTab: Boolean = true,
    val offersTab: Boolean = true,
    val gamesTab: Boolean = true,
    val walletTab: Boolean = true,
    val profileTab: Boolean = true,
    val quiz: Boolean = true,
    val games: Boolean = false,
    val referAndEarn: Boolean = true,
    val promoCodes: Boolean = true,
    val leaderboard: Boolean = true,
    val offers: Boolean = true,
    val additionalTasks: Boolean = true,
    val withdrawals: Boolean = true,
    val withdrawalsDisabledMessage: String = "Withdrawals are temporarily paused for maintenance.",
    val upiEnabled: Boolean = true,
    val bankEnabled: Boolean = true,
    val blockRooted: Boolean = false,
    val blockEmulator: Boolean = false,
    val blockVpn: Boolean = false,
    val strictDeviceLock: Boolean = true
)

@IgnoreExtraProperties
data class MaintenanceConfig(
    val enabled: Boolean = false,
    val title: String = "Under Maintenance",
    val message: String = "We are upgrading our servers. Please check back shortly.",
    val eta: String = "",
    val buttonText: String = "",
    val buttonUrl: String = ""
)

@IgnoreExtraProperties
data class UpdateConfig(
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0.0",
    val apkUrl: String = "",
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false
)

@IgnoreExtraProperties
data class EconomicsConfig(
    val coinsPerInr: Double = 100.0,
    val signupBonus: Long = 50L,
    val referrerBonus: Long = 100L,
    val milestoneFirstTaskBonus: Long = 50L,
    val milestoneFirstWithdrawBonus: Long = 100L,
    val minWithdrawalCoins: Long = 1000L,
    val maxWithdrawalCoins: Long = 100000L,
    val dailyWithdrawalLimit: Int = 2,
    val withdrawalCooldownHours: Int = 24,
    val passwordChangeLimit: Int = 3,
    val passwordChangeCooldownHours: Int = 24,
    val forgotPasswordLimit: Int = 3,
    val forgotPasswordCooldownMinutes: Int = 30,
    val historyAutoCleanupDays: Int = 90,
    val quizCoinsPerRightAnswer: Long = 10L,
    val quizVisitEnabled: Boolean = false,
    val quizVisitSeconds: Int = 15,
    val quizVisitUrls: List<String> = emptyList(),
    val quizDailyLimit: Int = 50
)

@IgnoreExtraProperties
data class OnboardingSlide(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val order: Int = 0,
    val enabled: Boolean = true
)

@IgnoreExtraProperties
data class BannerItem(
    val id: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val actionUrl: String = "",
    val order: Int = 0,
    val enabled: Boolean = true
)

@IgnoreExtraProperties
data class SupportProvider(
    val id: String = "",
    val name: String = "",
    val logoUrl: String = "",
    val destinationUrl: String = "",
    val description: String = "",
    val order: Int = 0,
    val enabled: Boolean = true
)

@IgnoreExtraProperties
data class PagesConfig(
    val aboutApp: String = "Play Qwink rewards you for completing verified app tasks, quizzes, and referrals.",
    val terms: String = "By using Play Qwink you agree to abide by fair-use and anti-fraud policies.",
    val privacyPolicy: String = "We collect only your Google profile, device lock hash, and task activity needed to operate rewards.",
    val referHowItWorks: String = "1. Share your referral code with friends.\n2. Your friend enters it right after signup.\n3. Earn coins when they join and complete milestones!",
    val referTerms: String = "One account per device. Self-referrals and emulators are strictly prohibited.",
    val referShareTemplate: String = "Hey! I earn coins on Play Qwink by completing tasks and quizzes. Use my code {code} at signup to get {bonus} bonus coins! Download: {link}",
    val appDownloadLink: String = "",
    val supportHeader: String = "Need help? Reach out via any official support channel below."
)

data class AppConfigState(
    val branding: BrandingConfig = BrandingConfig(),
    val strings: Map<String, String> = emptyMap(),
    val features: FeaturesConfig = FeaturesConfig(),
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val update: UpdateConfig = UpdateConfig(),
    val economics: EconomicsConfig = EconomicsConfig(),
    val onboarding: List<OnboardingSlide> = emptyList(),
    val banners: List<BannerItem> = emptyList(),
    val supportProviders: List<SupportProvider> = emptyList(),
    val pages: PagesConfig = PagesConfig(),
    val loaded: Boolean = false
) {
    fun str(key: String, default: String): String = strings[key]?.takeIf { it.isNotBlank() } ?: default
}
