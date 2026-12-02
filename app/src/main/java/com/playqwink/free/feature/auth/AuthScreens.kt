package com.playqwink.free.feature.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.playqwink.free.R
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkTextField
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState
import kotlinx.coroutines.delay

@Composable
fun AuthLandingScreen(
    config: AppConfigState,
    onAuthenticated: () -> Unit,
    onBlocked: (String) -> Unit,
    onForgotPassword: () -> Unit,
    onContactSupport: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val googleBtnState by viewModel.googleBtnState.collectAsStateWithLifecycle()
    val showReferral by viewModel.showReferralDialog.collectAsStateWithLifecycle()
    val referralBtnState by viewModel.referralBtnState.collectAsStateWithLifecycle()

    var referralCodeInput by remember { mutableStateOf("") }
    var showSkipConfirm by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val token = account?.idToken
                if (!token.isNullOrBlank()) {
                    viewModel.onGoogleTokenReceived(token, config)
                } else {
                    viewModel.onGoogleSignInCancelled("Google ID token missing. Check SHA-1 in Firebase.")
                }
            } catch (e: ApiException) {
                viewModel.onGoogleSignInCancelled("Google Sign-In failed (${e.statusCode})")
            }
        } else {
            viewModel.onGoogleSignInCancelled("Sign-in cancelled")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthUiEvent.Snackbar -> snackbarHostState.showSnackbar(event.message)
                AuthUiEvent.NavigateHome -> onAuthenticated()
                is AuthUiEvent.Blocked -> onBlocked(event.reason)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(
                    model = (config.branding.appLogoUrl.takeIf { it.isNotBlank() } ?: R.mipmap.ic_launcher),
                    contentDescription = config.branding.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(100.dp).clip(QwinkShapes.Card)
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = config.branding.appName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = config.str("auth_subtitle", "Sign in with Google to start earning coins and rewards."),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                if (!config.features.authEnabled) {
                    QwinkCard(containerColor = colors.errorContainer) {
                        Text("Sign-In Paused", style = MaterialTheme.typography.titleMedium, color = colors.error)
                        Spacer(Modifier.height(4.dp))
                        Text(config.features.authDisabledMessage, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(14.dp))
                }

                AnimatedLoadingButton(
                    text = config.str("btn_continue_google", "Continue with Google"),
                    icon = QwinkIcons.Account,
                    state = googleBtnState,
                    enabled = config.features.authEnabled,
                    onClick = {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(context.getString(R.string.default_web_client_id))
                            .requestEmail()
                            .build()
                        val client = GoogleSignIn.getClient(context, gso)
                        launcher.launch(client.signInIntent)
                    }
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QwinkCard(
                        modifier = Modifier.weight(1f),
                        onClick = onForgotPassword
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = QwinkIcons.Lock,
                                contentDescription = "Forgot Password",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Forgot Password",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2
                            )
                        }
                    }

                    QwinkCard(
                        modifier = Modifier.weight(1f),
                        onClick = onContactSupport
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = QwinkIcons.Support,
                                contentDescription = "Contact Support",
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Contact Support",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReferral) {
        AlertDialog(
            onDismissRequest = { },
            shape = QwinkShapes.Dialog,
            containerColor = colors.surface,
            title = { Text("Have a Referral Code?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        "Enter a friend's referral code to claim your signup bonus coins.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    QwinkTextField(
                        value = referralCodeInput,
                        onValueChange = { referralCodeInput = it.uppercase() },
                        label = "Referral Code",
                        placeholder = "e.g. QW8X29A"
                    )
                    Spacer(Modifier.height(12.dp))
                    AnimatedLoadingButton(
                        text = "Submit Code",
                        state = referralBtnState,
                        onClick = { viewModel.submitReferralCode(referralCodeInput, config) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSkipConfirm = true }) {
                    Text("Skip", color = colors.textSecondary)
                }
            }
        )
    }

    if (showSkipConfirm) {
        ConfirmDialog(
            title = "Skip Referral Code?",
            message = "If you skip now, you will NOT be able to enter a referral code later, anywhere in the app. Are you sure?",
            confirmText = "Confirm & Skip",
            dismissText = "Cancel",
            isDestructive = true,
            onConfirm = {
                showSkipConfirm = false
                viewModel.confirmSkipReferral()
            },
            onDismiss = { showSkipConfirm = false }
        )
    }
}

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val btnState by viewModel.actionBtnState.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf(viewModel.currentEmail()) }

    LaunchedEffect(Unit) {
        viewModel.events.collect {
            if (it is AuthUiEvent.Snackbar) snackbarHostState.showSnackbar(it.message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = "Forgot Password",
                subtitle = "Reset via email verification link",
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            QwinkCard {
                Text(
                    "Enter your registered email address to receive a password reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                QwinkTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email Address",
                    placeholder = "you@gmail.com"
                )
                Spacer(Modifier.height(16.dp))
                AnimatedLoadingButton(
                    text = "Send Reset Link",
                    state = btnState,
                    onClick = { viewModel.sendForgotPassword(email) }
                )
            }
        }
    }
}

