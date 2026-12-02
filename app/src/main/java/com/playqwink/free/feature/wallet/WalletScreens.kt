package com.playqwink.free.feature.wallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.playqwink.free.core.ui.ButtonAnimState
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.CountUpCoinText
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkBottomSheet
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.StatTile
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkSegmentedTabs
import com.playqwink.free.core.ui.QwinkTextField
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.core.ui.SlideToConfirmButton
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.LedgerEntry
import com.playqwink.free.data.model.PayoutMethodsData
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.model.WithdrawalRequest
import com.playqwink.free.data.repository.UserRepository
import com.playqwink.free.data.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WalletUiState(
    val user: UserAccount? = null,
    val payout: PayoutMethodsData = PayoutMethodsData(),
    val withdrawals: List<WithdrawalRequest> = emptyList(),
    val ledger: List<LedgerEntry> = emptyList()
)

@HiltViewModel
class WalletViewModel @Inject constructor(
    userRepo: UserRepository,
    private val walletRepo: WalletRepository
) : ViewModel() {

    val uiState: StateFlow<WalletUiState> = combine(
        userRepo.observeCurrentUser(),
        walletRepo.observePayoutMethods(),
        walletRepo.observeWithdrawals(),
        userRepo.observeLedger(30)
    ) { user, payout, withdrawals, ledger ->
        WalletUiState(user, payout, withdrawals, ledger)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletUiState())

    private val _btnState = MutableStateFlow(ButtonAnimState.IDLE)
    val btnState: StateFlow<ButtonAnimState> = _btnState.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun savePayoutMethods(data: PayoutMethodsData) {
        viewModelScope.launch {
            _btnState.value = ButtonAnimState.LOADING
            walletRepo.savePayoutMethods(data)
                .onSuccess {
                    _btnState.value = ButtonAnimState.SUCCESS
                    _events.emit("Payment details saved!")
                    delay(900)
                    _btnState.value = ButtonAnimState.IDLE
                }
                .onFailure {
                    _btnState.value = ButtonAnimState.ERROR
                    _events.emit(it.message ?: "Failed to save payment details")
                    delay(800)
                    _btnState.value = ButtonAnimState.IDLE
                }
        }
    }

    fun submitWithdrawal(
        coins: Long,
        method: String,
        config: AppConfigState,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = uiState.value.user ?: return@launch
            _isSubmitting.value = true
            walletRepo.submitWithdrawal(user, coins, method, uiState.value.payout, config.economics)
                .onSuccess {
                    _isSubmitting.value = false
                    _events.emit("Withdrawal request submitted!")
                    onSuccess()
                }
                .onFailure {
                    _isSubmitting.value = false
                    _events.emit(it.message ?: "Withdrawal failed")
                }
        }
    }
}

