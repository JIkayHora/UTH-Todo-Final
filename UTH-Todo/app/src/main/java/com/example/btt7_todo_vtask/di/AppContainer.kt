package com.example.btt7_todo_vtask.di

import android.content.Context
import com.example.btt7_todo_vtask.data.local.AppDatabase
import com.example.btt7_todo_vtask.data.local.AppPreferences
import com.example.btt7_todo_vtask.data.network.NetworkMonitor
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val preferences: AppPreferences by lazy { AppPreferences(appContext) }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(preferences)
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(preferences)
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepository(
            appContext = appContext,
            taskDao = database.taskDao(),
            preferences = preferences,
            networkMonitor = networkMonitor,
            authRepository = authRepository
        )
    }

    val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(
            appContext = appContext,
            notificationDao = database.notificationDao(),
            preferences = preferences,
            networkMonitor = networkMonitor,
            authRepository = authRepository
        )
    }
}

