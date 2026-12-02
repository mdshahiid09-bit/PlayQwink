package com.playqwink.free

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.Column
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.common.CompactFormat
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.playqwink.free.core.designsystem.PlayQwinkTheme
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.OfflineBanner
import com.playqwink.free.core.ui.QwinkBottomBar
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkNavTab
import com.playqwink.free.feature.auth.AuthLandingScreen
import com.playqwink.free.feature.auth.ChangePasswordScreen
import com.playqwink.free.feature.auth.EmailVerificationScreen
import com.playqwink.free.feature.auth.ForgotPasswordScreen
import com.playqwink.free.feature.games.GamePlayerScreen
import com.playqwink.free.feature.games.GamesScreen
import com.playqwink.free.feature.gate.AppGateViewModel
import com.playqwink.free.feature.gate.BlockedScreen
import com.playqwink.free.feature.gate.MaintenanceScreen
import com.playqwink.free.feature.gate.OnboardingScreen
import com.playqwink.free.feature.gate.SplashScreen
import com.playqwink.free.feature.gate.UpdateScreen
import com.playqwink.free.feature.history.GlobalHistoryScreen
import com.playqwink.free.feature.home.HomeScreen
import com.playqwink.free.feature.home.QuickActionsScreen
import com.playqwink.free.feature.leaderboard.LeaderboardScreen
import com.playqwink.free.feature.notifications.NotificationsScreen
import com.playqwink.free.feature.offers.AdditionalTaskScreen
import com.playqwink.free.feature.offers.OfferDetailScreen
import com.playqwink.free.feature.offers.OffersScreen
import com.playqwink.free.feature.offers.UsageAccessGateScreen
import com.playqwink.free.feature.profile.ContentPageScreen
import com.playqwink.free.feature.profile.DeleteAccountScreen
import com.playqwink.free.feature.profile.ProfileScreen
import com.playqwink.free.feature.profile.SettingsScreen
import com.playqwink.free.feature.promo.PromoCodeScreen
import com.playqwink.free.feature.quiz.QuizCategoriesScreen
import com.playqwink.free.feature.quiz.QuizPlayScreen
import com.playqwink.free.feature.refer.ReferEarnScreen
import com.playqwink.free.feature.support.ContactSupportScreen
import com.playqwink.free.feature.support.SupportProviderDetailScreen
import com.playqwink.free.feature.wallet.PaymentMethodsScreen
import com.playqwink.free.feature.wallet.WalletScreen
import com.playqwink.free.feature.wallet.WithdrawScreen
import com.playqwink.free.feature.wallet.WithdrawalHistoryScreen
import com.playqwink.free.navigation.Routes
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val gateViewModel: AppGateViewModel = hiltViewModel()
            val appState by gateViewModel.appState.collectAsStateWithLifecycle()
            val downloadState by gateViewModel.downloadState.collectAsStateWithLifecycle()

            PlayQwinkTheme(
                themeMode = appState.settings.themeMode,
                accentChoice = appState.settings.accentChoice,
                densityMode = appState.settings.densityMode,
                animationsEnabled = appState.settings.animationsEnabled
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    OfflineBanner(visible = appState.isOffline)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        appState.config.maintenance.enabled -> {
                            MaintenanceScreen(config = appState.config)
                        }
                        appState.user?.blocked == true -> {
                            BlockedScreen(
                                reason = appState.user?.blockReason.orEmpty(),
                                onSignOut = { gateViewModel.signOut() }
                            )
                        }
                        appState.needsUpdate -> {
                            UpdateScreen(
                                config = appState.config,
                                downloadState = downloadState,
                                installer = gateViewModel.installer,
                                onStartDownload = {
                                    gateViewModel.startApkDownload(
                                        appState.config.update.apkUrl,
                                        appState.config.update.latestVersionName
                                    )
                                },
                                onDismissOptional = { gateViewModel.dismissOptionalUpdate() }
                            )
                        }
                        else -> {
                            PlayQwinkRootNav(
                                gateViewModel = gateViewModel,
                                onExitApp = { finish() }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayQwinkRootNav(
    gateViewModel: AppGateViewModel,
    onExitApp: () -> Unit
) {
    val appState by gateViewModel.appState.collectAsStateWithLifecycle()
    val config = appState.config
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showExitDialog by remember { mutableStateOf(false) }

    val tabs = remember(config) {
        buildList {
            if (config.features.homeTab) add(QwinkNavTab(Routes.HOME, config.str("tab_home", "Home"), QwinkIcons.Home))
            if (config.features.gamesTab) add(QwinkNavTab(Routes.GAMES, config.str("tab_games", "Games"), QwinkIcons.Games))
            if (config.features.offersTab) add(QwinkNavTab(Routes.OFFERS, config.str("tab_offers", "Offers"), QwinkIcons.Gift, isCenterPrimary = true))
            if (config.features.walletTab) add(QwinkNavTab(Routes.WALLET, config.str("tab_wallet", "Wallet"), QwinkIcons.Wallet))
            if (config.features.profileTab) add(QwinkNavTab(Routes.PROFILE, config.str("tab_profile", "Profile"), QwinkIcons.Profile))
        }
    }
    val bottomRoutes = remember(tabs) { tabs.map { it.route }.toSet() }
    val showBottomBar = currentRoute in bottomRoutes

    if (currentRoute == Routes.HOME) {
        BackHandler {
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else {
                showExitDialog = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute == Routes.HOME,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp)) {
                    QwinkCard(containerColor = QwinkTheme.colors.ink, contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = appState.user?.profile?.photoUrl?.takeIf { it.isNotBlank() } ?: R.mipmap.ic_launcher,
                                contentDescription = config.branding.appName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appState.user?.profile?.name?.ifBlank { config.branding.appName } ?: config.branding.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QwinkTheme.colors.onInk
                                )
                                Text(
                                    text = "${CompactFormat.coins(appState.user?.balance ?: 0L)} Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = QwinkTheme.colors.primary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val drawerItems = listOf(
                        Triple("Global History", QwinkIcons.History, Routes.GLOBAL_HISTORY),
                        Triple("Quick Actions", QwinkIcons.QuickActions, Routes.QUICK_ACTIONS),
                        Triple("Leaderboard", QwinkIcons.Leaderboard, Routes.LEADERBOARD),
                        Triple("Promo Code", QwinkIcons.Promo, Routes.PROMO_CODE),
                        Triple("Refer & Earn", QwinkIcons.Refer, Routes.REFER_EARN),
                        Triple("Notifications", QwinkIcons.Bell, Routes.NOTIFICATIONS),
                        Triple("Contact Support", QwinkIcons.Support, Routes.CONTACT_SUPPORT),
                        Triple("About App", QwinkIcons.Info, Routes.contentPage("about"))
                    )
                    drawerItems.forEach { (label, icon, route) ->
                        NavigationDrawerItem(
                            label = { Text(label) },
                            icon = { Icon(icon, contentDescription = label) },
                            selected = currentRoute == route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    QwinkBottomBar(
                        tabs = tabs,
                        selectedRoute = currentRoute.orEmpty(),
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(config = config) {
                        val dest = when {
                            !appState.settings.onboardingCompleted -> Routes.ONBOARDING
                            appState.isSignedIn -> Routes.HOME
                            else -> Routes.AUTH_LANDING
                        }
                        navController.navigate(dest) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                }

                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        slides = config.onboarding,
                        config = config,
                        onComplete = {
                            gateViewModel.completeOnboarding()
                            val dest = if (appState.isSignedIn) Routes.HOME else Routes.AUTH_LANDING
                            navController.navigate(dest) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.AUTH_LANDING) {
                    AuthLandingScreen(
                        config = config,
                        onAuthenticated = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.AUTH_LANDING) { inclusive = true }
                            }
                        },
                        onBlocked = {},
                        onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                        onContactSupport = { navController.navigate(Routes.CONTACT_SUPPORT) }
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        config = config,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onOpenWithdraw = { navController.navigate(Routes.WITHDRAW) },
                        onOpenOffer = { navController.navigate(Routes.offerDetail(it)) },
                        onOpenAllOffers = { navController.navigate(Routes.OFFERS) },
                        onOpenQuiz = { navController.navigate(Routes.QUIZ_CATEGORIES) },
                        onOpenRefer = { navController.navigate(Routes.REFER_EARN) },
                        onOpenPromo = { navController.navigate(Routes.PROMO_CODE) },
                        onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                        onOpenGames = { navController.navigate(Routes.GAMES) },
                        onOpenHistory = { navController.navigate(Routes.GLOBAL_HISTORY) }
                    )
                }

                composable(Routes.OFFERS) {
                    OffersScreen(
                        config = config,
                        onOpenOfferDetail = { navController.navigate(Routes.offerDetail(it)) }
                    )
                }

                composable(Routes.GAMES) {
                    GamesScreen(
                        config = config,
                        onOpenGame = { navController.navigate(Routes.gamePlayer(it)) }
                    )
                }

                composable(Routes.WALLET) {
                    WalletScreen(
                        config = config,
                        onOpenPaymentMethods = { navController.navigate(Routes.PAYMENT_METHODS) },
                        onOpenWithdraw = { navController.navigate(Routes.WITHDRAW) },
                        onOpenHistory = { navController.navigate(Routes.WITHDRAWAL_HISTORY) }
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        config = config,
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenPage = { navController.navigate(Routes.contentPage(it)) },
                        onOpenSupport = { navController.navigate(Routes.CONTACT_SUPPORT) },
                        onLoggedOut = {
                            navController.navigate(Routes.AUTH_LANDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.QUICK_ACTIONS) {
                    QuickActionsScreen(
                        config = config,
                        onBack = { navController.popBackStack() },
                        onOpenQuiz = { navController.navigate(Routes.QUIZ_CATEGORIES) },
                        onOpenRefer = { navController.navigate(Routes.REFER_EARN) },
                        onOpenPromo = { navController.navigate(Routes.PROMO_CODE) },
                        onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                        onOpenGames = { navController.navigate(Routes.GAMES) },
                        onOpenHistory = { navController.navigate(Routes.GLOBAL_HISTORY) }
                    )
                }

                composable(Routes.GLOBAL_HISTORY) {
                    GlobalHistoryScreen(config = config, onBack = { navController.popBackStack() })
                }

                composable(Routes.LEADERBOARD) {
                    LeaderboardScreen(config = config, onBack = { navController.popBackStack() })
                }

                composable(Routes.PROMO_CODE) {
                    PromoCodeScreen(config = config, onBack = { navController.popBackStack() })
                }

                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.REFER_EARN) {
                    ReferEarnScreen(config = config, onBack = { navController.popBackStack() })
                }

                composable(Routes.QUIZ_CATEGORIES) {
                    QuizCategoriesScreen(
                        config = config,
                        onBack = { navController.popBackStack() },
                        onOpenCategory = { navController.navigate(Routes.quizPlay(it)) }
                    )
                }

                composable(
                    route = Routes.QUIZ_PLAY,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                ) { entry ->
                    QuizPlayScreen(
                        categoryId = entry.arguments?.getString("categoryId").orEmpty(),
                        config = config,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.OFFER_DETAIL,
                    arguments = listOf(navArgument("offerId") { type = NavType.StringType })
                ) { entry ->
                    OfferDetailScreen(
                        offerId = entry.arguments?.getString("offerId").orEmpty(),
                        onBack = { navController.popBackStack() },
                        onOpenAdditional = { navController.navigate(Routes.additionalTask(it)) },
                        onNeedUsageAccess = { navController.navigate(Routes.USAGE_ACCESS_GATE) }
                    )
                }

                composable(
                    route = Routes.ADDITIONAL_TASK,
                    arguments = listOf(navArgument("offerId") { type = NavType.StringType })
                ) { entry ->
                    AdditionalTaskScreen(
                        offerId = entry.arguments?.getString("offerId").orEmpty(),
                        onBack = { navController.popBackStack() },
                        onNeedUsageAccess = { navController.navigate(Routes.USAGE_ACCESS_GATE) }
                    )
                }

                composable(Routes.USAGE_ACCESS_GATE) {
                    UsageAccessGateScreen(
                        onBack = { navController.popBackStack() },
                        onGranted = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.GAME_PLAYER,
                    arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                ) { entry ->
                    GamePlayerScreen(
                        gameId = entry.arguments?.getString("gameId").orEmpty(),
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.PAYMENT_METHODS) {
                    PaymentMethodsScreen(config = config, onBack = { navController.popBackStack() })
                }

                composable(Routes.WITHDRAW) {
                    WithdrawScreen(
                        config = config,
                        onBack = { navController.popBackStack() },
                        onOpenPaymentMethods = { navController.navigate(Routes.PAYMENT_METHODS) }
                    )
                }

                composable(Routes.WITHDRAWAL_HISTORY) {
                    WithdrawalHistoryScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                        onOpenForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                        onOpenEmailVerification = { navController.navigate(Routes.EMAIL_VERIFICATION) },
                        onOpenDeleteAccount = { navController.navigate(Routes.DELETE_ACCOUNT) }
                    )
                }

                composable(Routes.CHANGE_PASSWORD) {
                    ChangePasswordScreen(config = config, onBack = { navController.popBackStack() })
                }

                composable(Routes.FORGOT_PASSWORD) {
                    ForgotPasswordScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.EMAIL_VERIFICATION) {
                    EmailVerificationScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.DELETE_ACCOUNT) {
                    DeleteAccountScreen(onBack = { navController.popBackStack() })
                }

                composable(
                    route = Routes.CONTENT_PAGE,
                    arguments = listOf(navArgument("pageKey") { type = NavType.StringType })
                ) { entry ->
                    ContentPageScreen(
                        pageKey = entry.arguments?.getString("pageKey").orEmpty(),
                        config = config,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.CONTACT_SUPPORT) {
                    ContactSupportScreen(
                        config = config,
                        onBack = { navController.popBackStack() },
                        onOpenProvider = { navController.navigate(Routes.supportDetail(it)) }
                    )
                }

                composable(
                    route = Routes.SUPPORT_DETAIL,
                    arguments = listOf(navArgument("providerId") { type = NavType.StringType })
                ) { entry ->
                    SupportProviderDetailScreen(
                        providerId = entry.arguments?.getString("providerId").orEmpty(),
                        config = config,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    if (showExitDialog) {
        ConfirmDialog(
            title = "Exit Play Qwink?",
            message = "Are you sure you want to close the app?",
            confirmText = "Exit",
            dismissText = "Cancel",
            onConfirm = {
                showExitDialog = false
                onExitApp()
            },
            onDismiss = { showExitDialog = false }
        )
    }
}
