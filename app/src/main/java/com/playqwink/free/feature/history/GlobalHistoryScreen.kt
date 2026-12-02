package com.playqwink.free.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.EmptyStateView
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkBottomSheet
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkSegmentedTabs
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.LedgerEntry
import com.playqwink.free.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GlobalHistoryViewModel @Inject constructor(
    private val userRepo: UserRepository
) : ViewModel() {

    val entries: StateFlow<List<LedgerEntry>> = userRepo.observeLedger(150)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun clearOld(days: Int) {
        viewModelScope.launch {
            userRepo.clearOldHistory(days)
                .onSuccess { count -> _events.emit("Cleared $count old entries") }
                .onFailure { _events.emit(it.message ?: "Cleanup failed") }
        }
    }
}

@Composable
fun GlobalHistoryScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: GlobalHistoryViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var typeTab by remember { mutableIntStateOf(0) }
    var rangeTab by remember { mutableIntStateOf(0) }
    var showCleanDialog by remember { mutableStateOf(false) }
    var selectedEntry by remember { mutableStateOf<LedgerEntry?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val minTs = when (rangeTab) {
        1 -> DateTimeUtils.startOfTodayMillis()
        2 -> DateTimeUtils.startOfWeekMillis()
        3 -> DateTimeUtils.startOfMonthMillis()
        else -> 0L
    }

    val filtered = entries.filter { e ->
        val typeMatch = if (typeTab == 0) e.type == "credit" else e.type != "credit"
        typeMatch && e.timestamp >= minTs
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = "Global History",
                subtitle = "Earnings & Transactions",
                onLeadingClick = onBack,
                trailingIcon = QwinkIcons.Delete,
                onTrailingClick = { showCleanDialog = true }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            QwinkSegmentedTabs(
                tabs = listOf("Earnings", "Transactions"),
                selectedIndex = typeTab,
                onSelect = { typeTab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
            QwinkSegmentedTabs(
                tabs = listOf("All", "Today", "Week", "Month"),
                selectedIndex = rangeTab,
                onSelect = { rangeTab = it },
                scrollable = true,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            if (filtered.isEmpty()) {
                EmptyStateView("No History", "No records found for this filter.", QwinkIcons.History, modifier = Modifier.fillMaxSize())
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        val credit = item.type == "credit"
                        QwinkListItemCard(
                            title = item.title,
                            subtitle = DateTimeUtils.formatFull(item.timestamp),
                            valueText = "${if (credit) "+" else "-"}${CompactFormat.coins(item.amount)}",
                            valueColor = if (credit) colors.success else colors.error,
                            statusLabel = item.category.replaceFirstChar { it.uppercase() },
                            status = if (credit) ChipStatus.SUCCESS else ChipStatus.INFO,
                            onClick = { selectedEntry = item }
                        )
                    }
                }
            }
        }
    }

    if (showCleanDialog) {
        val days = config.economics.historyAutoCleanupDays
        ConfirmDialog(
            title = "Clear Old History?",
            message = "Delete ledger entries older than $days days? Your coin balance is not affected.",
            confirmText = "Clear",
            isDestructive = true,
            onConfirm = {
                showCleanDialog = false
                viewModel.clearOld(days)
            },
            onDismiss = { showCleanDialog = false }
        )
    }

    selectedEntry?.let { entry ->
        QwinkBottomSheet(onDismiss = { selectedEntry = null }) {
            Text("Transaction Details", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(12.dp))
            InfoPanel(
                rows = listOf(
                    "Title" to entry.title,
                    "Type" to entry.type.replaceFirstChar { it.uppercase() },
                    "Category" to entry.category.replaceFirstChar { it.uppercase() },
                    "Amount" to "${if (entry.type == "credit") "+" else "-"}${CompactFormat.coinsExact(entry.amount)} Coins",
                    "Date & Time" to DateTimeUtils.formatFull(entry.timestamp),
                    "Note" to entry.note.ifBlank { "-" }
                )
            )
        }
    }
}