package com.playqwink.free.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playqwink.free.data.model.AppNotification
import com.playqwink.free.data.model.LedgerEntry
import com.playqwink.free.data.model.OfferItem
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.repository.NotificationRepository
import com.playqwink.free.data.repository.OfferRepository
import com.playqwink.free.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val user: UserAccount? = null,
    val featuredOffers: List<OfferItem> = emptyList(),
    val recentActivity: List<LedgerEntry> = emptyList(),
    val unreadNotifications: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    userRepo: UserRepository,
    offerRepo: OfferRepository,
    notifRepo: NotificationRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        userRepo.observeCurrentUser(),
        offerRepo.observePublishedOffers(),
        userRepo.observeLedger(10),
        notifRepo.observeUserNotifications()
    ) { user, offers, ledger, notifs ->
        HomeUiState(
            isLoading = false,
            user = user,
            featuredOffers = offers.filter { it.enabled }.take(4),
            recentActivity = ledger.take(5),
            unreadNotifications = notifs.count { !it.read }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
