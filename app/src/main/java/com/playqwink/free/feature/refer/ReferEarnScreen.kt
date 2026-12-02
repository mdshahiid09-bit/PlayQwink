package com.playqwink.free.feature.refer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.core.ui.StatTile
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.ReferralFriend
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.repository.ReferRepository
import com.playqwink.free.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReferUiState(
    val user: UserAccount? = null,
    val friends: List<ReferralFriend> = emptyList()
)

@HiltViewModel
class ReferViewModel @Inject constructor(
    userRepo: UserRepository,
    referRepo: ReferRepository
) : ViewModel() {
    val uiState: StateFlow<ReferUiState> = combine(
        userRepo.observeCurrentUser(),
        referRepo.observeReferredFriends()
    ) { user, friends ->
        ReferUiState(user, friends)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReferUiState())
}

@Composable
fun ReferEarnScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: ReferViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val code = state.user?.referralCode.orEmpty()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Refer & Earn", subtitle = "Invite friends & earn bonus", onLeadingClick = onBack)
        }
    ) { padding ->
        if (!config.features.referAndEarn) {
            EmptyStateView("Refer & Earn Paused", "Referral program is currently disabled.", QwinkIcons.Refer, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item {
                    QwinkCard {
                        Text("How It Works", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(config.pages.referHowItWorks, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        InfoPanel(
                            rows = listOf(
                                "Friend Signup Bonus" to "${config.economics.signupBonus} coins",
                                "Your Referral Reward" to "${config.economics.referrerBonus} coins",
                                "First Task Milestone" to "+${config.economics.milestoneFirstTaskBonus} coins"
                            )
                        )
                    }
                }

                item {
                    QwinkCard(containerColor = colors.ink) {
                        Text("Your Referral Code", style = MaterialTheme.typography.labelLarge, color = colors.onInk.copy(alpha = 0.7f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(code.ifBlank { "---" }, style = MaterialTheme.typography.headlineMedium, color = colors.onInk, fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Referral Code", code))
                                scope.launch { snackbarHostState.showSnackbar("Referral code copied!") }
                            }) {
                                Icon(QwinkIcons.Copy, contentDescription = "Copy", tint = colors.primary)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        AnimatedLoadingButton(
                            text = "Share Invite Link",
                            icon = QwinkIcons.Share,
                            onClick = {
                                val msg = config.pages.referShareTemplate
                                    .replace("{code}", code)
                                    .replace("{link}", config.pages.appDownloadLink)
                                    .replace("{bonus}", config.economics.signupBonus.toString())
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Play Qwink"))
                            }
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("Total Referrals", state.friends.size.toString(), QwinkIcons.Refer, Modifier.weight(1f))
                        StatTile("Earned", CompactFormat.coins(state.friends.sumOf { it.bonusEarned }), QwinkIcons.Coin, Modifier.weight(1f))
                    }
                }

                item {
                    Text("Referred Friends", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }

                if (state.friends.isEmpty()) {
                    item {
                        EmptyStateView("No Referrals Yet", "Share your code to start earning referral rewards.", QwinkIcons.Refer)
                    }
                } else {
                    items(state.friends, key = { it.friendUid }) { friend ->
                        QwinkListItemCard(
                            title = friend.name.ifBlank { "Friend" },
                            subtitle = DateTimeUtils.formatDate(friend.createdAt),
                            valueText = "+${CompactFormat.coins(friend.bonusEarned)}",
                            statusLabel = "Joined",
                            status = ChipStatus.SUCCESS,
                            fallbackIcon = QwinkIcons.Refer
                        )
                    }
                }

                item {
                    InfoPanel(rows = listOf("Terms & Conditions" to config.pages.referTerms))
                }
            }
        }
    }
}
