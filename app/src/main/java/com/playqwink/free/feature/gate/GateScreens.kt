package com.playqwink.free.feature.gate

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.playqwink.free.R
import com.playqwink.free.core.update.ResolvedUpdateInfo
import com.playqwink.free.BuildConfig
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.DisposableEffect
import com.playqwink.free.core.designsystem.Motion
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ButtonAnimState
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.update.ApkInstaller
import com.playqwink.free.core.update.DownloadState
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.OnboardingSlide
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    config: AppConfigState,
    onFinished: () -> Unit
) {
    val colors = QwinkTheme.colors
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, Motion.bouncySpring())
        alpha.animateTo(1f, tween(350))
        delay(1100)
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(32.dp)
        ) {
            AsyncImage(
                model = (config.branding.appLogoUrl.takeIf { it.isNotBlank() } ?: R.mipmap.ic_launcher),
                contentDescription = config.branding.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(QwinkShapes.Card)
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = config.branding.appName,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onInk,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = config.str("splash_tagline", "Play, Complete Tasks & Earn Rewards"),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onInk.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    slides: List<OnboardingSlide>,
    config: AppConfigState,
    onComplete: () -> Unit
) {
    val colors = QwinkTheme.colors
    val scope = rememberCoroutineScope()
    val effectiveSlides = if (slides.isNotEmpty()) slides else listOf(
        OnboardingSlide("1", "Complete App Tasks", "Install verified apps, follow simple steps, and earn coins.", "", 1, true),
        OnboardingSlide("2", "Daily Streak Bonuses", "Keep using apps daily to unlock extra streak rewards.", "", 2, true),
        OnboardingSlide("3", "Quiz & Earn", "Answer fun quiz questions and claim instant coin rewards.", "", 3, true),
        OnboardingSlide("4", "Refer Friends", "Invite friends with your code and earn lifetime bonuses.", "", 4, true),
        OnboardingSlide("5", "Fast Withdrawals", "Redeem your coins directly via UPI or Bank Transfer.", "", 5, true)
    )
    val pagerState = rememberPagerState { effectiveSlides.size }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            val slide = effectiveSlides[page]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize().padding(16.dp)
            ) {
                if (slide.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = slide.imageUrl,
                        contentDescription = slide.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(220.dp)
                            .clip(QwinkShapes.Card)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = when (page % 5) {
                                0 -> QwinkIcons.Offers
                                1 -> QwinkIcons.Timer
                                2 -> QwinkIcons.Quiz
                                3 -> QwinkIcons.Refer
                                else -> QwinkIcons.Wallet
                            },
                            contentDescription = slide.title,
                            tint = colors.primary,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
                Spacer(Modifier.height(32.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
        ) {
            repeat(effectiveSlides.size) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (selected) 24.dp else 8.dp)
                        .clip(QwinkShapes.Pill)
                        .background(if (selected) colors.primary else colors.outline)
                )
            }
        }

        val isLast = pagerState.currentPage == effectiveSlides.lastIndex
        AnimatedLoadingButton(
            text = if (isLast) config.str("btn_get_started", "Get Started") else config.str("btn_continue", "Continue"),
            onClick = {
                if (isLast) {
                    onComplete()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            }
        )
    }
}

@Composable
fun MaintenanceScreen(config: AppConfigState) {
    BackHandler(enabled = true) { }
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val pulse by rememberInfiniteTransition(label = "maint").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(100.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(colors.inProgressContainer)
        ) {
            Icon(QwinkIcons.Warning, contentDescription = "Maintenance", tint = colors.inProgress, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text(config.maintenance.title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(config.maintenance.message, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (config.maintenance.eta.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            InfoPanel(rows = listOf("Estimated Return" to config.maintenance.eta))
        }
        if (config.maintenance.buttonText.isNotBlank() && config.maintenance.buttonUrl.isNotBlank()) {
            Spacer(Modifier.height(20.dp))
            AnimatedLoadingButton(
                text = config.maintenance.buttonText,
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(config.maintenance.buttonUrl)))
                    }
                }
            )
        }
    }
}

