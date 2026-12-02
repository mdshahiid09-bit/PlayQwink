package com.playqwink.free.core.prefs

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AccentChoice { CORAL, INDIGO, EMERALD, AMBER }
enum class DensityMode { COMFORTABLE, COMPACT }

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentChoice: AccentChoice = AccentChoice.CORAL,
    val densityMode: DensityMode = DensityMode.COMFORTABLE,
    val animationsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false
)

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("play_qwink_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private fun load(): AppSettingsState {
        return AppSettingsState(
            themeMode = ThemeMode.entries.getOrElse(prefs.getInt("theme_mode", 1)) { ThemeMode.LIGHT },
            accentChoice = AccentChoice.entries.getOrElse(prefs.getInt("accent_choice", 0)) { AccentChoice.CORAL },
            densityMode = DensityMode.entries.getOrElse(prefs.getInt("density_mode", 0)) { DensityMode.COMFORTABLE },
            animationsEnabled = prefs.getBoolean("animations_enabled", true),
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            onboardingCompleted = prefs.getBoolean("onboarding_completed", false)
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putInt("theme_mode", mode.ordinal) }
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setAccentChoice(choice: AccentChoice) {
        prefs.edit { putInt("accent_choice", choice.ordinal) }
        _state.value = _state.value.copy(accentChoice = choice)
    }

    fun setDensityMode(mode: DensityMode) {
        prefs.edit { putInt("density_mode", mode.ordinal) }
        _state.value = _state.value.copy(densityMode = mode)
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("animations_enabled", enabled) }
        _state.value = _state.value.copy(animationsEnabled = enabled)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("notifications_enabled", enabled) }
        _state.value = _state.value.copy(notificationsEnabled = enabled)
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit { putBoolean("onboarding_completed", completed) }
        _state.value = _state.value.copy(onboardingCompleted = completed)
    }
}
