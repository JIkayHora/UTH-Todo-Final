package com.example.btt7_todo_vtask.ui.taskdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository
import com.example.btt7_todo_vtask.model.AppSettingsState
import com.example.btt7_todo_vtask.model.SubTaskItem
import com.example.btt7_todo_vtask.model.TodoTask
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDetailEditDraft(
    val isEditing: Boolean = false,
    val editedTitle: String = "",
    val editedNote: String = "",
    val editedDate: String = "",
    val editedTime: String = "",
    val editedReminder: Boolean = false,
    val editedReminderTime: String = "Trước 15 phút",
    val showEditReminderMenu: Boolean = false,
    val newSubTaskTitle: String = "",
    val showDeleteConfirm: Boolean = false
)

data class TaskDetailUiState(
    val task: TodoTask? = null,
    val isLoaded: Boolean = false,
    val draft: TaskDetailEditDraft = TaskDetailEditDraft(),
    val settings: AppSettingsState = AppSettingsState()
)

sealed interface TaskDetailUiEvent {
    data class ShowMessage(val message: String) : TaskDetailUiEvent
    data object TaskDeleted : TaskDetailUiEvent
}

class TaskDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val taskId: String = savedStateHandle["taskId"] ?: ""
    private val draft = MutableStateFlow(TaskDetailEditDraft())
    private val hasLoadedOnce = MutableStateFlow(false)

    private val _events = Channel<TaskDetailUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<TaskDetailUiState> = combine(
        taskRepository.observeTaskById(taskId),
        draft,
        settingsRepository.settings,
        hasLoadedOnce
    ) { task, currentDraft, settings, loaded ->
        if (task != null && !loaded) {
            hasLoadedOnce.value = true
            if (!currentDraft.isEditing) {
                draft.value = currentDraft.copy(
                    editedTitle = task.title,
                    editedNote = task.note,
                    editedDate = task.date,
                    editedTime = task.time,
                    editedReminder = task.reminder,
                    editedReminderTime = task.reminderTime
                )
            }
        }
        TaskDetailUiState(
            task = task,
            isLoaded = loaded || task != null,
            draft = currentDraft,
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskDetailUiState())

    init {
        if (taskId.isNotBlank()) {
            viewModelScope.launch {
                taskRepository.refreshTaskDetailFromApi(taskId)
            }
        }
    }

    fun toggleEditMode() {
        val current = uiState.value
        val task = current.task ?: return
        if (current.draft.isEditing) {
            val d = current.draft
            val updated = task.copy(
                title = d.editedTitle.trim().ifBlank { task.title },
                note = d.editedNote,
                date = d.editedDate.trim().ifBlank { task.date },
                time = d.editedTime.trim().ifBlank { task.time },
                reminder = d.editedReminder,
                reminderTime = d.editedReminderTime
            )
            viewModelScope.launch {
                taskRepository.updateTask(updated)
                _events.send(TaskDetailUiEvent.ShowMessage("Đã cập nhật công việc!"))
            }
            draft.update { it.copy(isEditing = false, showEditReminderMenu = false) }
        } else {
            draft.update {
                it.copy(
                    isEditing = true,
                    editedTitle = task.title,
                    editedNote = task.note,
                    editedDate = task.date,
                    editedTime = task.time,
                    editedReminder = task.reminder,
                    editedReminderTime = task.reminderTime
                )
            }
        }
    }

    fun onEditedTitleChanged(value: String) = draft.update { it.copy(editedTitle = value) }
    fun onEditedNoteChanged(value: String) = draft.update { it.copy(editedNote = value) }
    fun onEditedDateChanged(value: String) = draft.update { it.copy(editedDate = value) }
    fun onEditedTimeChanged(value: String) = draft.update { it.copy(editedTime = value) }
    fun onEditedReminderChanged(enabled: Boolean) = draft.update { it.copy(editedReminder = enabled) }
    fun onShowEditReminderMenu(show: Boolean) = draft.update { it.copy(showEditReminderMenu = show) }
    fun onEditedReminderTimeSelected(option: String) =
        draft.update { it.copy(editedReminderTime = option, showEditReminderMenu = false) }

    fun onNewSubTaskTitleChanged(value: String) = draft.update { it.copy(newSubTaskTitle = value) }
    fun onShowDeleteConfirm(show: Boolean) = draft.update { it.copy(showDeleteConfirm = show) }

    fun toggleSubTask(subTaskId: String) {
        val task = uiState.value.task ?: return
        val updatedSubs = task.subTasks.map {
            if (it.id == subTaskId) it.copy(isCompleted = !it.isCompleted) else it
        }
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(subTasks = updatedSubs))
        }
    }

    fun deleteSubTask(subTaskId: String) {
        val task = uiState.value.task ?: return
        val updatedSubs = task.subTasks.filterNot { it.id == subTaskId }
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(subTasks = updatedSubs))
        }
    }

    fun addSubTask() {
        val task = uiState.value.task ?: return
        val title = draft.value.newSubTaskTitle.trim()
        if (title.isBlank()) return
        val newSub = SubTaskItem(
            id = "${task.id}_sub_${System.currentTimeMillis()}",
            title = title,
            isCompleted = false
        )
        draft.update { it.copy(newSubTaskTitle = "") }
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(subTasks = task.subTasks + newSub))
        }
    }

    fun toggleCompleted() {
        val task = uiState.value.task ?: return
        val newDone = !task.isCompleted
        viewModelScope.launch {
            taskRepository.toggleTaskStatus(task, explicitStatus = newDone)
            _events.send(
                TaskDetailUiEvent.ShowMessage(
                    if (newDone) "Đã hoàn thành công việc!" else "Đã chuyển về chưa xong"
                )
            )
        }
    }

    fun confirmDeleteTask() {
        val task = uiState.value.task ?: return
        draft.update { it.copy(showDeleteConfirm = false) }
        viewModelScope.launch {
            taskRepository.deleteTask(task.id)
            _events.send(TaskDetailUiEvent.ShowMessage("Đã xóa công việc!"))
            _events.send(TaskDetailUiEvent.TaskDeleted)
        }
    }
}

