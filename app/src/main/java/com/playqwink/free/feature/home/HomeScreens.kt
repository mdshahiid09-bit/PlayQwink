package com.playqwink.free.feature.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.CountUpCoinText
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.core.ui.ShimmerListSkeleton
import com.playqwink.free.core.ui.StatTile
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.BannerItem
import kotlinx.coroutines.delay

data class QuickActionTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    config: AppConfigState,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOffer: (String) -> Unit,
    onOpenAllOffers: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenRefer: () -> Unit,
    onOpenPromo: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(500)
            isRefreshing = false
        }
    }

    val quickActions = remember(config) {
        listOf(
            QuickActionTileData("Quiz & Earn", "Answer & claim", QwinkIcons.Quiz, config.features.quiz, onOpenQuiz),
            QuickActionTileData("Refer & Earn", "Invite friends", QwinkIcons.Refer, config.features.referAndEarn, onOpenRefer),
            QuickActionTileData("Promo Code", "Redeem rewards", QwinkIcons.Promo, config.features.promoCodes, onOpenPromo),
            QuickActionTileData("Leaderboard", "Top earners", QwinkIcons.Leaderboard, config.features.leaderboard, onOpenLeaderboard),
            QuickActionTileData("Play Games", if (config.features.games) "Play & earn" else "Coming soon", QwinkIcons.Games, true, onOpenGames),
            QuickActionTileData("Global History", "Earnings & payouts", QwinkIcons.History, true, onOpenHistory)
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = config.branding.appName,
                subtitle = state.user?.profile?.name?.let { "Welcome, $it" },
                logoUrl = config.branding.appLogoUrl,
                leadingIcon = QwinkIcons.Menu,
                onLeadingClick = onOpenDrawer,
                trailingIcon = QwinkIcons.Bell,
                unreadCount = state.unreadNotifications,
                onTrailingClick = onOpenNotifications,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                searchPlaceholder = "Search offers or actions..."
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { isRefreshing = true },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            if (state.isLoading) {
                ShimmerListSkeleton(count = 4)
            } else {
                val filteredOffers = state.featuredOffers.filter {
                    searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.title.contains(searchQuery, true)
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (config.banners.isNotEmpty()) {
                        item { BannerSlider(banners = config.banners) }
                    }

                    item {
                        val user = state.user
                        val balance = user?.balance ?: 0L
                        val today = user?.stats?.todayEarned ?: 0L
                        QwinkCard(containerColor = colors.ink) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        text = "Total Balance",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onInk.copy(alpha = 0.7f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    CountUpCoinText(
                                        targetCoins = balance,
                                        color = colors.onInk,
                                        formatter = { "${CompactFormat.coinsExact(it)} Coins" }
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "≈ ${CompactFormat.inr(balance, config.economics.coinsPerInr)} INR",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onInk.copy(alpha = 0.65f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "+${CompactFormat.coins(today)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.success,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = config.str("home_quick_actions", "Quick Actions"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            quickActions.chunked(2).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    row.forEach { item ->
                                        QuickActionCard(item = item, modifier = Modifier.weight(1f))
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = config.str("home_featured_offers", "Featured Offers"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            TextButton(onClick = onOpenAllOffers) {
                                Text("See All", color = colors.primary)
                            }
                        }
                    }

                    if (filteredOffers.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No featured offers yet",
                                message = "New app tasks published by admin will appear here.",
                                icon = QwinkIcons.Offers
                            )
                        }
                    } else {
                        items(filteredOffers, key = { it.id }) { offer ->
                            QwinkListItemCard(
                                title = offer.name,
                                subtitle = offer.title.ifBlank { "Complete steps & earn" },
                                valueText = "+${CompactFormat.coins(offer.rewardCoins)}",
                                statusLabel = if (offer.enabled) "Available" else "Paused",
                                status = if (offer.enabled) ChipStatus.SUCCESS else ChipStatus.NEUTRAL,
                                imageUrl = offer.logoUrl,
                                fallbackIcon = QwinkIcons.Offers,
                                badgeText = offer.badge.takeIf { it.isNotBlank() },
                                onClick = { onOpenOffer(offer.id) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = config.str("home_recent_activity", "Recent Activity"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                    }

                    if (state.recentActivity.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No activity yet",
                                message = "Complete an offer, quiz, or promo code to see your history.",
                                icon = QwinkIcons.History
                            )
                        }
                    } else {
                        items(state.recentActivity, key = { it.id }) { entry ->
                            val isCredit = entry.type == "credit"
                            QwinkListItemCard(
                                title = entry.title,
                                subtitle = DateTimeUtils.formatFull(entry.timestamp),
                                valueText = "${if (isCredit) "+" else "-"}${CompactFormat.coins(entry.amount)}",
                                statusLabel = entry.category.replaceFirstChar { it.uppercase() },
                                status = if (isCredit) ChipStatus.SUCCESS else ChipStatus.INFO,
                                fallbackIcon = QwinkIcons.Coin
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    item: QuickActionTileData,
    modifier: Modifier = Modifier
) {
    val colors = QwinkTheme.colors
    QwinkCard(
        modifier = modifier,
        onClick = if (item.enabled) item.onClick else null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(QwinkShapes.IconTile)
                    .background(if (item.enabled) colors.primary.copy(alpha = 0.14f) else colors.outline)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = if (item.enabled) colors.primary else colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (item.enabled) item.subtitle else "Disabled",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BannerSlider(banners: List<BannerItem>) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val pagerState = rememberPagerState { banners.size }

    LaunchedEffect(banners.size) {
        if (banners.size > 1) {
            while (true) {
                delay(4000)
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % banners.size)
            }
        }
    }

    Column {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth().height(150.dp)
        ) { page ->
            val banner = banners[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(QwinkShapes.Card)
                    .background(colors.ink)
                    .clickable(enabled = banner.actionUrl.isNotBlank()) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(banner.actionUrl)))
                        }
                    }
            ) {
                AsyncImage(
                    model = banner.imageUrl,
                    contentDescription = banner.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (banners.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                repeat(banners.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .clip(QwinkShapes.Pill)
                            .background(if (active) colors.primary else colors.outline)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionsScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenRefer: () -> Unit,
    onOpenPromo: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val colors = QwinkTheme.colors
    val itemsList = listOf(
        QuickActionTileData("Quiz & Earn", "Answer & claim coins", QwinkIcons.Quiz, config.features.quiz, onOpenQuiz),
        QuickActionTileData("Refer & Earn", "Invite & earn bonus", QwinkIcons.Refer, config.features.referAndEarn, onOpenRefer),
        QuickActionTileData("Promo Code", "Redeem secret codes", QwinkIcons.Promo, config.features.promoCodes, onOpenPromo),
        QuickActionTileData("Leaderboard", "Daily & all-time ranks", QwinkIcons.Leaderboard, config.features.leaderboard, onOpenLeaderboard),
        QuickActionTileData("Play Games", if (config.features.games) "HTML5 games" else "Coming soon", QwinkIcons.Games, true, onOpenGames),
        QuickActionTileData("Global History", "All earnings & payouts", QwinkIcons.History, true, onOpenHistory)
    )
    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Quick Actions", subtitle = "All earning modules", onLeadingClick = onBack)
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            items(itemsList) { action ->
                QuickActionCard(item = action)
            }
        }
    }
}
