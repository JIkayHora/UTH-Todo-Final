package com.example.btt7_todo_vtask.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.network.NetworkMonitor
import com.example.btt7_todo_vtask.data.remote.FirebaseService
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppNotification
import com.example.btt7_todo_vtask.model.AppSettingsState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val notificationRepository: NotificationRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val settings: StateFlow<AppSettingsState> = settingsRepository.settings
    val pendingRoute: StateFlow<String?> = notificationRepository.pendingRoute
    val latestInAppReminder: StateFlow<AppNotification?> = notificationRepository.latestInAppReminder
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    /**
     * If the user has an active saved login session, skip splash/onboarding/login
     * and open Home directly upon relaunching the app.
     */
    val startDestination: String =
        if (authRepository.session.value.isLoggedIn) AppDefaults.homeData.route else AppDefaults.startData.route

    init {
        viewModelScope.launch {
            authRepository.session
                .map { it.isLoggedIn to it.userId }
                .distinctUntilChanged()
                .collect { (isLoggedIn, userId) ->
                    if (isLoggedIn) {
                        taskRepository.startSyncForUser(userId)
                        notificationRepository.startListeningForUser(userId)
                    }
                }
        }

        taskRepository.refreshRemoteConfig()
        FirebaseService.initCloudMessaging { token ->
            notificationRepository.setFcmToken(token)
        }
    }

    fun consumePendingRoute() {
        notificationRepository.setPendingRoute(null)
    }

    fun dismissInAppReminder() {
        notificationRepository.dismissInAppReminder()
    }
}

