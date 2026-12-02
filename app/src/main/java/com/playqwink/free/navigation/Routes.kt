package com.playqwink.free.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH_LANDING = "auth_landing"

    const val HOME = "home"
    const val OFFERS = "offers"
    const val GAMES = "games"
    const val WALLET = "wallet"
    const val PROFILE = "profile"

    const val QUICK_ACTIONS = "quick_actions"
    const val GLOBAL_HISTORY = "global_history"
    const val LEADERBOARD = "leaderboard"
    const val PROMO_CODE = "promo_code"
    const val NOTIFICATIONS = "notifications"
    const val REFER_EARN = "refer_earn"

    const val QUIZ_CATEGORIES = "quiz_categories"
    const val QUIZ_PLAY = "quiz_play/{categoryId}"
    fun quizPlay(categoryId: String) = "quiz_play/$categoryId"

    const val OFFER_DETAIL = "offer_detail/{offerId}"
    fun offerDetail(offerId: String) = "offer_detail/$offerId"

    const val ADDITIONAL_TASK = "additional_task/{offerId}"
    fun additionalTask(offerId: String) = "additional_task/$offerId"

    const val USAGE_ACCESS_GATE = "usage_access_gate"

    const val GAME_PLAYER = "game_player/{gameId}"
    fun gamePlayer(gameId: String) = "game_player/$gameId"

    const val PAYMENT_METHODS = "payment_methods"
    const val WITHDRAW = "withdraw"
    const val WITHDRAWAL_HISTORY = "withdrawal_history"

    const val SETTINGS = "settings"
    const val CHANGE_PASSWORD = "change_password"
    const val FORGOT_PASSWORD = "forgot_password"
    const val EMAIL_VERIFICATION = "email_verification"
    const val DELETE_ACCOUNT = "delete_account"

    const val CONTENT_PAGE = "content_page/{pageKey}"
    fun contentPage(pageKey: String) = "content_page/$pageKey"

    const val CONTACT_SUPPORT = "contact_support"
    const val SUPPORT_DETAIL = "support_detail/{providerId}"
    fun supportDetail(providerId: String) = "support_detail/$providerId"
}
