package com.playqwink.free.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf

object Motion {
    const val FAST = 160
    const val MEDIUM = 280
    const val SLOW = 440

    val EaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseInOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    fun <T> standardTween(durationMillis: Int = MEDIUM) =
        tween<T>(durationMillis = durationMillis, easing = EaseOut)

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

val LocalAnimationsEnabled = staticCompositionLocalOf { true }
