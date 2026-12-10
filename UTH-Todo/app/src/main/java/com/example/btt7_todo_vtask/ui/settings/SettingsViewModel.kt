package com.example.btt7_todo_vtask.ui.settings

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.remote.FirebaseService
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppSettingsState
import com.example.btt7_todo_vtask.model.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class SettingsUiState(
    val user: UserProfile = AppDefaults.guestUserProfile,
    val settings: AppSettingsState = AppSettingsState(),
    val unreadNotificationCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
    authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val notificationsFlow = authRepository.session.flatMapLatest { session ->
        notificationRepository.observeNotifications(session.userId)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        authRepository.session,
        settingsRepository.settings,
        notificationsFlow
    ) { session, settings, notifications ->
        SettingsUiState(
            user = session.profile,
            settings = settings,
            unreadNotificationCount = notificationRepository.countUnread(notifications)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onThemeModeSelected(mode: String) = settingsRepository.setThemeMode(mode)
    fun onAccentColorSelected(color: Color) = settingsRepository.setAccentColor(color)
    fun onFontSizeScaleChanged(scale: Float) = settingsRepository.setFontSizeScale(scale)
    fun onReminderToggled(enabled: Boolean) = settingsRepository.setReminderEnabled(enabled)
    fun onSoundToggled(enabled: Boolean) = settingsRepository.setSoundEnabled(enabled)
    fun onDailySummaryToggled(enabled: Boolean) = settingsRepository.setDailySummaryEnabled(enabled)

    fun sendCrashlyticsTest(context: Context) {
        FirebaseService.recordNonFatalError(context)
    }
}

