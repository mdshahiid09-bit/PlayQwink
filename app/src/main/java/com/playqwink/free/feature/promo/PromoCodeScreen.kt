package com.playqwink.free.feature.promo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ButtonAnimState
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.CoinBurstOverlay
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTextField
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.RedeemedPromoRecord
import com.playqwink.free.data.repository.PromoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PromoViewModel @Inject constructor(
    private val promoRepo: PromoRepository
) : ViewModel() {

    val history: StateFlow<List<RedeemedPromoRecord>> = promoRepo.observeMyRedeemedCodes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _btnState = MutableStateFlow(ButtonAnimState.IDLE)
    val btnState: StateFlow<ButtonAnimState> = _btnState.asStateFlow()

    private val _burstTrigger = MutableStateFlow(0)
    val burstTrigger: StateFlow<Int> = _burstTrigger.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun redeem(code: String) {
        viewModelScope.launch {
            _btnState.value = ButtonAnimState.LOADING
            promoRepo.redeemCode(code)
                .onSuccess { coins ->
                    _btnState.value = ButtonAnimState.SUCCESS
                    _burstTrigger.value += 1
                    _events.emit("Redeemed! +$coins coins added.")
                    delay(1000)
                    _btnState.value = ButtonAnimState.IDLE
                }
                .onFailure {
                    _btnState.value = ButtonAnimState.ERROR
                    _events.emit(it.message ?: "Failed to redeem code")
                    delay(800)
                    _btnState.value = ButtonAnimState.IDLE
                }
        }
    }
}

@Composable
fun PromoCodeScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: PromoViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val history by viewModel.history.collectAsStateWithLifecycle()
    val btnState by viewModel.btnState.collectAsStateWithLifecycle()
    val burstTrigger by viewModel.burstTrigger.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var code by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = colors.background,
            topBar = {
                QwinkTopHeader(title = "Promo Code", subtitle = "Redeem exclusive codes", onLeadingClick = onBack)
            }
        ) { padding ->
            if (!config.features.promoCodes) {
                EmptyStateView("Promo Codes Paused", "Promo redemption is currently disabled by admin.", QwinkIcons.Promo, modifier = Modifier.fillMaxSize().padding(padding))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    item {
                        QwinkCard {
                            QwinkTextField(
                                value = code,
                                onValueChange = { code = it.uppercase() },
                                label = "Enter Promo Code",
                                placeholder = "QWINK100"
                            )
                            Spacer(Modifier.height(14.dp))
                            AnimatedLoadingButton(
                                text = "Redeem",
                                state = btnState,
                                onClick = { viewModel.redeem(code) }
                            )
                        }
                    }

                    item {
                        Text("My Redeemed Codes", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    }

                    if (history.isEmpty()) {
                        item {
                            EmptyStateView("No Codes Redeemed", "Codes you redeem will appear here.", QwinkIcons.Promo)
                        }
                    } else {
                        items(history, key = { "${it.code}_${it.redeemedAt}" }) { rec ->
                            QwinkListItemCard(
                                title = rec.code,
                                subtitle = DateTimeUtils.formatFull(rec.redeemedAt),
                                valueText = "+${CompactFormat.coins(rec.coins)}",
                                statusLabel = "Redeemed",
                                status = ChipStatus.SUCCESS,
                                fallbackIcon = QwinkIcons.Promo
                            )
                        }
                    }
                }
            }
        }
        CoinBurstOverlay(triggerKey = burstTrigger)
    }
}
