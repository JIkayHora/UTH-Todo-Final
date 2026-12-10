package com.example.btt7_todo_vtask.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.btt7_todo_vtask.TodoApplication
import com.example.btt7_todo_vtask.addtask.AddTaskViewModel
import com.example.btt7_todo_vtask.notification.NotificationViewModel
import com.example.btt7_todo_vtask.ui.MainViewModel
import com.example.btt7_todo_vtask.ui.auth.AuthViewModel
import com.example.btt7_todo_vtask.ui.home.HomeViewModel
import com.example.btt7_todo_vtask.ui.profile.ProfileViewModel
import com.example.btt7_todo_vtask.ui.settings.SettingsViewModel
import com.example.btt7_todo_vtask.ui.taskdetail.TaskDetailViewModel
import com.example.btt7_todo_vtask.ui.tasklist.TaskListViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val container = todoApplication().container
            MainViewModel(
                authRepository = container.authRepository,
                settingsRepository = container.settingsRepository,
                taskRepository = container.taskRepository,
                notificationRepository = container.notificationRepository,
                networkMonitor = container.networkMonitor
            )
        }
        initializer {
            val container = todoApplication().container
            AuthViewModel(
                authRepository = container.authRepository,
                taskRepository = container.taskRepository,
                notificationRepository = container.notificationRepository
            )
        }
        initializer {
            val container = todoApplication().container
            HomeViewModel(
                authRepository = container.authRepository,
                taskRepository = container.taskRepository,
                settingsRepository = container.settingsRepository,
                notificationRepository = container.notificationRepository,
                networkMonitor = container.networkMonitor
            )
        }
        initializer {
            val container = todoApplication().container
            TaskListViewModel(
                authRepository = container.authRepository,
                taskRepository = container.taskRepository,
                settingsRepository = container.settingsRepository,
                notificationRepository = container.notificationRepository
            )
        }
        initializer {
            val container = todoApplication().container
            TaskDetailViewModel(
                savedStateHandle = createSavedStateHandle(),
                taskRepository = container.taskRepository,
                settingsRepository = container.settingsRepository
            )
        }
        initializer {
            val container = todoApplication().container
            AddTaskViewModel(
                taskRepository = container.taskRepository,
                settingsRepository = container.settingsRepository
            )
        }
        initializer {
            val container = todoApplication().container
            NotificationViewModel(
                authRepository = container.authRepository,
                notificationRepository = container.notificationRepository,
                settingsRepository = container.settingsRepository
            )
        }
        initializer {
            val container = todoApplication().container
            SettingsViewModel(
                authRepository = container.authRepository,
                settingsRepository = container.settingsRepository,
                notificationRepository = container.notificationRepository
            )
        }
        initializer {
            val container = todoApplication().container
            ProfileViewModel(
                authRepository = container.authRepository,
                taskRepository = container.taskRepository,
                settingsRepository = container.settingsRepository,
                networkMonitor = container.networkMonitor
            )
        }
    }
}

private fun CreationExtras.todoApplication(): TodoApplication =
    this[APPLICATION_KEY] as TodoApplication

