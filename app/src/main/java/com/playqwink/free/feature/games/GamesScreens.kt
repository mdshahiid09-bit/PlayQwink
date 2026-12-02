package com.playqwink.free.feature.games

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.playqwink.free.core.common.CompactFormat
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.GameItem
import com.playqwink.free.data.repository.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GamesViewModel @Inject constructor(
    private val gameRepo: GameRepository
) : ViewModel() {

    val games: StateFlow<List<GameItem>> = gameRepo.observeGames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun onGameOver(game: GameItem, score: Int) {
        viewModelScope.launch {
            gameRepo.rewardGameScore(game, score)
                .onSuccess { coins -> _events.emit("You earned +$coins coins!") }
                .onFailure { err -> _events.emit(err.message ?: "No reward earned") }
        }
    }
}

class QwinkJsBridge(
    private val onScore: (Int) -> Unit,
    private val onGameOverCallback: (Int) -> Unit
) {
    @JavascriptInterface
    fun reportScore(score: Int) {
        onScore(score)
    }

    @JavascriptInterface
    fun gameOver(score: Int) {
        onGameOverCallback(score)
    }
}

@Composable
fun GamesScreen(
    config: AppConfigState,
    onOpenGame: (String) -> Unit,
    viewModel: GamesViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val games by viewModel.games.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = config.str("tab_games", "Games"),
                subtitle = if (config.features.games) "Play & earn coins" else "Coming Soon",
                leadingIcon = null
            )
        }
    ) { padding ->
        if (!config.features.games) {
            EmptyStateView(
                title = "Games Coming Soon",
                message = "New interactive HTML games are being prepared and will launch here soon.",
                icon = QwinkIcons.Games,
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else if (games.isEmpty()) {
            EmptyStateView(
                title = "No Games Available",
                message = "Games enabled by admin will appear here.",
                icon = QwinkIcons.Games,
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(games, key = { it.id }) { game ->
                    QwinkListItemCard(
                        title = game.name,
                        subtitle = "Min score ${game.minScoreForReward} • Daily cap ${CompactFormat.coins(game.dailyCapCoins)}",
                        valueText = "+${CompactFormat.coins(game.rewardCoins)}",
                        statusLabel = "Play",
                        status = ChipStatus.SUCCESS,
                        imageUrl = game.iconUrl,
                        fallbackIcon = QwinkIcons.Games,
                        onClick = { onOpenGame(game.id) }
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GamePlayerScreen(
    gameId: String,
    onBack: () -> Unit,
    viewModel: GamesViewModel = hiltViewModel()
) {
    val colors = QwinkTheme.colors
    val games by viewModel.games.collectAsStateWithLifecycle()
    val game = games.firstOrNull { it.id == gameId }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(title = game?.name ?: "Game", onLeadingClick = onBack)
        }
    ) { padding ->
        if (game == null || game.assetPath.isBlank()) {
            EmptyStateView(
                title = "Game Not Found",
                message = "This game asset is not available yet.",
                icon = QwinkIcons.Games,
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = true
                            }
                            addJavascriptInterface(
                                QwinkJsBridge(
                                    onScore = {},
                                    onGameOverCallback = { score -> viewModel.onGameOver(game, score) }
                                ),
                                "QwinkBridge"
                            )
                            loadUrl("file:///android_asset/${game.assetPath}")
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
