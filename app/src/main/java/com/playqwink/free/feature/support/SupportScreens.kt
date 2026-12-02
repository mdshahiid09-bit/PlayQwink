package com.playqwink.free.feature.support

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import com.playqwink.free.core.ui.AnimatedLoadingButton
import com.playqwink.free.core.ui.ChipStatus
import com.playqwink.free.core.ui.EmptyStateView
import com.playqwink.free.core.ui.InfoPanel
import com.playqwink.free.core.ui.QwinkCard
import com.playqwink.free.core.ui.QwinkIcons
import com.playqwink.free.core.ui.QwinkListItemCard
import com.playqwink.free.core.ui.QwinkTopHeader
import com.playqwink.free.data.model.AppConfigState

@Composable
fun ContactSupportScreen(
    config: AppConfigState,
    onBack: () -> Unit,
    onOpenProvider: (String) -> Unit
) {
    val colors = QwinkTheme.colors
    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = config.str("title_support", "Contact Support"),
                subtitle = config.pages.supportHeader,
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        if (config.supportProviders.isEmpty()) {
            EmptyStateView(
                title = "No support channels configured",
                message = "Support channels added by admin will appear here.",
                icon = QwinkIcons.Support,
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(config.supportProviders, key = { it.id }) { provider ->
                    QwinkListItemCard(
                        title = provider.name,
                        subtitle = provider.description,
                        valueText = "Open",
                        statusLabel = "Active",
                        status = ChipStatus.INFO,
                        imageUrl = provider.logoUrl,
                        fallbackIcon = QwinkIcons.Support,
                        onClick = { onOpenProvider(provider.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun SupportProviderDetailScreen(
    providerId: String,
    config: AppConfigState,
    onBack: () -> Unit
) {
    val colors = QwinkTheme.colors
    val context = LocalContext.current
    val provider = config.supportProviders.firstOrNull { it.id == providerId }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            QwinkTopHeader(
                title = provider?.name ?: "Support Channel",
                onLeadingClick = onBack
            )
        }
    ) { padding ->
        if (provider == null) {
            EmptyStateView(
                title = "Channel not found",
                message = "This support channel is no longer available.",
                icon = QwinkIcons.Support,
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)
            ) {
                if (provider.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = provider.logoUrl,
                        contentDescription = provider.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(84.dp).clip(QwinkShapes.Card)
                    )
                    Spacer(Modifier.height(16.dp))
                }
                QwinkCard {
                    Text(provider.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(provider.description, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
                }
                Spacer(Modifier.height(14.dp))
                InfoPanel(rows = listOf("Channel" to provider.name, "Destination" to provider.destinationUrl))
                Spacer(Modifier.height(20.dp))
                AnimatedLoadingButton(
                    text = "Open / Join ${provider.name}",
                    icon = QwinkIcons.Forward,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(provider.destinationUrl)))
                        }
                    }
                )
            }
        }
    }
}
