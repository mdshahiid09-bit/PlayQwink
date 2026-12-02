package com.playqwink.free.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.ui.ButtonAnimState
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.repository.AuthRepository
import com.playqwink.free.data.repository.ReferRepository
import com.playqwink.free.data.repository.SignInOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthUiEvent {
    data class Snackbar(val message: String) : AuthUiEvent
    data object NavigateHome : AuthUiEvent
    data class Blocked(val reason: String) : AuthUiEvent
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val referRepo: ReferRepository
) : ViewModel() {

    private val _googleBtnState = MutableStateFlow(ButtonAnimState.IDLE)
    val googleBtnState: StateFlow<ButtonAnimState> = _googleBtnState.asStateFlow()

    private val _showReferralDialog = MutableStateFlow(false)
    val showReferralDialog: StateFlow<Boolean> = _showReferralDialog.asStateFlow()

    private val _referralBtnState = MutableStateFlow(ButtonAnimState.IDLE)
    val referralBtnState: StateFlow<ButtonAnimState> = _referralBtnState.asStateFlow()

    private val _actionBtnState = MutableStateFlow(ButtonAnimState.IDLE)
    val actionBtnState: StateFlow<ButtonAnimState> = _actionBtnState.asStateFlow()

    private val _isEmailVerified = MutableStateFlow(authRepo.currentUser()?.isEmailVerified == true)
    val isEmailVerified: StateFlow<Boolean> = _isEmailVerified.asStateFlow()

    private val _events = MutableSharedFlow<AuthUiEvent>()
    val events = _events.asSharedFlow()

    fun currentEmail(): String = authRepo.currentUser()?.email.orEmpty()

    fun onGoogleTokenReceived(idToken: String, config: AppConfigState) {
        viewModelScope.launch {
            _googleBtnState.value = ButtonAnimState.LOADING
            when (val outcome = authRepo.signInWithGoogleToken(idToken, config)) {
                is SignInOutcome.Success -> {
                    _googleBtnState.value = ButtonAnimState.SUCCESS
                    if (outcome.needsReferralPrompt) {
                        _showReferralDialog.value = true
                    } else {
                        _events.emit(AuthUiEvent.NavigateHome)
                    }
                }
                is SignInOutcome.Blocked -> {
                    _googleBtnState.value = ButtonAnimState.ERROR
                    _events.emit(AuthUiEvent.Blocked(outcome.reason))
                    delay(800)
                    _googleBtnState.value = ButtonAnimState.IDLE
                }
                is SignInOutcome.Error -> {
                    _googleBtnState.value = ButtonAnimState.ERROR
                    _events.emit(AuthUiEvent.Snackbar(outcome.message))
                    delay(800)
                    _googleBtnState.value = ButtonAnimState.IDLE
                }
            }
        }
    }

    fun onGoogleSignInCancelled(message: String) {
        viewModelScope.launch {
            _googleBtnState.value = ButtonAnimState.IDLE
            _events.emit(AuthUiEvent.Snackbar(message))
        }
    }

    fun submitReferralCode(code: String, config: AppConfigState) {
        viewModelScope.launch {
            _referralBtnState.value = ButtonAnimState.LOADING
            val res = referRepo.applyReferralCode(code, config.economics)
            res.onSuccess { bonus ->
                _referralBtnState.value = ButtonAnimState.SUCCESS
                _showReferralDialog.value = false
                _events.emit(AuthUiEvent.Snackbar("Referral applied! +$bonus coins credited."))
                _events.emit(AuthUiEvent.NavigateHome)
            }.onFailure { err ->
                _referralBtnState.value = ButtonAnimState.ERROR
                _events.emit(AuthUiEvent.Snackbar(err.message ?: "Invalid referral code"))
                delay(700)
                _referralBtnState.value = ButtonAnimState.IDLE
            }
        }
    }

    fun confirmSkipReferral() {
        viewModelScope.launch {
            referRepo.lockReferralPermanently()
            _showReferralDialog.value = false
            _events.emit(AuthUiEvent.NavigateHome)
        }
    }

    fun sendForgotPassword(email: String) {
        viewModelScope.launch {
            if (email.isBlank() || !email.contains("@")) {
                _events.emit(AuthUiEvent.Snackbar("Enter a valid email address"))
                return@launch
            }
            _actionBtnState.value = ButtonAnimState.LOADING
            authRepo.sendPasswordResetEmail(email)
                .onSuccess {
                    _actionBtnState.value = ButtonAnimState.SUCCESS
                    _events.emit(AuthUiEvent.Snackbar("Password reset link sent to $email"))
                    delay(1200)
                    _actionBtnState.value = ButtonAnimState.IDLE
                }
                .onFailure {
                    _actionBtnState.value = ButtonAnimState.ERROR
                    _events.emit(AuthUiEvent.Snackbar(it.message ?: "Failed to send reset link"))
                    delay(800)
                    _actionBtnState.value = ButtonAnimState.IDLE
                }
        }
    }

    fun changePassword(oldPass: String, newPass: String, confirmPass: String, config: AppConfigState) {
        viewModelScope.launch {
            if (newPass.length < 6) {
                _events.emit(AuthUiEvent.Snackbar("New password must be at least 6 characters"))
                return@launch
            }
            if (newPass != confirmPass) {
                _events.emit(AuthUiEvent.Snackbar("Passwords do not match"))
                return@launch
            }
            _actionBtnState.value = ButtonAnimState.LOADING
            authRepo.linkOrChangePassword(
                oldPassword = oldPass,
                newPassword = newPass,
                limit = config.economics.passwordChangeLimit,
                cooldownHours = config.economics.passwordChangeCooldownHours
            ).onSuccess {
                _actionBtnState.value = ButtonAnimState.SUCCESS
                _events.emit(AuthUiEvent.Snackbar("Password updated successfully"))
                delay(1200)
                _actionBtnState.value = ButtonAnimState.IDLE
            }.onFailure {
                _actionBtnState.value = ButtonAnimState.ERROR
                _events.emit(AuthUiEvent.Snackbar(it.message ?: "Failed to update password"))
                delay(900)
                _actionBtnState.value = ButtonAnimState.IDLE
            }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            _actionBtnState.value = ButtonAnimState.LOADING
            authRepo.sendEmailVerification()
                .onSuccess {
                    _actionBtnState.value = ButtonAnimState.SUCCESS
                    _events.emit(AuthUiEvent.Snackbar("Verification email sent!"))
                    delay(1000)
                    _actionBtnState.value = ButtonAnimState.IDLE
                }
                .onFailure {
                    _actionBtnState.value = ButtonAnimState.ERROR
                    _events.emit(AuthUiEvent.Snackbar(it.message ?: "Failed to send email"))
                    delay(800)
                    _actionBtnState.value = ButtonAnimState.IDLE
                }
        }
    }

    suspend fun pollEmailVerification(): Boolean {
        val verified = runCatching { authRepo.reloadAndCheckEmailVerified() }.getOrDefault(false)
        _isEmailVerified.value = verified
        return verified
    }
}
