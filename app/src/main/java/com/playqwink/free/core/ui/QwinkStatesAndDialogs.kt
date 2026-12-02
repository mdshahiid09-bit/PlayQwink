package com.playqwink.free.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 84.dp
) {
    val colors = QwinkTheme.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            colors.surfaceVariant,
            colors.outline.copy(alpha = 0.55f),
            colors.surfaceVariant
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 120f)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(QwinkShapes.Card)
            .background(brush)
    )
}

@Composable
fun ShimmerListSkeleton(count: Int = 4) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        repeat(count) {
            ShimmerBox(height = 96.dp)
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    message: String,
    icon: ImageVector = QwinkIcons.Info,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = QwinkTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth().padding(32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.1f))
        ) {
            Icon(icon, contentDescription = title, tint = colors.primary, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(18.dp))
            AnimatedLoadingButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.width(200.dp)
            )
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyStateView(
        title = "Something went wrong",
        message = message,
        icon = QwinkIcons.Error,
        actionLabel = "Retry",
        onAction = onRetry,
        modifier = modifier
    )
}

@Composable
fun OfflineBanner(visible: Boolean) {
    val colors = QwinkTheme.colors
    if (visible) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.error)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Icon(QwinkIcons.Offline, contentDescription = "Offline", tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("You are offline. Changes will sync when reconnected.", style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "Confirm",
    dismissText: String = "Cancel",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = QwinkTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = QwinkShapes.Dialog,
        containerColor = colors.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDestructive) colors.error else colors.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QwinkBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = QwinkTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = QwinkShapes.BottomSheet,
        containerColor = colors.surface,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                content = content
            )
        }
    )
}

@Composable
fun QwinkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    errorText: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val colors = QwinkTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { if (placeholder.isNotBlank()) Text(placeholder) },
            isError = isError,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            shape = QwinkShapes.Button,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                focusedLabelColor = colors.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (isError && !errorText.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(errorText, style = MaterialTheme.typography.bodySmall, color = colors.error)
        }
    }
}

@Composable
fun QwinkToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = QwinkTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onPrimary,
            checkedTrackColor = colors.primary,
            uncheckedThumbColor = colors.textSecondary,
            uncheckedTrackColor = colors.surfaceVariant
        )
    )
}

@Composable
fun CoinBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return
    val colors = QwinkTheme.colors
    val anim = remember(triggerKey) { androidx.compose.animation.core.Animatable(0f) }
    val particles = remember(triggerKey) {
        List(28) {
            val angle = Random.nextDouble(0.0, Math.PI * 2)
            val speed = Random.nextFloat() * 280f + 120f
            Triple(angle, speed, if (it % 2 == 0) colors.gold else colors.primary)
        }
    }
    LaunchedEffect(triggerKey) {
        anim.animateTo(1f, tween(900))
    }
    if (anim.value < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2.2f
            val t = anim.value
            particles.forEach { (angle, speed, color) ->
                val dx = (cos(angle) * speed * t).toFloat()
                val dy = (sin(angle) * speed * t + 140f * t * t).toFloat()
                drawCircle(
                    color = color.copy(alpha = (1f - t).coerceIn(0f, 1f)),
                    radius = 7.dp.toPx() * (1f - t * 0.4f),
                    center = Offset(cx + dx, cy + dy)
                )
            }
        }
    }
}

@Composable
fun CountUpCoinText(
    targetCoins: Long,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = QwinkTheme.colors.textPrimary,
    formatter: (Long) -> String
) {
    var displayed by remember { mutableLongStateOf(targetCoins) }
    LaunchedEffect(targetCoins) {
        val start = displayed
        val steps = 18
        if (start == targetCoins) return@LaunchedEffect
        for (i in 1..steps) {
            displayed = start + ((targetCoins - start) * i) / steps
            delay(18L)
        }
        displayed = targetCoins
    }
    Text(text = formatter(displayed), style = style, color = color, fontWeight = FontWeight.Bold)
}
