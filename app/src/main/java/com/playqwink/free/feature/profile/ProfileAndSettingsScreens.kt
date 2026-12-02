package com.playqwink.free.feature.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.common.DateTimeUtils
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.prefs.AccentChoice
import com.playqwink.free.core.prefs.DensityMode
import com.playqwink.free.core.prefs.ThemeMode
import com.playqwink.free.core.prefs.UserPreferences
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkSegmentedTabs
import com.playqwink.free.core.ui.QwinkTextField
import com.playqwink.free.core.ui.QwinkToggle
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.core.ui.StatTile
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.UserAccount
import com.playqwink.free.data.repository.AuthRepository
import com.playqwink.free.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val authRepo: AuthRepository,
    val prefs: UserPreferences
) : ViewModel() {

    val user: StateFlow<UserAccount?> = userRepo.observeCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun requestDeletion(reason: String): Result<Unit> = userRepo.submitDeletionRequest(reason)

    fun logout() {
        authRepo.signOut()
    }
}

@Composable
fun ProfileScreen(
    config: AppConfigState,
    onOpenSettings: () -> Unit,
    onOpenPage: (String) -> Unit,
    onOpenSupport: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = config.str("tab_profile", "Profile"), subtitle = "Account & statistics", leadingIcon = null)
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                QwinkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = user?.profile?.photoUrl,
                            contentDescription = "Profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user?.profile?.name.orEmpty().ifBlank { "Player" }, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text(user?.profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("Joined ${DateTimeUtils.formatDate(user?.createdAt ?: 0L)}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text("Referral Code", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(user?.referralCode.orEmpty(), style = MaterialTheme.typography.titleMedium, color = colors.primary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = {
                            val code = user?.referralCode.orEmpty()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Referral Code", code))
                            scope.launch { snackbarHostState.showSnackbar("Copied $code") }
                        }) {
                            Icon(QwinkIcons.Copy, contentDescription = "Copy", tint = colors.primary)
                        }
                    }
                }
            }

            item {
                val stats = user?.stats
                val balance = user?.balance ?: 0L
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("Total Earned", CompactFormat.coins(stats?.totalEarned ?: 0L), QwinkIcons.Coin, Modifier.weight(1f), colors.success)
                        StatTile("Current Balance", CompactFormat.coins(balance), QwinkIcons.Wallet, Modifier.weight(1f), colors.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("INR Value", CompactFormat.inr(balance, config.economics.coinsPerInr), QwinkIcons.Bank, Modifier.weight(1f), colors.info)
                        StatTile("Total Withdrawn", CompactFormat.coins(stats?.totalWithdrawn ?: 0L), QwinkIcons.History, Modifier.weight(1f), colors.inProgress)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatTile("Total Referrals", (stats?.totalReferrals ?: 0L).toString(), QwinkIcons.Refer, Modifier.weight(1f), colors.pending)
                        StatTile("Completed Offers", (stats?.completedOffers ?: 0L).toString(), QwinkIcons.TaskDone, Modifier.weight(1f), colors.success)
                    }
                }
            }

            item {
                QwinkCard(onClick = onOpenSettings) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(QwinkIcons.Settings, contentDescription = null, tint = colors.primary)
                            Spacer(Modifier.width(12.dp))
                            Text("Settings", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Icon(QwinkIcons.Forward, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }

            item {
                QwinkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PageRow("About App", QwinkIcons.Info) { onOpenPage("about") }
                        PageRow("Terms & Conditions", QwinkIcons.Terms) { onOpenPage("terms") }
                        PageRow("Privacy Policy", QwinkIcons.Privacy) { onOpenPage("privacy") }
                        PageRow("Contact Support", QwinkIcons.Support, onOpenSupport)
                    }
                }
            }

            item {
                AnimatedLoadingButton(
                    text = "Logout",
                    icon = QwinkIcons.Logout,
                    containerColor = colors.ink,
                    onClick = { showLogoutConfirm = true }
                )
            }
        }
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "Logout?",
            message = "Are you sure you want to sign out of Play Qwink?",
            confirmText = "Logout",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                viewModel.logout()
                onLoggedOut()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }
}

