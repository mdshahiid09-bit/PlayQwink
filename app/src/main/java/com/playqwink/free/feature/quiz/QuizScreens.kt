package com.playqwink.free.feature.quiz

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.CoinBurstOverlay
import com.playqwink.free.core.ui.ConfirmDialog
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState

@Composable
fun QuizCategoriesScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    viewModel: QuizViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = config.str("title_quiz", "Quiz & Earn"),
                subtitle = "Answer correctly & claim coins",
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        if (!config.features.quiz) {
            EmptyStateView("Quiz Paused", "Quiz & Earn is currently disabled by admin.", QwinkIcons.Quiz, modifier = Modifier.fillMaxSize().padding(padding))
        } else if (categories.isEmpty()) {
            EmptyStateView("No Quiz Categories", "Categories added by admin will appear here.", QwinkIcons.Quiz, modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(categories, key = { it.id }) { cat ->
                    val reward = if (cat.coinsPerRightAnswer > 0L) cat.coinsPerRightAnswer else config.economics.quizCoinsPerRightAnswer
                    QwinkListItemCard(
                        title = cat.name,
                        subtitle = cat.description.ifBlank { "Tap to start quiz" },
                        valueText = "+${CompactFormat.coins(reward)}/Q",
                        statusLabel = "Open",
                        status = ChipStatus.INFO,
                        imageUrl = cat.iconUrl,
                        fallbackIcon = QwinkIcons.Quiz,
                        onClick = { onOpenCategory(cat.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun QuizPlayScreen(
    categoryId: String,
    config: AppConfigState,
    onBack: () -> Unit,
    viewModel: QuizViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val category = categories.firstOrNull { it.id == categoryId }
    val questions by remember(categoryId) { viewModel.observeQuestions(categoryId) }.collectAsStateWithLifecycle(emptyList())
    val claimedIds by viewModel.claimedIds.collectAsStateWithLifecycle()
    val burstTrigger by viewModel.burstTrigger.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var visitStartAt by remember { mutableLongStateOf(0L) }
    var pendingClaimQuestionId by remember { mutableStateOf<String?>(null) }
    var earlyReturnError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    DisposableEffect(lifecycleOwner, pendingClaimQuestionId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && visitStartAt > 0L && pendingClaimQuestionId != null && category != null) {
                val elapsedSec = (System.currentTimeMillis() - visitStartAt) / 1000L
                val requiredSec = config.economics.quizVisitSeconds.coerceAtLeast(1)
                val qId = pendingClaimQuestionId!!
                visitStartAt = 0L
                pendingClaimQuestionId = null
                if (elapsedSec >= requiredSec) {
                    viewModel.claimReward(qId, category, config)
                } else {
                    earlyReturnError = "You must explore the website for $requiredSec seconds (you stayed ${elapsedSec}s). Please retry."
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = colors.background,
            topBar = {
                QwinkTopHeader(
                    title = category?.name ?: "Quiz",
                    subtitle = if (questions.isNotEmpty()) "Question ${currentIndex + 1} of ${questions.size}" else null,
                    onLeadingClick = onBack
                )
            }
        ) { padding ->
            if (questions.isEmpty() || category == null) {
                EmptyStateView("No Questions Yet", "Admin hasn't added questions to this category yet.", QwinkIcons.Quiz, modifier = Modifier.fillMaxSize().padding(padding))
            } else if (currentIndex >= questions.size) {
                EmptyStateView(
                    title = "Quiz Completed!",
                    message = "You finished all ${questions.size} questions in ${category.name}.",
                    icon = QwinkIcons.Trophy,
                    actionLabel = "Back to Categories",
                    onAction = onBack,
                    modifier = Modifier.fillMaxSize().padding(padding)
                )
            } else {
                val q = questions[currentIndex]
                val alreadyClaimed = q.id in claimedIds
                val isCorrect = selectedOption == q.correctOption

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                        color = colors.primary,
                        trackColor = colors.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(QwinkShapes.Pill)
                    )

                    QwinkCard {
                        Text(q.question, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    }

                    val options = listOf("A" to q.optionA, "B" to q.optionB, "C" to q.optionC, "D" to q.optionD)
                    options.forEach { (key, text) ->
                        val bg = when {
                            selectedOption == null -> colors.surfaceVariant
                            key == q.correctOption -> colors.successContainer
                            key == selectedOption -> colors.errorContainer
                            else -> colors.surfaceVariant
                        }
                        QwinkCard(
                            containerColor = bg,
                            onClick = if (selectedOption == null) {
                                { selectedOption = key }
                            } else null
                        ) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("$key. $text", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (selectedOption != null && isCorrect && !alreadyClaimed) {
                        AnimatedLoadingButton(
                            text = if (config.economics.quizVisitEnabled && config.economics.quizVisitUrls.isNotEmpty()) {
                                "Visit & Claim Coins (${config.economics.quizVisitSeconds}s)"
                            } else {
                                "Claim Coins"
                            },
                            onClick = {
                                val urls = config.economics.quizVisitUrls
                                if (config.economics.quizVisitEnabled && urls.isNotEmpty()) {
                                    val url = urls.random()
                                    visitStartAt = System.currentTimeMillis()
                                    pendingClaimQuestionId = q.id
                                    runCatching {
                                        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
                                    }
                                } else {
                                    viewModel.claimReward(q.id, category, config)
                                }
                            }
                        )
                    }

                    if (selectedOption != null) {
                        AnimatedLoadingButton(
                            text = if (currentIndex == questions.lastIndex) "Finish Quiz" else "Next Question",
                            containerColor = colors.ink,
                            onClick = {
                                selectedOption = null
                                currentIndex++
                            }
                        )
                    }
                }
            }
        }
        CoinBurstOverlay(triggerKey = burstTrigger)
    }

    if (earlyReturnError != null) {
        ConfirmDialog(
            title = "Visit Too Short",
            message = earlyReturnError!!,
            confirmText = "OK",
            dismissText = "Close",
            onConfirm = { earlyReturnError = null },
            onDismiss = { earlyReturnError = null }
        )
    }
}