@Composable
fun WalletScreen(
    config: AppConfigState,
    onOpenPaymentMethods: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val balance = state.user?.balance ?: 0L

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = config.str("tab_wallet", "Wallet"),
                subtitle = "Manage coins & withdrawals",
                leadingIcon = null,
                trailingIcon = QwinkIcons.Settings,
                onTrailingClick = onOpenPaymentMethods
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                QwinkCard(containerColor = colors.ink) {
                    Text("Available Balance", style = MaterialTheme.typography.labelLarge, color = colors.onInk.copy(alpha = 0.7f))
                    Spacer(Modifier.height(6.dp))
                    CountUpCoinText(
                        targetCoins = balance,
                        color = colors.onInk,
                        formatter = { "${CompactFormat.coinsExact(it)} Coins" }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "≈ ${CompactFormat.inr(balance, config.economics.coinsPerInr)} INR",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(16.dp))
                    AnimatedLoadingButton(
                        text = if (config.features.withdrawals) "Withdraw Coins" else "Withdrawals Paused",
                        enabled = config.features.withdrawals,
                        onClick = onOpenWithdraw
                    )
                    if (!config.features.withdrawals) {
                        Spacer(Modifier.height(8.dp))
                        Text(config.features.withdrawalsDisabledMessage, style = MaterialTheme.typography.bodySmall, color = colors.onInk.copy(alpha = 0.75f))
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile(
                        label = "Total Earned",
                        value = CompactFormat.coins(state.user?.stats?.totalEarned ?: 0L),
                        icon = QwinkIcons.Coin,
                        accentColor = colors.success,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Withdrawn",
                        value = CompactFormat.coins(state.user?.stats?.totalWithdrawn ?: 0L),
                        icon = QwinkIcons.Wallet,
                        accentColor = colors.info,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Recent Withdrawals", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onOpenHistory) {
                        Text("See All", color = colors.primary)
                    }
                }
            }

            if (state.withdrawals.isEmpty()) {
                item {
                    EmptyStateView("No Withdrawals Yet", "Your payout requests will appear here.", QwinkIcons.Wallet)
                }
            } else {
                items(state.withdrawals.take(5), key = { it.id }) { req ->
                    QwinkListItemCard(
                        title = "${req.method} • ${req.maskedDestination}",
                        subtitle = DateTimeUtils.formatFull(req.createdAt),
                        valueText = CompactFormat.inrAmount(req.inrAmount),
                        statusLabel = req.status.replaceFirstChar { it.uppercase() },
                        status = when (req.status) {
                            "approved" -> ChipStatus.SUCCESS
                            "rejected" -> ChipStatus.FAILED
                            else -> ChipStatus.PENDING
                        },
                        fallbackIcon = if (req.method == "UPI") QwinkIcons.Upi else QwinkIcons.Bank
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentMethodsScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val btnState by viewModel.btnState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var upiId by remember(state.payout) { mutableStateOf(state.payout.upiId) }
    var upiHolder by remember(state.payout) { mutableStateOf(state.payout.upiHolderName) }
    var bankHolder by remember(state.payout) { mutableStateOf(state.payout.bankHolderName) }
    var bankAccount by remember(state.payout) { mutableStateOf(state.payout.bankAccountNumber) }
    var bankConfirm by remember(state.payout) { mutableStateOf(state.payout.bankAccountNumber) }
    var bankIfsc by remember(state.payout) { mutableStateOf(state.payout.bankIfsc) }
    var bankName by remember(state.payout) { mutableStateOf(state.payout.bankName) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Payment Methods", subtitle = "UPI & Bank Transfer details", onLeadingClick = onBack)
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                QwinkCard {
                    Text("UPI Details ${if (!config.features.upiEnabled) "(Disabled by Admin)" else ""}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = upiHolder, onValueChange = { upiHolder = it }, label = "Account Holder Name")
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = upiId, onValueChange = { upiId = it.trim() }, label = "UPI ID", placeholder = "name@upi")
                }
            }
            item {
                QwinkCard {
                    Text("Bank Transfer ${if (!config.features.bankEnabled) "(Disabled by Admin)" else ""}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = bankHolder, onValueChange = { bankHolder = it }, label = "Account Holder Name")
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = bankName, onValueChange = { bankName = it }, label = "Bank Name")
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = bankAccount, onValueChange = { bankAccount = it.trim() }, label = "Account Number")
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = bankConfirm, onValueChange = { bankConfirm = it.trim() }, label = "Confirm Account Number", isError = bankConfirm.isNotBlank() && bankConfirm != bankAccount, errorText = "Account numbers do not match")
                    Spacer(Modifier.height(10.dp))
                    QwinkTextField(value = bankIfsc, onValueChange = { bankIfsc = it.uppercase().trim() }, label = "IFSC Code", placeholder = "SBIN0001234")
                }
            }
            item {
                AnimatedLoadingButton(
                    text = "Save Payment Methods",
                    state = btnState,
                    onClick = {
                        if (upiId.isNotBlank() && !Regex("^[\\w.-]+@[a-zA-Z]+$").matches(upiId)) {
                            return@AnimatedLoadingButton
                        }
                        if (bankAccount.isNotBlank() && bankAccount != bankConfirm) {
                            return@AnimatedLoadingButton
                        }
                        viewModel.savePayoutMethods(
                            PayoutMethodsData(
                                upiId = upiId,
                                upiHolderName = upiHolder,
                                bankHolderName = bankHolder,
                                bankAccountNumber = bankAccount,
                                bankIfsc = bankIfsc,
                                bankName = bankName
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun WithdrawScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    onOpenPaymentMethods: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var coinsInput by remember { mutableStateOf("") }
    var selectedMethodIdx by remember { mutableIntStateOf(0) }
    var showConfirm by remember { mutableStateOf(false) }

    val availableMethods = buildList {
        if (config.features.upiEnabled) add("UPI")
        if (config.features.bankEnabled) add("BANK")
    }
    val chosenMethod = availableMethods.getOrNull(selectedMethodIdx) ?: "NONE"
    val coins = coinsInput.toLongOrNull() ?: 0L

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Withdraw Coins", subtitle = "Available: ${CompactFormat.coins(state.user?.balance ?: 0L)}", onLeadingClick = onBack)
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
        ) {
            if (availableMethods.isEmpty() || !config.features.withdrawals) {
                EmptyStateView(
                    title = "Withdrawals Unavailable",
                    message = config.features.withdrawalsDisabledMessage,
                    icon = QwinkIcons.Wallet
                )
            } else {
                QwinkSegmentedTabs(
                    tabs = availableMethods,
                    selectedIndex = selectedMethodIdx.coerceIn(0, availableMethods.lastIndex),
                    onSelect = { selectedMethodIdx = it }
                )

                QwinkCard {
                    QwinkTextField(
                        value = coinsInput,
                        onValueChange = { coinsInput = it.filter { ch -> ch.isDigit() } },
                        label = "Coins to Withdraw",
                        placeholder = "Min ${config.economics.minWithdrawalCoins}"
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "You will receive: ${CompactFormat.inr(coins, config.economics.coinsPerInr)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                val destination = if (chosenMethod == "UPI") {
                    state.payout.upiId.ifBlank { "Not configured" }
                } else {
                    CompactFormat.maskAccount(state.payout.bankAccountNumber).takeIf { state.payout.bankAccountNumber.isNotBlank() } ?: "Not configured"
                }

                InfoPanel(
                    rows = listOf(
                        "Min / Max" to "${config.economics.minWithdrawalCoins} / ${config.economics.maxWithdrawalCoins}",
                        "Daily Limit" to "${config.economics.dailyWithdrawalLimit} requests",
                        "Cooldown" to "${config.economics.withdrawalCooldownHours}h",
                        "Destination" to destination
                    )
                )

                TextButton(onClick = onOpenPaymentMethods) {
                    Text("Edit Payout Details", color = colors.primary)
                }

                Spacer(Modifier.weight(1f))

                SlideToConfirmButton(
                    label = "Slide to Confirm Withdrawal",
                    enabled = coins >= config.economics.minWithdrawalCoins && !isSubmitting,
                    isLoading = isSubmitting,
                    onConfirmed = { showConfirm = true }
                )
            }
        }
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Confirm Withdrawal",
            message = "Withdraw $coins coins (${CompactFormat.inr(coins, config.economics.coinsPerInr)}) via $chosenMethod?",
            confirmText = "Submit",
            onConfirm = {
                showConfirm = false
                viewModel.submitWithdrawal(coins, chosenMethod, config) { onBack() }
            },
            onDismiss = { showConfirm = false }
        )
    }
}

@Composable
fun WithdrawalHistoryScreen(
    onBack: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var selectedReq by remember { mutableStateOf<WithdrawalRequest?>(null) }
    val tabs = listOf("All", "Pending", "Approved", "Paid", "Rejected")

    val filtered = state.withdrawals.filter {
        when (tab) {
            1 -> it.status.equals("pending", true)
            2 -> it.status.equals("approved", true)
            3 -> it.status.equals("paid", true)
            4 -> it.status.equals("rejected", true)
            else -> true
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Withdrawal History", subtitle = "Track all payout requests", onLeadingClick = onBack)
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            QwinkSegmentedTabs(
                tabs = tabs,
                selectedIndex = tab,
                onSelect = { tab = it },
                scrollable = true,
                modifier = Modifier.padding(14.dp)
            )
            if (filtered.isEmpty()) {
                EmptyStateView("No Records", "No withdrawals match this filter.", QwinkIcons.Wallet, modifier = Modifier.fillMaxSize())
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { req ->
                        QwinkListItemCard(
                            title = "${req.method} • ${req.maskedDestination}",
                            subtitle = if (req.status.equals("rejected", true) && req.rejectionReason.isNotBlank()) {
                                "Rejected: ${req.rejectionReason}"
                            } else DateTimeUtils.formatFull(req.createdAt),
                            valueText = CompactFormat.inrAmount(req.inrAmount),
                            statusLabel = req.status.replaceFirstChar { it.uppercase() },
                            status = when (req.status.lowercase()) {
                                "approved", "paid" -> ChipStatus.SUCCESS
                                "rejected" -> ChipStatus.FAILED
                                else -> ChipStatus.PENDING
                            },
                            leftFooterLabel = "Coins",
                            leftFooterValue = CompactFormat.coinsExact(req.coins),
                            rightFooterLabel = "UTR / Ref",
                            rightFooterValue = req.utrNote.ifBlank { "-" },
                            onClick = { selectedReq = req }
                        )
                    }
                }
            }
        }
    }

    selectedReq?.let { req ->
        QwinkBottomSheet(onDismiss = { selectedReq = null }) {
            Text("Withdrawal Details", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(12.dp))
            InfoPanel(
                rows = buildList {
                    add("Status" to req.status.replaceFirstChar { it.uppercase() })
                    add("Method" to req.method)
                    add("Destination" to req.maskedDestination)
                    add("Coins" to CompactFormat.coinsExact(req.coins))
                    add("Amount (INR)" to CompactFormat.inrAmount(req.inrAmount))
                    add("Requested On" to DateTimeUtils.formatFull(req.createdAt))
                    if (req.utrNote.isNotBlank()) add("UTR / Reference" to req.utrNote)
                    if (req.rejectionReason.isNotBlank()) add("Rejection Reason" to req.rejectionReason)
                }
            )
        }
    }
}