@Composable
fun BlockedScreen(
    reason: String,
    onSignOut: () -> Unit
) {
    BackHandler(enabled = true) { }
    val colors = QwinkTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(colors.errorContainer)
        ) {
            Icon(QwinkIcons.Lock, contentDescription = "Blocked", tint = colors.error, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text("Account Blocked", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        Spacer(Modifier.height(10.dp))
        Text(reason.ifBlank { "Access to this account has been restricted." }, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        AnimatedLoadingButton(
            text = "Sign Out",
            onClick = onSignOut,
            containerColor = colors.ink
        )
    }
}

@Composable
fun UpdateScreen(
    updateInfo: ResolvedUpdateInfo,
    downloadState: DownloadState,
    installer: ApkInstaller,
    onStartDownload: () -> Unit,
    onDismissOptional: () -> Unit
) {
    BackHandler(enabled = updateInfo.forceUpdate) { }
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-launch installer right after download finishes if permission is granted
    LaunchedEffect(downloadState) {
        if (downloadState is DownloadState.Completed && installer.canInstallPackages()) {
            installer.installApk(downloadState.file)
        }
    }

    // Auto-launch installer when user returns from "Allow from this source" settings
    DisposableEffect(lifecycleOwner, downloadState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                downloadState is DownloadState.Completed &&
                installer.canInstallPackages()
            ) {
                installer.installApk(downloadState.file)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = QwinkIcons.Download,
                contentDescription = "Update Available",
                tint = colors.primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = if (updateInfo.forceUpdate) "Update Required" else "Update Available",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        InfoPanel(
            rows = listOf(
                "Installed Version" to "v${BuildConfig.VERSION_NAME}",
                "Latest Release" to "v${updateInfo.versionName}"
            )
        )

        if (updateInfo.releaseNotes.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            QwinkCard {
                Text(
                    text = "What's New",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = updateInfo.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        when (downloadState) {
            is DownloadState.Progress -> {
                val dlMb = downloadState.downloadedBytes / (1024.0 * 1024.0)
                val totMb = downloadState.totalBytes / (1024.0 * 1024.0)
                val speedKb = downloadState.bytesPerSec / 1024.0
                val speedText = if (speedKb >= 1024.0) {
                    String.format("%.1f MB/s", speedKb / 1024.0)
                } else {
                    String.format("%.0f KB/s", speedKb)
                }

                LinearProgressIndicator(
                    progress = { downloadState.percent / 100f },
                    color = colors.primary,
                    trackColor = colors.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(QwinkShapes.Pill)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (downloadState.totalBytes > 0L) {
                        String.format("Downloading %d%% • %.1f / %.1f MB (%s)", downloadState.percent, dlMb, totMb, speedText)
                    } else {
                        String.format("Downloading %.1f MB (%s)", dlMb, speedText)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
            is DownloadState.Completed -> {
                val canInstall = installer.canInstallPackages()
                AnimatedLoadingButton(
                    text = if (canInstall) "Install Update Now" else "Allow Install Permission",
                    icon = QwinkIcons.Download,
                    onClick = {
                        if (installer.canInstallPackages()) {
                            installer.installApk(downloadState.file)
                        } else {
                            context.startActivity(installer.openInstallPermissionIntent())
                        }
                    }
                )
                if (!canInstall) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Enable 'Allow from this source' and return to install automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            is DownloadState.Failed -> {
                Text(
                    text = downloadState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                AnimatedLoadingButton(
                    text = "Retry Download",
                    icon = QwinkIcons.Refresh,
                    onClick = onStartDownload
                )
            }
            DownloadState.Idle -> {
                AnimatedLoadingButton(
                    text = "Update Now",
                    icon = QwinkIcons.Download,
                    state = ButtonAnimState.IDLE,
                    onClick = onStartDownload
                )
            }
        }

        if (!updateInfo.forceUpdate) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onDismissOptional) {
                Text("Later", color = colors.textSecondary)
            }
        }
    }
}
