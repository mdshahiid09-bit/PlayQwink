package com.playqwink.free.feature.leaderboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkSegmentedTabs
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.LeaderboardEntry
import com.playqwink.free.data.repository.LeaderboardRepository
import com.playqwink.free.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val repo: LeaderboardRepository,
    userRepo: UserRepository
) : ViewModel() {
    val currentUid: String? = userRepo.currentUid()

    fun observe(period: String, byCoins: Boolean): Flow<List<LeaderboardEntry>> =
        repo.observeLeaderboard(period, byCoins).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun LeaderboardScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: LeaderboardViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    var modeTab by remember { mutableIntStateOf(0) }
    var periodTab by remember { mutableIntStateOf(2) }
    val periodKey = when (periodTab) {
        0 -> "daily"
        1 -> "weekly"
        else -> "allTime"
    }
    val byCoins = modeTab == 0
    val entries by remember(periodKey, byCoins) {
        viewModel.observe(periodKey, byCoins)
    }.collectAsStateWithLifecycle(emptyList())

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Leaderboard", subtitle = "Top players & referrers", onLeadingClick = onBack)
        }
    ) { padding ->
        if (!config.features.leaderboard) {
            EmptyStateView("Leaderboard Disabled", "Leaderboard is currently turned off by admin.", QwinkIcons.Leaderboard, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                QwinkSegmentedTabs(
                    tabs = listOf("Top Earners", "Top Referrers"),
                    selectedIndex = modeTab,
                    onSelect = { modeTab = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
                QwinkSegmentedTabs(
                    tabs = listOf("Daily", "Weekly", "All-Time"),
                    selectedIndex = periodTab,
                    onSelect = { periodTab = it },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (entries.isEmpty()) {
                    EmptyStateView("No Rankings Yet", "Start earning or referring to climb the leaderboard.", QwinkIcons.Trophy, modifier = Modifier.fillMaxSize())
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(entries, key = { _, item -> item.uid }) { idx, entry ->
                            val isMe = entry.uid == viewModel.currentUid
                            QwinkListItemCard(
                                title = "#${idx + 1} ${entry.name.ifBlank { "Player" }}",
                                subtitle = if (isMe) "You" else "Rank #${idx + 1}",
                                valueText = if (byCoins) CompactFormat.coins(entry.coins) else "${entry.referrals} refs",
                                statusLabel = if (idx < 3) "Top ${idx + 1}" else "Ranked",
                                status = if (isMe || idx < 3) ChipStatus.SUCCESS else ChipStatus.NEUTRAL,
                                imageUrl = entry.photoUrl,
                                fallbackIcon = QwinkIcons.Trophy
                            )
                        }
                    }
                }
            }
        }
    }
}
