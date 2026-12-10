package com.example.btt7_todo_vtask.ui.tasklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppSettingsState
import com.example.btt7_todo_vtask.model.TodoTask
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TaskListUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedFilter: String = "Tất cả",
    val pendingTasks: List<TodoTask> = emptyList(),
    val completedTasks: List<TodoTask> = emptyList(),
    val totalPendingCount: Int = 0,
    val unreadNotificationCount: Int = 0,
    val settings: AppSettingsState = AppSettingsState()
)

@OptIn(ExperimentalCoroutinesApi::class)
class TaskListViewModel(
    authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    settingsRepository: SettingsRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow("Tất cả")

    private val tasksFlow = authRepository.session.flatMapLatest { session ->
        taskRepository.observeTasks(session.userId)
    }

    private val notificationsFlow = authRepository.session.flatMapLatest { session ->
        notificationRepository.observeNotifications(session.userId)
    }

    val uiState: StateFlow<TaskListUiState> = combine(
        tasksFlow,
        searchQuery,
        selectedFilter,
        settingsRepository.settings,
        notificationsFlow,
        taskRepository.isSyncing
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val tasks = values[0] as List<TodoTask>
        val query = values[1] as String
        val filter = values[2] as String
        val settings = values[3] as AppSettingsState
        @Suppress("UNCHECKED_CAST")
        val notifications = values[4] as List<com.example.btt7_todo_vtask.model.AppNotification>
        val isSyncing = values[5] as Boolean

        val filtered = tasks.filter { task ->
            val matchesSearch = task.title.contains(query, ignoreCase = true) ||
                task.note.contains(query, ignoreCase = true)
            val matchesCategory = when (filter) {
                "Học tập" -> task.category.tagName == AppDefaults.studyCategory.tagName
                "Cuộc sống" -> task.category.tagName == AppDefaults.lifeCategory.tagName
                else -> true
            }
            matchesSearch && matchesCategory
        }

        TaskListUiState(
            isLoading = isSyncing && tasks.isEmpty(),
            searchQuery = query,
            selectedFilter = filter,
            pendingTasks = filtered.filter { !it.isCompleted },
            completedTasks = filtered.filter { it.isCompleted },
            totalPendingCount = tasks.count { !it.isCompleted },
            unreadNotificationCount = notificationRepository.countUnread(notifications),
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: String) {
        selectedFilter.value = filter
    }

    fun toggleTask(task: TodoTask) {
        viewModelScope.launch {
            taskRepository.toggleTaskStatus(task)
        }
    }
}

