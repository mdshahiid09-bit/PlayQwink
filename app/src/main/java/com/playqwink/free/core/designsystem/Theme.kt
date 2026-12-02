package com.playqwink.free.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.playqwink.free.core.prefs.AccentChoice
import com.playqwink.free.core.prefs.DensityMode
import com.playqwink.free.core.prefs.ThemeMode

@Composable
fun PlayQwinkTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentChoice: AccentChoice = AccentChoice.CORAL,
    densityMode: DensityMode = DensityMode.COMFORTABLE,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val qwinkColors = if (isDark) darkQwinkColors(accentChoice) else lightQwinkColors(accentChoice)
    val dimens = if (densityMode == DensityMode.COMPACT) {
        QwinkDimens(lg = 12.dp, cardPadding = 12.dp, gutter = 14.dp)
    } else {
        QwinkDimens()
    }

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = qwinkColors.primary,
            onPrimary = qwinkColors.onPrimary,
            background = qwinkColors.background,
            surface = qwinkColors.surface,
            surfaceVariant = qwinkColors.surfaceVariant,
            onBackground = qwinkColors.textPrimary,
            onSurface = qwinkColors.textPrimary,
            onSurfaceVariant = qwinkColors.textSecondary,
            outline = qwinkColors.outline,
            error = qwinkColors.error
        )
    } else {
        lightColorScheme(
            primary = qwinkColors.primary,
            onPrimary = qwinkColors.onPrimary,
            background = qwinkColors.background,
            surface = qwinkColors.surface,
            surfaceVariant = qwinkColors.surfaceVariant,
            onBackground = qwinkColors.textPrimary,
            onSurface = qwinkColors.textPrimary,
            onSurfaceVariant = qwinkColors.textSecondary,
            outline = qwinkColors.outline,
            error = qwinkColors.error
        )
    }

    CompositionLocalProvider(
        LocalQwinkColors provides qwinkColors,
        LocalDimens provides dimens,
        LocalAnimationsEnabled provides animationsEnabled
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = QwinkTypography,
            shapes = MaterialShapes,
            content = content
        )
    }
}

object QwinkTheme {
    val colors: QwinkColors
        @Composable get() = LocalQwinkColors.current
    val dimens: QwinkDimens
        @Composable get() = LocalDimens.current
    val animationsEnabled: Boolean
        @Composable get() = LocalAnimationsEnabled.current
}
