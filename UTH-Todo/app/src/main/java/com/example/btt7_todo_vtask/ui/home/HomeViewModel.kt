package com.example.btt7_todo_vtask.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.network.NetworkMonitor
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppSettingsState
import com.example.btt7_todo_vtask.model.TodoTask
import com.example.btt7_todo_vtask.model.UserProfile
import com.example.btt7_todo_vtask.model.isTaskForToday
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val user: UserProfile = AppDefaults.guestUserProfile,
    val settings: AppSettingsState = AppSettingsState(),
    val dateText: String = AppDefaults.homeData.dateText,
    val progressTitle: String = AppDefaults.homeData.progressTitle,
    val progressEncourage: String = AppDefaults.homeData.progressEncourage,
    val todaySectionTitle: String = AppDefaults.homeData.todaySectionTitle,
    val seeAllText: String = AppDefaults.homeData.seeAllText,
    val displayTasks: List<TodoTask> = emptyList(),
    val hasTodayTasks: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val progressPercent: Int = 0,
    val studyRemaining: Int = 0,
    val lifeRemaining: Int = 0,
    val unreadNotificationCount: Int = 0,
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val pendingSyncCount: Int = 0
)

sealed interface HomeUiEvent {
    data class ShowMessage(val message: String) : HomeUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    settingsRepository: SettingsRepository,
    private val notificationRepository: NotificationRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _events = Channel<HomeUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val isManualRefreshing = MutableStateFlow(false)

    private val tasksFlow = authRepository.session.flatMapLatest { session ->
        taskRepository.observeTasks(session.userId)
    }

    private val pendingSyncFlow = authRepository.session.flatMapLatest { session ->
        taskRepository.observePendingSyncCount(session.userId)
    }

    private val unreadCountFlow = authRepository.session.flatMapLatest { session ->
        notificationRepository.observeNotifications(session.userId)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        authRepository.session,
        tasksFlow,
        settingsRepository.settings,
        unreadCountFlow,
        taskRepository.remoteEncourageText,
        taskRepository.remoteTodayTitle,
        networkMonitor.isOnline,
        taskRepository.isSyncing,
        pendingSyncFlow,
        isManualRefreshing
    ) { values ->
        val session = values[0] as com.example.btt7_todo_vtask.model.UserSession
        @Suppress("UNCHECKED_CAST")
        val tasks = values[1] as List<TodoTask>
        val settings = values[2] as AppSettingsState
        @Suppress("UNCHECKED_CAST")
        val notifications = values[3] as List<com.example.btt7_todo_vtask.model.AppNotification>
        val encourage = values[4] as String
        val todayTitle = values[5] as String
        val isOnline = values[6] as Boolean
        val isSyncing = values[7] as Boolean
        val pendingCount = values[8] as Int
        val refreshing = values[9] as Boolean

        val todayTasks = tasks.filter { isTaskForToday(it.date) }
        val displayTasks = if (todayTasks.isNotEmpty()) todayTasks else tasks.filter { !it.isCompleted }
        val completedCount = if (todayTasks.isNotEmpty()) todayTasks.count { it.isCompleted } else tasks.count { it.isCompleted }
        val totalCount = if (todayTasks.isNotEmpty()) todayTasks.size else tasks.size
        val progressPercent = if (totalCount > 0) (completedCount * 100) / totalCount else 0
        val studyRemaining = tasks.count { it.category.tagName == AppDefaults.studyCategory.tagName && !it.isCompleted }
        val lifeRemaining = tasks.count { it.category.tagName == AppDefaults.lifeCategory.tagName && !it.isCompleted }

        HomeUiState(
            isLoading = refreshing || (isSyncing && tasks.isEmpty()),
            user = session.profile,
            settings = settings,
            progressEncourage = encourage,
            todaySectionTitle = todayTitle,
            displayTasks = displayTasks,
            hasTodayTasks = todayTasks.isNotEmpty(),
            completedCount = completedCount,
            totalCount = totalCount,
            progressPercent = progressPercent,
            studyRemaining = studyRemaining,
            lifeRemaining = lifeRemaining,
            unreadNotificationCount = notificationRepository.countUnread(notifications),
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingSyncCount = pendingCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun toggleTask(task: TodoTask) {
        viewModelScope.launch {
            taskRepository.toggleTaskStatus(task)
        }
    }

    fun refreshTasks() {
        viewModelScope.launch {
            isManualRefreshing.value = true
            try {
                val ok = taskRepository.syncPendingAndRefresh(authRepository.getCurrentUserId())
                _events.send(
                    HomeUiEvent.ShowMessage(
                        if (ok) "Đã đồng bộ dữ liệu với máy chủ!" else "Đang ngoại tuyến, dữ liệu được lưu cục bộ."
                    )
                )
            } finally {
                isManualRefreshing.value = false
            }
        }
    }

    fun refreshRemoteConfig() {
        taskRepository.refreshRemoteConfig {
            viewModelScope.launch {
                _events.send(HomeUiEvent.ShowMessage("Đã đồng bộ Remote Config!"))
            }
        }
    }
}

