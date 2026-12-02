package com.playqwink.free.feature.offers

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.common.Constants
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkSegmentedTabs
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.core.ui.ShimmerListSkeleton
import com.playqwink.free.core.ui.StatusChip
import com.playqwink.free.data.model.AppConfigState

@Composable
fun OffersScreen(
    config: AppConfigState,
    onOpenOfferDetail: (String) -> Unit,
    viewModel: OffersViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var deleteOfferId by remember { mutableStateOf<String?>(null) }
    var sortHighReward by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val tabs = listOf("Available", "Ongoing", "Pending", "Completed")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = config.str("tab_offers", "Offers"),
                subtitle = "Install apps & earn coins",
                leadingIcon = null,
                trailingIcon = QwinkIcons.MoreVert,
                onTrailingClick = { menuExpanded = true }
            )
            Box(modifier = Modifier.fillMaxWidth().padding(end = 16.dp), contentAlignment = Alignment.TopEnd) {
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (sortHighReward) "Sort: Default Order" else "Sort: Highest Reward") },
                        onClick = {
                            sortHighReward = !sortHighReward
                            menuExpanded = false
                        }
                    )
                    tabs.forEachIndexed { idx, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                selectedTab = idx
                                menuExpanded = false
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            QwinkSegmentedTabs(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                scrollable = false,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            if (state.isLoading) {
                ShimmerListSkeleton(count = 4)
            } else {
                when (selectedTab) {
                    0 -> {
                        val available = state.allOffers.filter { offer ->
                            val u = state.userOffers[offer.id]
                            u == null || u.status == "rejected"
                        }.let { list -> if (sortHighReward) list.sortedByDescending { it.rewardCoins } else list }
                        if (available.isEmpty()) {
                            EmptyStateView("No Available Offers", "Check back soon for new app tasks.", QwinkIcons.Offers, modifier = Modifier.fillMaxSize())
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(available, key = { it.id }) { offer ->
                                    QwinkListItemCard(
                                        title = offer.name,
                                        subtitle = offer.title.ifBlank { "${offer.steps.size} steps • ${offer.minUsageMinutes}m usage" },
                                        valueText = "+${CompactFormat.coins(offer.rewardCoins)}",
                                        statusLabel = if (offer.enabled) "Active" else "Disabled",
                                        status = if (offer.enabled) ChipStatus.SUCCESS else ChipStatus.NEUTRAL,
                                        imageUrl = offer.logoUrl,
                                        fallbackIcon = QwinkIcons.Offers,
                                        badgeText = offer.badge.takeIf { it.isNotBlank() },
                                        onClick = { onOpenOfferDetail(offer.id) }
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        val ongoing = state.userOffers.values.filter { it.status == "ongoing" }
                        if (ongoing.isEmpty()) {
                            EmptyStateView("No Ongoing Tasks", "Start an offer from Available tab to track it here.", QwinkIcons.Timer, modifier = Modifier.fillMaxSize())
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(ongoing, key = { it.offerId }) { uo ->
                                    val remaining = (uo.startedAt + Constants.SEVEN_DAYS_MILLIS) - System.currentTimeMillis()
                                    QwinkListItemCard(
                                        title = uo.offerName,
                                        subtitle = DateTimeUtils.formatCountdown(remaining),
                                        valueText = "+${CompactFormat.coins(uo.rewardCoins)}",
                                        statusLabel = "Ongoing",
                                        status = ChipStatus.IN_PROGRESS,
                                        imageUrl = uo.logoUrl,
                                        fallbackIcon = QwinkIcons.Timer,
                                        onClick = { onOpenOfferDetail(uo.offerId) }
                                    )
                                }
                            }
                        }
                    }
                    2 -> {
                        val pending = state.userOffers.values.filter { it.status == "pending" }
                        if (pending.isEmpty()) {
                            EmptyStateView("No Pending Verifications", "Submitted tasks waiting for admin review appear here.", QwinkIcons.TaskDone, modifier = Modifier.fillMaxSize())
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(pending, key = { it.offerId }) { uo ->
                                    QwinkListItemCard(
                                        title = uo.offerName,
                                        subtitle = "Submitted ${DateTimeUtils.formatDate(uo.submittedAt)}",
                                        valueText = "+${CompactFormat.coins(uo.rewardCoins)}",
                                        statusLabel = "Pending",
                                        status = ChipStatus.PENDING,
                                        imageUrl = uo.logoUrl,
                                        fallbackIcon = QwinkIcons.TaskDone,
                                        onClick = { onOpenOfferDetail(uo.offerId) }
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val completed = state.userOffers.values.filter { it.status == "completed" && !it.hiddenFromHistory }
                        if (completed.isEmpty()) {
                            EmptyStateView("No Completed Tasks", "Approved tasks and credited rewards appear here.", QwinkIcons.CheckCircle, modifier = Modifier.fillMaxSize())
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(completed, key = { it.offerId }) { uo ->
                                    QwinkListItemCard(
                                        title = uo.offerName,
                                        subtitle = "Completed ${DateTimeUtils.formatDate(uo.completedAt)}",
                                        valueText = "+${CompactFormat.coins(uo.rewardCoins)}",
                                        statusLabel = "Completed",
                                        status = ChipStatus.SUCCESS,
                                        imageUrl = uo.logoUrl,
                                        fallbackIcon = QwinkIcons.CheckCircle,
                                        onClick = { onOpenOfferDetail(uo.offerId) },
                                        trailingAction = {
                                            IconButton(onClick = { deleteOfferId = uo.offerId }) {
                                                Icon(QwinkIcons.Delete, contentDescription = "Delete history", tint = colors.error)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (deleteOfferId != null) {
        ConfirmDialog(
            title = "Remove History?",
            message = "This removes the completed task from your list (you cannot re-do it for another reward).",
            confirmText = "Remove",
            isDestructive = true,
            onConfirm = {
                viewModel.hideCompleted(deleteOfferId!!)
                deleteOfferId = null
            },
            onDismiss = { deleteOfferId = null }
        )
    }
}

@Composable
fun OfferDetailScreen(
    offerId: String,
    onBack: () -> Unit,
    onOpenAdditional: (String) -> Unit,
    onNeedUsageAccess: () -> Unit,
    viewModel: OffersViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val btnState by viewModel.btnState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val offer = state.allOffers.firstOrNull { it.id == offerId }
    val userOffer = state.userOffers[offerId]

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = offer?.name ?: "Offer Details",
                subtitle = offer?.title,
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        if (offer == null) {
            EmptyStateView("Offer Unavailable", "This offer may have ended.", QwinkIcons.Offers, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item {
                    QwinkCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = offer.logoUrl,
                                contentDescription = offer.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(60.dp).clip(QwinkShapes.IconTile)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(offer.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                                Text("+${CompactFormat.coins(offer.rewardCoins)} Coins", style = MaterialTheme.typography.titleMedium, color = colors.primary, fontWeight = FontWeight.Bold)
                            }
                            if (userOffer != null) {
                                StatusChip(
                                    label = userOffer.status.replaceFirstChar { it.uppercase() },
                                    status = when (userOffer.status) {
                                        "completed" -> ChipStatus.SUCCESS
                                        "pending" -> ChipStatus.PENDING
                                        "rejected" -> ChipStatus.FAILED
                                        else -> ChipStatus.IN_PROGRESS
                                    }
                                )
                            }
                        }
                    }
                }

                if (userOffer?.status == "rejected" && userOffer.rejectionReason.isNotBlank()) {
                    item {
                        QwinkCard(containerColor = colors.errorContainer) {
                            Text("Rejection Reason", style = MaterialTheme.typography.titleSmall, color = colors.error)
                            Text(userOffer.rejectionReason, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }

                item {
                    QwinkCard {
                        Text("Step-by-Step Instructions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        offer.steps.forEachIndexed { idx, step ->
                            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("${idx + 1}. ", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                                Text(step, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                        }
                    }
                }

                if (offer.additionalEnabled && offer.additionalDays.isNotEmpty()) {
                    item {
                        QwinkCard(onClick = { onOpenAdditional(offer.id) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Additional Streak Bonus", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text("${offer.additionalDays.size} days of extra rewards available", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                StatusChip(label = "Open", status = ChipStatus.INFO)
                            }
                        }
                    }
                }

                if (offer.terms.isNotBlank()) {
                    item {
                        InfoPanel(rows = listOf("Terms & Conditions" to offer.terms))
                    }
                }

                item {
                    when (userOffer?.status) {
                        null, "rejected" -> {
                            AnimatedLoadingButton(
                                text = if (offer.enabled) "Start Task" else "Task Temporarily Disabled",
                                enabled = offer.enabled,
                                state = btnState,
                                onClick = {
                                    viewModel.startOffer(offer) { url ->
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    }
                                }
                            )
                        }
                        "ongoing" -> {
                            AnimatedLoadingButton(
                                text = "Verify Install & Submit",
                                state = btnState,
                                onClick = { viewModel.verifyAndSubmitOffer(offer, onNeedUsageAccess) }
                            )
                        }
                        "pending" -> {
                            AnimatedLoadingButton(
                                text = "Pending Verification",
                                enabled = false,
                                onClick = {}
                            )
                        }
                        "completed" -> {
                            AnimatedLoadingButton(
                                text = "Completed",
                                enabled = false,
                                onClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdditionalTaskScreen(
    offerId: String,
    onBack: () -> Unit,
    onNeedUsageAccess: () -> Unit,
    viewModel: OffersViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val offer = state.allOffers.firstOrNull { it.id == offerId }
    val progressMap by remember(offerId) { viewModel.observeAdditional(offerId) }.collectAsStateWithLifecycle(emptyMap())
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = "Additional Streak",
                subtitle = offer?.name,
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        if (offer == null) {
            EmptyStateView("Task Not Found", "Offer is unavailable.", QwinkIcons.Timer, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            val approvedCount = progressMap.values.count { it.status == "approved" }
            val totalDays = offer.additionalDays.size.coerceAtLeast(1)
            val todaySec = viewModel.usageHelper.getForegroundSecondsInRange(
                offer.packageName,
                DateTimeUtils.startOfTodayMillis(),
                System.currentTimeMillis()
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item {
                    QwinkCard {
                        Text("Streak Progress: $approvedCount / $totalDays Days", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { approvedCount.toFloat() / totalDays.toFloat() },
                            color = colors.primary,
                            trackColor = colors.outline,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(QwinkShapes.Pill)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Today's usage: ${todaySec / 60}m ${todaySec % 60}s", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }

                items(offer.additionalDays, key = { it.dayNumber }) { day ->
                    val prog = progressMap[day.dayNumber]
                    val status = prog?.status ?: if (day.dayNumber == 1 || progressMap[day.dayNumber - 1]?.status == "approved") "active" else "locked"
                    QwinkCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Day ${day.dayNumber}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            StatusChip(
                                label = status.replaceFirstChar { it.uppercase() },
                                status = when (status) {
                                    "approved" -> ChipStatus.SUCCESS
                                    "rejected" -> ChipStatus.FAILED
                                    "submitted" -> ChipStatus.PENDING
                                    "active" -> ChipStatus.INFO
                                    else -> ChipStatus.NEUTRAL
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Required: ${day.requiredMinutes} min • Reward: +${CompactFormat.coins(day.rewardCoins)}", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        if (day.instructions.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(day.instructions, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        if (status == "rejected" && !prog?.rejectionReason.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Reason: ${prog?.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = colors.error)
                        }
                        if (status == "active" || status == "rejected") {
                            Spacer(Modifier.height(10.dp))
                            AnimatedLoadingButton(
                                text = "Submit Day ${day.dayNumber}",
                                onClick = {
                                    viewModel.submitAdditionalDay(
                                        offer = offer,
                                        dayNumber = day.dayNumber,
                                        requiredMinutes = day.requiredMinutes,
                                        rewardCoins = day.rewardCoins,
                                        onNeedUsageAccess = onNeedUsageAccess
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UsageAccessGateScreen(
    onBack: () -> Unit,
    onGranted: () -> Unit,
    viewModel: OffersViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && viewModel.usageHelper.hasUsageStatsPermission()) {
                onGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Usage Access Required", onLeadingClick = onBack)
        }
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(84.dp).clip(CircleShape).background(colors.infoContainer)
            ) {
                Icon(QwinkIcons.Security, contentDescription = null, tint = colors.info, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("Enable Usage Access", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                "Play Qwink needs Usage Access permission solely to verify that you opened and used the sponsored app for the required minutes.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(22.dp))
            AnimatedLoadingButton(
                text = "Open Usage Access Settings",
                onClick = { context.startActivity(viewModel.usageHelper.openUsageAccessSettingsIntent()) }
            )
        }
    }
}
