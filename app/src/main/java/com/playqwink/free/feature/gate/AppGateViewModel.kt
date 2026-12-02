package com.playqwink.free.feature.gate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.playqwink.free.BuildConfig
import com.playqwink.free.core.prefs.AppSettingsState
import com.playqwink.free.core.prefs.UserPreferences
import com.playqwink.free.core.security.AntiCheatManager
import com.playqwink.free.core.update.ApkDownloader
import com.playqwink.free.core.update.ApkInstaller
import com.playqwink.free.core.update.DownloadState
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.repository.ConfigRepository
import com.playqwink.free.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GlobalAppState(
    val config: AppConfigState = AppConfigState(),
    val user: UserAccount? = null,
    val settings: AppSettingsState = AppSettingsState(),
    val isSignedIn: Boolean = false,
    val isOffline: Boolean = false,
    val needsUpdate: Boolean = false,
    val forceUpdate: Boolean = false
)

@HiltViewModel
class AppGateViewModel @Inject constructor(
    configRepo: ConfigRepository,
    userRepo: UserRepository,
    private val prefs: UserPreferences,
    private val auth: FirebaseAuth,
    private val antiCheat: AntiCheatManager,
    private val downloader: ApkDownloader,
    val installer: ApkInstaller
) : ViewModel() {

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private val _dismissedOptionalUpdate = MutableStateFlow(false)

    val appState: StateFlow<GlobalAppState> = combine(
        configRepo.observeConfig(),
        userRepo.observeCurrentUser(),
        prefs.state,
        _dismissedOptionalUpdate,
        antiCheat.observeOnlineStatus()
    ) { config, user, settings, dismissed, isOnline ->
        val updateAvailable = config.update.latestVersionCode > BuildConfig.VERSION_CODE &&
            config.update.apkUrl.isNotBlank()
        val showUpdate = updateAvailable && (config.update.forceUpdate || !dismissed)
        GlobalAppState(
            config = config,
            user = user,
            settings = settings,
            isSignedIn = auth.currentUser != null,
            isOffline = !isOnline,
            needsUpdate = showUpdate,
            forceUpdate = config.update.forceUpdate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobalAppState())

    fun completeOnboarding() {
        prefs.setOnboardingCompleted(true)
    }

    fun dismissOptionalUpdate() {
        _dismissedOptionalUpdate.value = true
    }

    fun startApkDownload(url: String, versionName: String) {
        viewModelScope.launch {
            downloader.download(url, versionName).collect { state ->
                _downloadState.value = state
            }
        }
    }

    fun signOut() {
        auth.signOut()
    }
}
