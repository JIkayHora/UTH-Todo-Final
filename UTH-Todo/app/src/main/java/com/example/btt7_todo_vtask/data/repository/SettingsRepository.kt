package com.example.btt7_todo_vtask.data.repository

import androidx.compose.ui.graphics.Color
import com.example.btt7_todo_vtask.data.local.AppPreferences
import com.example.btt7_todo_vtask.model.AppSettingsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsRepository(
    private val preferences: AppPreferences
) {
    private val _settings = MutableStateFlow(preferences.loadSettings())
    val settings: StateFlow<AppSettingsState> = _settings.asStateFlow()

    fun setThemeMode(mode: String) {
        updateAndPersist { it.copy(themeMode = mode) }
    }

    fun setAccentColor(color: Color) {
        updateAndPersist { it.copy(accentColor = color) }
    }

    fun setFontSizeScale(scale: Float) {
        updateAndPersist { it.copy(fontSizeScale = scale) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        updateAndPersist { it.copy(reminderEnabled = enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        updateAndPersist { it.copy(soundEnabled = enabled) }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        updateAndPersist { it.copy(dailySummaryEnabled = enabled) }
    }

    private inline fun updateAndPersist(transform: (AppSettingsState) -> AppSettingsState) {
        _settings.update { current ->
            val updated = transform(current)
            preferences.saveSettings(updated)
            updated
        }
    }
}

