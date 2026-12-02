package com.playqwink.free.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.playqwink.free.core.designsystem.Motion
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme
import kotlin.math.roundToInt

enum class ButtonAnimState { IDLE, LOADING, SUCCESS, ERROR }

@Composable
fun AnimatedLoadingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonAnimState = ButtonAnimState.IDLE,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = QwinkTheme.colors.primary,
    contentColor: Color = QwinkTheme.colors.onPrimary
) {
    val colors = QwinkTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && state == ButtonAnimState.IDLE) 0.96f else 1f,
        animationSpec = Motion.bouncySpring(),
        label = "btnScale"
    )
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(state) {
        if (state == ButtonAnimState.ERROR) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            repeat(3) {
                shakeOffset.animateTo(12f, Motion.standardTween(50))
                shakeOffset.animateTo(-12f, Motion.standardTween(50))
            }
            shakeOffset.animateTo(0f)
        }
    }

    val bg = when (state) {
        ButtonAnimState.SUCCESS -> colors.success
        ButtonAnimState.ERROR -> colors.error
        else -> containerColor
    }

    Button(
        onClick = {
            if (state == ButtonAnimState.IDLE && enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = enabled && state != ButtonAnimState.LOADING,
        interactionSource = interactionSource,
        shape = QwinkShapes.Button,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = contentColor,
            disabledContainerColor = bg.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .scale(scale)
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
    ) {
        AnimatedContent(targetState = state, label = "btnContent") { current ->
            when (current) {
                ButtonAnimState.LOADING -> {
                    CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
                ButtonAnimState.SUCCESS -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(QwinkIcons.Check, contentDescription = "Success", modifier = Modifier.size(20.dp))
                        Text("Done", style = MaterialTheme.typography.labelLarge)
                    }
                }
                ButtonAnimState.ERROR -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(QwinkIcons.Close, contentDescription = "Error", modifier = Modifier.size(20.dp))
                        Text(text, style = MaterialTheme.typography.labelLarge)
                    }
                }
                ButtonAnimState.IDLE -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        if (icon != null) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, softWrap = true)
                    }
                }
            }
        }
    }
}

@Composable
fun SlideToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val colors = QwinkTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var dragPx by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(QwinkShapes.Pill)
            .background(if (enabled) colors.ink else colors.ink.copy(alpha = 0.45f))
            .padding(5.dp)
    ) {
        val handleSize = 48.dp
        val maxDragPx = with(density) { (maxWidth - handleSize - 10.dp).toPx().coerceAtLeast(1f) }

        Text(
            text = if (isLoading) "Processing..." else label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onInk.copy(alpha = 0.9f),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(dragPx.roundToInt(), 0) }
                .size(handleSize)
                .clip(CircleShape)
                .background(colors.primary)
                .pointerInput(enabled, isLoading) {
                    if (!enabled || isLoading) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, delta ->
                            dragPx = (dragPx + delta).coerceIn(0f, maxDragPx)
                        },
                        onDragEnd = {
                            if (dragPx >= maxDragPx * 0.82f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                dragPx = 0f
                                onConfirmed()
                            } else {
                                dragPx = 0f
                            }
                        },
                        onDragCancel = { dragPx = 0f }
                    )
                }
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = colors.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = QwinkIcons.Forward,
                    contentDescription = label,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
