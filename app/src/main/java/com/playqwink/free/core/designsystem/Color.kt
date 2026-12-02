package com.playqwink.free.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.playqwink.free.core.prefs.AccentChoice

@Immutable
data class QwinkColors(
    val primary: Color,
    val primaryDark: Color,
    val onPrimary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val ink: Color,
    val onInk: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val pending: Color,
    val pendingContainer: Color,
    val inProgress: Color,
    val inProgressContainer: Color,
    val success: Color,
    val successContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val gold: Color,
    val isDark: Boolean
)

fun lightQwinkColors(accent: AccentChoice = AccentChoice.CORAL): QwinkColors {
    val (p, pDark) = when (accent) {
        AccentChoice.CORAL -> Color(0xFFFF4B4B) to Color(0xFFD93434)
        AccentChoice.INDIGO -> Color(0xFF4F46E5) to Color(0xFF3730A3)
        AccentChoice.EMERALD -> Color(0xFF10B981) to Color(0xFF047857)
        AccentChoice.AMBER -> Color(0xFFF59E0B) to Color(0xFFD97706)
    }
    return QwinkColors(
        primary = p,
        primaryDark = pDark,
        onPrimary = Color.White,
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF3F3F4),
        ink = Color(0xFF0B0B0C),
        onInk = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF111113),
        textSecondary = Color(0xFF6B7280),
        outline = Color(0xFFE5E7EB),
        pending = Color(0xFF7C3AED),
        pendingContainer = Color(0xFFEDE9FE),
        inProgress = Color(0xFFD97706),
        inProgressContainer = Color(0xFFFEF3C7),
        success = Color(0xFF16A34A),
        successContainer = Color(0xFFDCFCE7),
        error = Color(0xFFDC2626),
        errorContainer = Color(0xFFFEE2E2),
        info = Color(0xFF2563EB),
        infoContainer = Color(0xFFDBEAFE),
        gold = Color(0xFFF59E0B),
        isDark = false
    )
}

fun darkQwinkColors(accent: AccentChoice = AccentChoice.CORAL): QwinkColors {
    val (p, pDark) = when (accent) {
        AccentChoice.CORAL -> Color(0xFFFF5A5A) to Color(0xFFE03B3B)
        AccentChoice.INDIGO -> Color(0xFF6366F1) to Color(0xFF4F46E5)
        AccentChoice.EMERALD -> Color(0xFF34D399) to Color(0xFF10B981)
        AccentChoice.AMBER -> Color(0xFFFBBF24) to Color(0xFFF59E0B)
    }
    return QwinkColors(
        primary = p,
        primaryDark = pDark,
        onPrimary = Color.White,
        background = Color(0xFF0B0B0C),
        surface = Color(0xFF141416),
        surfaceVariant = Color(0xFF1E1E22),
        ink = Color(0xFF18181B),
        onInk = Color(0xFFFFFFFF),
        textPrimary = Color(0xFFF9FAFB),
        textSecondary = Color(0xFF9CA3AF),
        outline = Color(0xFF2A2A30),
        pending = Color(0xFFA78BFA),
        pendingContainer = Color(0xFF2E1065),
        inProgress = Color(0xFFFBBF24),
        inProgressContainer = Color(0xFF451A03),
        success = Color(0xFF4ADE80),
        successContainer = Color(0xFF052E16),
        error = Color(0xFFF87171),
        errorContainer = Color(0xFF450A0A),
        info = Color(0xFF60A5FA),
        infoContainer = Color(0xFF172554),
        gold = Color(0xFFFBBF24),
        isDark = true
    )
}

val LocalQwinkColors = staticCompositionLocalOf { lightQwinkColors() }