@Composable
private fun PageRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = QwinkTheme.colors
    QwinkCard(containerColor = colors.surface, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = colors.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            }
            Icon(QwinkIcons.Forward, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onOpenEmailVerification: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val settings by viewModel.prefs.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = "Settings", subtitle = "Theme, security & preferences", onLeadingClick = onBack)
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item {
                QwinkCard {
                    Text("Theme Mode", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    QwinkSegmentedTabs(
                        tabs = listOf("System", "Light", "Dark"),
                        selectedIndex = settings.themeMode.ordinal,
                        onSelect = { viewModel.prefs.setThemeMode(ThemeMode.entries[it]) }
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    QwinkSegmentedTabs(
                        tabs = listOf("Coral", "Indigo", "Emerald", "Amber"),
                        selectedIndex = settings.accentChoice.ordinal,
                        onSelect = { viewModel.prefs.setAccentChoice(AccentChoice.entries[it]) },
                        scrollable = true
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("Layout Density", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    QwinkSegmentedTabs(
                        tabs = listOf("Comfortable", "Compact"),
                        selectedIndex = settings.densityMode.ordinal,
                        onSelect = { viewModel.prefs.setDensityMode(DensityMode.entries[it]) }
                    )
                }
            }

            item {
                QwinkCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Animations", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        QwinkToggle(checked = settings.animationsEnabled, onCheckedChange = { viewModel.prefs.setAnimationsEnabled(it) })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Notifications", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        QwinkToggle(checked = settings.notificationsEnabled, onCheckedChange = { viewModel.prefs.setNotificationsEnabled(it) })
                    }
                }
            }

            item {
                QwinkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PageRow("Change Password", QwinkIcons.Password, onOpenChangePassword)
                        PageRow("Forgot Password", QwinkIcons.Lock, onOpenForgotPassword)
                        PageRow("Email Verification", QwinkIcons.EmailVerified, onOpenEmailVerification)
                        PageRow("Request Account Deletion", QwinkIcons.Delete, onOpenDeleteAccount)
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteAccountScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var reason by remember { mutableStateOf("") }
    var showConfirm by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = { QwinkTopHeader(title = "Delete Account", onLeadingClick = onBack) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            QwinkCard {
                Text("Submit a deletion request to admin. Your data and balance will be permanently removed once approved.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Spacer(Modifier.height(12.dp))
                QwinkTextField(value = reason, onValueChange = { reason = it }, label = "Reason", singleLine = false)
                Spacer(Modifier.height(16.dp))
                AnimatedLoadingButton(
                    text = "Submit Deletion Request",
                    containerColor = colors.error,
                    onClick = { showConfirm = true }
                )
            }
        }
    }

    if (showConfirm) {
        ConfirmDialog(
            title = "Confirm Deletion Request",
            message = "Are you sure you want to request permanent account deletion?",
            confirmText = "Submit",
            isDestructive = true,
            onConfirm = {
                showConfirm = false
                scope.launch {
                    viewModel.requestDeletion(reason.ifBlank { "User requested deletion" })
                        .onSuccess { snackbarHostState.showSnackbar("Deletion request submitted") }
                        .onFailure { snackbarHostState.showSnackbar(it.message ?: "Failed") }
                }
            },
            onDismiss = { showConfirm = false }
        )
    }
}

@Composable
fun ContentPageScreen(
    pageKey: String,
    config: AppConfigState,
    onBack: () -> Unit
) {
    val colors = QwinkTheme.colors
    val (title, body) = when (pageKey) {
        "about" -> "About ${config.branding.appName}" to config.pages.aboutApp
        "terms" -> "Terms & Conditions" to config.pages.terms
        "privacy" -> "Privacy Policy" to config.pages.privacyPolicy
        else -> "Info" to ""
    }
    Scaffold(
        containerColor = colors.background,
        topBar = { QwinkTopHeader(title = title, onLeadingClick = onBack) }
    ) { padding ->
        LazyColumn(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxSize().padding(padding)) {
            item {
                QwinkCard {
                    Text(body, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                }
            }
        }
    }
}
