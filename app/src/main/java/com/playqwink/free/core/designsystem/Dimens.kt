package com.playqwink.free.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class QwinkDimens(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 10.dp,
    val lg: Dp = 14.dp,
    val xl: Dp = 18.dp,
    val xxl: Dp = 22.dp,
    val xxxl: Dp = 28.dp,
    val gutter: Dp = 14.dp,
    val minTouch: Dp = 48.dp,
    val iconSm: Dp = 18.dp,
    val iconMd: Dp = 22.dp,
    val iconLg: Dp = 26.dp,
    val iconXl: Dp = 30.dp,
    val cardPadding: Dp = 12.dp
)

val LocalDimens = staticCompositionLocalOf { QwinkDimens() }
