package com.example.btt7_todo_vtask.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.network.NetworkMonitor
import com.example.btt7_todo_vtask.data.remote.FirebaseService
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppSettingsState
import com.example.btt7_todo_vtask.model.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserProfile = AppDefaults.guestUserProfile,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val completionRate: String = "0%",
    val settings: AppSettingsState = AppSettingsState(),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val pendingSyncCount: Int = 0
)

sealed interface ProfileUiEvent {
    data class ShowMessage(val message: String) : ProfileUiEvent
    data object LoggedOut : ProfileUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    settingsRepository: SettingsRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _events = Channel<ProfileUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val tasksFlow = authRepository.session.flatMapLatest { session ->
        taskRepository.observeTasks(session.userId)
    }

    private val pendingSyncFlow = authRepository.session.flatMapLatest { session ->
        taskRepository.observePendingSyncCount(session.userId)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.session,
        tasksFlow,
        settingsRepository.settings,
        networkMonitor.isOnline,
        taskRepository.isSyncing,
        pendingSyncFlow
    ) { values ->
        val session = values[0] as com.example.btt7_todo_vtask.model.UserSession
        @Suppress("UNCHECKED_CAST")
        val tasks = values[1] as List<com.example.btt7_todo_vtask.model.TodoTask>
        val settings = values[2] as AppSettingsState
        val isOnline = values[3] as Boolean
        val isSyncing = values[4] as Boolean
        val pendingCount = values[5] as Int

        val completed = tasks.count { it.isCompleted }
        val total = tasks.size
        val rate = if (total > 0) "${(completed * 100) / total}%" else session.profile.completionRate

        ProfileUiState(
            user = session.profile,
            completedCount = completed,
            totalCount = total,
            completionRate = rate,
            settings = settings,
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingSyncCount = pendingCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun syncNow() {
        viewModelScope.launch {
            val ok = taskRepository.syncPendingAndRefresh(authRepository.getCurrentUserId())
            _events.send(
                ProfileUiEvent.ShowMessage(
                    if (ok) "Đã đồng bộ dữ liệu với máy chủ!" else "Không có mạng, dữ liệu vẫn an toàn cục bộ."
                )
            )
        }
    }

    fun logout() {
        taskRepository.stopSync()
        FirebaseService.stopListeningToNotifications()
        authRepository.logout()
        viewModelScope.launch {
            _events.send(ProfileUiEvent.ShowMessage("Đã đăng xuất!"))
            _events.send(ProfileUiEvent.LoggedOut)
        }
    }
}