@Composable
fun ChangePasswordScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val btnState by viewModel.actionBtnState.collectAsStateWithLifecycle()
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.events.collect {
            if (it is AuthUiEvent.Snackbar) snackbarHostState.showSnackbar(it.message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = "Change Password",
                subtitle = "Set or update account password",
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            QwinkCard {
                QwinkTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it },
                    label = "Old Password (blank if first time)",
                    visualTransformation = PasswordVisualTransformation()
                )
                Spacer(Modifier.height(12.dp))
                QwinkTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = "New Password",
                    visualTransformation = PasswordVisualTransformation()
                )
                Spacer(Modifier.height(12.dp))
                QwinkTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it },
                    label = "Confirm New Password",
                    visualTransformation = PasswordVisualTransformation()
                )
                Spacer(Modifier.height(16.dp))
                AnimatedLoadingButton(
                    text = "Save Changes",
                    state = btnState,
                    onClick = { viewModel.changePassword(oldPass, newPass, confirmPass, config) }
                )
            }
        }
    }
}

@Composable
fun EmailVerificationScreen(
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val btnState by viewModel.actionBtnState.collectAsStateWithLifecycle()
    val isVerified by viewModel.isEmailVerified.collectAsStateWithLifecycle()
    var secondsLeft by remember { mutableIntStateOf(600) }
    var timedOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect {
            if (it is AuthUiEvent.Snackbar) snackbarHostState.showSnackbar(it.message)
        }
    }

    LaunchedEffect(isVerified) {
        while (!isVerified && secondsLeft > 0) {
            delay(3000)
            secondsLeft = (secondsLeft - 3).coerceAtLeast(0)
            if (viewModel.pollEmailVerification()) break
        }
        if (!isVerified && secondsLeft == 0) timedOut = true
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = "Email Verification",
                subtitle = viewModel.currentEmail(),
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isVerified -> colors.successContainer
                            timedOut -> colors.errorContainer
                            else -> colors.infoContainer
                        }
                    )
            ) {
                Icon(
                    imageVector = when {
                        isVerified -> QwinkIcons.CheckCircle
                        timedOut -> QwinkIcons.Close
                        else -> QwinkIcons.EmailVerified
                    },
                    contentDescription = "Status",
                    tint = when {
                        isVerified -> colors.success
                        timedOut -> colors.error
                        else -> colors.info
                    },
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = when {
                    isVerified -> "Email Verified"
                    timedOut -> "Verification Expired (10 min)"
                    else -> "Waiting for Verification (${secondsLeft / 60}m ${secondsLeft % 60}s)"
                },
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tap below to send a verification link to ${viewModel.currentEmail()}.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            if (!isVerified) {
                AnimatedLoadingButton(
                    text = "Send Verification Link",
                    state = btnState,
                    onClick = {
                        timedOut = false
                        secondsLeft = 600
                        viewModel.sendVerificationEmail()
                    }
                )
            }
        }
    }
}
