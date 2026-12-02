package com.playqwink.free.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppNotification
import com.playqwink.free.data.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repo: NotificationRepository
) : ViewModel() {
    val notifications: StateFlow<List<AppNotification>> = combine(
        repo.observeUserNotifications(),
        repo.observeGlobalNotifications()
    ) { userList, globalList ->
        (userList + globalList).sortedByDescending { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun markRead(id: String) {
        viewModelScope.launch { repo.markAsRead(id) }
    }
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val itemsList by viewModel.notifications.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Notifications", subtitle = "Updates & alerts", onLeadingClick = onBack)
        }
    ) { padding ->
        if (itemsList.isEmpty()) {
            EmptyStateView("All Caught Up", "No notifications yet.", QwinkIcons.Bell, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(itemsList, key = { it.id }) { item ->
                    QwinkListItemCard(
                        title = item.title,
                        subtitle = item.body,
                        valueText = DateTimeUtils.formatDate(item.createdAt),
                        statusLabel = if (item.read) "Read" else "New",
                        status = if (item.read) ChipStatus.NEUTRAL else ChipStatus.INFO,
                        imageUrl = item.imageUrl,
                        fallbackIcon = QwinkIcons.Bell,
                        onClick = { viewModel.markRead(item.id) }
                    )
                }
            }
        }
    }
}
