package com.playqwink.free.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme

enum class ChipStatus { PENDING, IN_PROGRESS, SUCCESS, FAILED, INFO, NEUTRAL }

@Composable
fun StatusChip(
    label: String,
    status: ChipStatus,
    modifier: Modifier = Modifier
) {
    val colors = QwinkTheme.colors
    val (bg, fg) = when (status) {
        ChipStatus.PENDING -> colors.pendingContainer to colors.pending
        ChipStatus.IN_PROGRESS -> colors.inProgressContainer to colors.inProgress
        ChipStatus.SUCCESS -> colors.successContainer to colors.success
        ChipStatus.FAILED -> colors.errorContainer to colors.error
        ChipStatus.INFO -> colors.infoContainer to colors.info
        ChipStatus.NEUTRAL -> colors.surfaceVariant to colors.textSecondary
    }
    Box(
        modifier = modifier
            .clip(QwinkShapes.Pill)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            softWrap = false
        )
    }
}

@Composable
fun QwinkCard(
    modifier: Modifier = Modifier,
    containerColor: Color = QwinkTheme.colors.surfaceVariant,
    contentPadding: Dp = QwinkTheme.dimens.cardPadding,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = QwinkTheme.colors
    val cardMod = if (onClick != null) {
        modifier.fillMaxWidth().clip(QwinkShapes.Card).clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        color = containerColor,
        shape = QwinkShapes.Card,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f)),
        modifier = cardMod
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun QwinkListItemCard(
    title: String,
    subtitle: String,
    valueText: String,
    statusLabel: String,
    status: ChipStatus,
    leftFooterLabel: String? = null,
    leftFooterValue: String? = null,
    rightFooterLabel: String? = null,
    rightFooterValue: String? = null,
    imageUrl: String? = null,
    fallbackIcon: ImageVector = QwinkIcons.Coin,
    badgeText: String? = null,
    valueColor: Color = QwinkTheme.colors.primary,
    onClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val colors = QwinkTheme.colors
    QwinkCard(contentPadding = 12.dp, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(QwinkShapes.IconTile)
                    .background(colors.surface)
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(42.dp).clip(QwinkShapes.IconTile)
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = title,
                        tint = colors.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        softWrap = true,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeText.isNullOrBlank()) {
                        StatusChip(label = badgeText, status = ChipStatus.FAILED)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    softWrap = true
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall,
                    color = valueColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(4.dp))
                StatusChip(label = statusLabel, status = status)
            }
        }

        if (!leftFooterLabel.isNullOrBlank() || !rightFooterLabel.isNullOrBlank() || trailingAction != null) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = colors.outline.copy(alpha = 0.7f))
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!leftFooterLabel.isNullOrBlank()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(leftFooterLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(leftFooterValue.orEmpty(), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, softWrap = true)
                    }
                }
                if (!rightFooterLabel.isNullOrBlank()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rightFooterLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(rightFooterValue.orEmpty(), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, softWrap = true)
                    }
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }
        }
    }
}

@Composable
fun InfoPanel(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    val colors = QwinkTheme.colors
    QwinkCard(modifier = modifier, contentPadding = 12.dp) {
        rows.forEachIndexed { index, (label, value) ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(0.45f)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    softWrap = true,
                    modifier = Modifier.weight(0.55f)
                )
            }
            if (index < rows.lastIndex) {
                HorizontalDivider(color = colors.outline.copy(alpha = 0.55f))
            }
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = QwinkTheme.colors.primary
) {
    val colors = QwinkTheme.colors
    QwinkCard(
        modifier = modifier.heightIn(min = 88.dp),
        contentPadding = 12.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(QwinkShapes.IconTile)
                    .background(accentColor.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = label, tint = accentColor, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                softWrap = true,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            softWrap = true
        )
    }
}
