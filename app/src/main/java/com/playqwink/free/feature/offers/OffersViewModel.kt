package com.playqwink.free.feature.offers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.security.PackageInstallHelper
import com.playqwink.free.core.security.UsageStatsHelper
import com.playqwink.free.core.ui.ButtonAnimState
import com.playqwink.free.data.model.AdditionalDayProgress
import com.playqwink.free.data.model.OfferItem
import com.playqwink.free.data.model.UserOfferState
import com.playqwink.free.data.repository.OfferRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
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

data class OffersUiState(
    val isLoading: Boolean = true,
    val allOffers: List<OfferItem> = emptyList(),
    val userOffers: Map<String, UserOfferState> = emptyMap()
)

@HiltViewModel
class OffersViewModel @Inject constructor(
    private val offerRepo: OfferRepository,
    val installHelper: PackageInstallHelper,
    val usageHelper: UsageStatsHelper
) : ViewModel() {

    val uiState: StateFlow<OffersUiState> = combine(
        offerRepo.observePublishedOffers(),
        offerRepo.observeUserOffers()
    ) { offers, userOffers ->
        OffersUiState(isLoading = false, allOffers = offers, userOffers = userOffers)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OffersUiState())

    private val _btnState = MutableStateFlow(ButtonAnimState.IDLE)
    val btnState: StateFlow<ButtonAnimState> = _btnState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun observeAdditional(offerId: String): Flow<Map<Int, AdditionalDayProgress>> =
        offerRepo.observeAdditionalProgress(offerId)

    fun startOffer(offer: OfferItem, onOpenLink: (String) -> Unit) {
        viewModelScope.launch {
            _btnState.value = ButtonAnimState.LOADING
            offerRepo.startOffer(offer)
                .onSuccess {
                    _btnState.value = ButtonAnimState.SUCCESS
                    onOpenLink(offer.playStoreUrl)
                    delay(700)
                    _btnState.value = ButtonAnimState.IDLE
                }
                .onFailure {
                    _btnState.value = ButtonAnimState.ERROR
                    _events.emit(it.message ?: "Unable to start task")
                    delay(700)
                    _btnState.value = ButtonAnimState.IDLE
                }
        }
    }

    fun verifyAndSubmitOffer(offer: OfferItem, onNeedUsageAccess: () -> Unit) {
        viewModelScope.launch {
            if (!installHelper.isPackageInstalled(offer.packageName)) {
                _events.emit("App is not installed yet. Please install from Play Store first.")
                return@launch
            }
            if (!usageHelper.hasUsageStatsPermission()) {
                onNeedUsageAccess()
                return@launch
            }
            _btnState.value = ButtonAnimState.LOADING
            val installTime = installHelper.getFirstInstallTime(offer.packageName)
            val usageSec = usageHelper.getForegroundSecondsInRange(
                offer.packageName,
                DateTimeUtils.startOfTodayMillis(),
                System.currentTimeMillis()
            )
            val reqSec = offer.minUsageMinutes * 60L
            if (usageSec < reqSec) {
                _btnState.value = ButtonAnimState.ERROR
                _events.emit("Use the app for at least ${offer.minUsageMinutes} min (detected ${usageSec / 60}m ${usageSec % 60}s).")
                delay(800)
                _btnState.value = ButtonAnimState.IDLE
                return@launch
            }
            offerRepo.submitOfferForVerification(offer, installTime, usageSec)
                .onSuccess {
                    _btnState.value = ButtonAnimState.SUCCESS
                    _events.emit("Submitted for admin verification!")
                    delay(900)
                    _btnState.value = ButtonAnimState.IDLE
                }
                .onFailure {
                    _btnState.value = ButtonAnimState.ERROR
                    _events.emit(it.message ?: "Submission failed")
                    delay(800)
                    _btnState.value = ButtonAnimState.IDLE
                }
        }
    }

    fun hideCompleted(offerId: String) {
        viewModelScope.launch {
            offerRepo.hideCompletedOffer(offerId)
                .onSuccess { _events.emit("Removed from completed history") }
        }
    }

    fun submitAdditionalDay(
        offer: OfferItem,
        dayNumber: Int,
        requiredMinutes: Int,
        rewardCoins: Long,
        onNeedUsageAccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (!usageHelper.hasUsageStatsPermission()) {
                onNeedUsageAccess()
                return@launch
            }
            val usageSec = usageHelper.getForegroundSecondsInRange(
                offer.packageName,
                DateTimeUtils.startOfTodayMillis(),
                System.currentTimeMillis()
            )
            if (usageSec < requiredMinutes * 60L) {
                _events.emit("Need $requiredMinutes min today (currently ${usageSec / 60}m ${usageSec % 60}s).")
                return@launch
            }
            offerRepo.submitAdditionalDay(offer.id, dayNumber, usageSec, rewardCoins)
                .onSuccess { _events.emit("Day $dayNumber submitted for verification!") }
                .onFailure { _events.emit(it.message ?: "Failed to submit day") }
        }
    }
}
