package com.example.btt7_todo_vtask.data.repository

import android.content.Context
import android.util.Log
import com.example.btt7_todo_vtask.data.local.AppPreferences
import com.example.btt7_todo_vtask.data.local.TaskDao
import com.example.btt7_todo_vtask.data.local.toEntity
import com.example.btt7_todo_vtask.data.network.NetworkMonitor
import com.example.btt7_todo_vtask.data.remote.FirebaseService
import com.example.btt7_todo_vtask.data.remote.MockTeachApiService
import com.example.btt7_todo_vtask.model.SyncStatus
import com.example.btt7_todo_vtask.model.TodoTask
import com.example.btt7_todo_vtask.service.TaskAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TaskRepository(
    private val appContext: Context,
    private val taskDao: TaskDao,
    private val preferences: AppPreferences,
    private val networkMonitor: NetworkMonitor,
    private val authRepository: AuthRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _remoteEncourageText = MutableStateFlow(preferences.getRemoteEncourageText())
    val remoteEncourageText: StateFlow<String> = _remoteEncourageText.asStateFlow()

    private val _remoteTodayTitle = MutableStateFlow(preferences.getRemoteTodayTitle())
    val remoteTodayTitle: StateFlow<String> = _remoteTodayTitle.asStateFlow()

    private var listeningUserId: String? = null

    init {
        // Auto-sync whenever network connectivity returns
        scope.launch {
            networkMonitor.isOnline
                .collect { online ->
                    if (online && authRepository.session.value.isLoggedIn) {
                        val userId = authRepository.getCurrentUserId()
                        syncPendingAndRefresh(userId)
                    }
                }
        }
    }

    fun observeTasks(userId: String): Flow<List<TodoTask>> =
        taskDao.observeTasks(userId).map { entities -> entities.map { it.toDomain() } }

    fun observeTaskById(taskId: String): Flow<TodoTask?> =
        taskDao.observeTaskById(taskId).map { it?.toDomain() }

    fun observePendingSyncCount(userId: String): Flow<Int> =
        taskDao.observePendingSyncCount(userId)

    fun startSyncForUser(userId: String) {
        if (listeningUserId != userId) {
            listeningUserId = userId
            FirebaseService.listenToTasks(userId) { remoteTasks ->
                scope.launch {
                    mergeRemoteTasksIntoRoom(userId, remoteTasks)
                }
            }
        }
        scope.launch {
            if (networkMonitor.isOnline.value) {
                syncPendingAndRefresh(userId)
            }
        }
    }

    fun stopSync() {
        listeningUserId = null
        FirebaseService.stopListeningToTasks()
    }

    suspend fun addTask(task: TodoTask) {
        val userId = authRepository.getCurrentUserId()
        val nowTask = task.copy(syncStatus = SyncStatus.PENDING_UPSERT, updatedAt = System.currentTimeMillis())
        taskDao.upsertTask(nowTask.toEntity(userId, SyncStatus.PENDING_UPSERT))
        scheduleOrCancelAlarm(nowTask)

        if (networkMonitor.isOnline.value) {
            syncSingleUpsert(userId, nowTask)
        }
    }

    suspend fun updateTask(task: TodoTask) {
        val userId = authRepository.getCurrentUserId()
        val nowTask = task.copy(syncStatus = SyncStatus.PENDING_UPSERT, updatedAt = System.currentTimeMillis())
        taskDao.upsertTask(nowTask.toEntity(userId, SyncStatus.PENDING_UPSERT))
        scheduleOrCancelAlarm(nowTask)

        if (networkMonitor.isOnline.value) {
            syncSingleUpsert(userId, nowTask, isPatch = true)
        }
    }

    suspend fun toggleTaskStatus(task: TodoTask, explicitStatus: Boolean? = null) {
        val userId = authRepository.getCurrentUserId()
        val newDone = explicitStatus ?: !task.isCompleted
        val updated = task.copy(
            isCompleted = newDone,
            syncStatus = SyncStatus.PENDING_UPSERT,
            updatedAt = System.currentTimeMillis()
        )
        taskDao.upsertTask(updated.toEntity(userId, SyncStatus.PENDING_UPSERT))
        scheduleOrCancelAlarm(updated)
        FirebaseService.logEvent(appContext, "toggle_task", "task_title", updated.title)

        if (networkMonitor.isOnline.value) {
            MockTeachApiService.patchTaskStatus(updated.id, newDone)
            val ok = FirebaseService.upsertTaskAwait(userId, updated)
            if (ok) {
                taskDao.updateSyncStatus(updated.id, SyncStatus.SYNCED.name)
            }
        }
    }

    suspend fun deleteTask(taskId: String) {
        if (taskId.isBlank()) return
        val userId = authRepository.getCurrentUserId()
        TaskAlarmScheduler.cancelTaskReminder(appContext, taskId)

        val existing = taskDao.getTaskById(taskId)
        if (existing != null) {
            taskDao.upsertTask(
                existing.copy(
                    syncStatus = SyncStatus.PENDING_DELETE.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        if (networkMonitor.isOnline.value) {
            MockTeachApiService.deleteTask(taskId)
            val ok = FirebaseService.deleteTaskAwait(userId, taskId)
            if (ok) {
                taskDao.hardDeleteTask(taskId)
            }
        }
        FirebaseService.logEvent(appContext, "delete_task", "task_id", taskId)
    }

    suspend fun syncPendingAndRefresh(userId: String = authRepository.getCurrentUserId()): Boolean {
        if (!networkMonitor.checkCurrentConnectivity()) return false
        return syncMutex.withLock {
            _isSyncing.value = true
            try {
                // 1. Push all local offline mutations to server first
                val pending = taskDao.getPendingSyncTasks(userId)
                for (entity in pending) {
                    when (entity.syncStatus) {
                        SyncStatus.PENDING_DELETE.name -> {
                            MockTeachApiService.deleteTask(entity.id)
                            val ok = FirebaseService.deleteTaskAwait(userId, entity.id)
                            if (ok) {
                                taskDao.hardDeleteTask(entity.id)
                            }
                        }
                        SyncStatus.PENDING_UPSERT.name -> {
                            val domain = entity.toDomain()
                            MockTeachApiService.createTask(domain)
                            MockTeachApiService.patchTaskFull(domain.id, domain)
                            val ok = FirebaseService.upsertTaskAwait(userId, domain)
                            if (ok) {
                                taskDao.updateSyncStatus(entity.id, SyncStatus.SYNCED.name)
                            }
                        }
                    }
                }

                // 2. Pull from MockTeachApiService and merge safely into Room
                MockTeachApiService.fetchTasks().onSuccess { apiTasks ->
                    if (apiTasks.isNotEmpty()) {
                        mergeRemoteTasksIntoRoom(userId, apiTasks)
                    }
                }
                true
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi đồng bộ: ${e.message}")
                false
            } finally {
                _isSyncing.value = false
            }
        }
    }

    suspend fun refreshTaskDetailFromApi(taskId: String) {
        if (!networkMonitor.isOnline.value) return
        val local = taskDao.getTaskById(taskId)
        if (local != null && local.syncStatus != SyncStatus.SYNCED.name) return

        MockTeachApiService.fetchTaskDetail(taskId).onSuccess { apiTask ->
            val userId = authRepository.getCurrentUserId()
            taskDao.upsertTask(apiTask.toEntity(userId, SyncStatus.SYNCED))
            scheduleOrCancelAlarm(apiTask)
        }
    }

    fun refreshRemoteConfig(onDone: (() -> Unit)? = null) {
        FirebaseService.fetchRemoteConfig { encourage, sectionTitle ->
            _remoteEncourageText.value = encourage
            _remoteTodayTitle.value = sectionTitle
            preferences.saveRemoteConfigCache(encourage, sectionTitle)
            onDone?.invoke()
        }
    }

    private suspend fun syncSingleUpsert(userId: String, task: TodoTask, isPatch: Boolean = false) {
        if (isPatch) {
            MockTeachApiService.patchTaskFull(task.id, task)
        } else {
            MockTeachApiService.createTask(task)
            FirebaseService.logEvent(appContext, "add_new_task", "task_title", task.title)
        }
        val ok = FirebaseService.upsertTaskAwait(userId, task)
        if (ok) {
            taskDao.updateSyncStatus(task.id, SyncStatus.SYNCED.name)
        }
    }

    private suspend fun mergeRemoteTasksIntoRoom(userId: String, remoteTasks: List<TodoTask>) {
        if (remoteTasks.isEmpty()) return
        val localMap = taskDao.getAllTasksForUser(userId).associateBy { it.id }
        val toUpsert = mutableListOf<com.example.btt7_todo_vtask.data.local.TaskEntity>()

        for (remote in remoteTasks) {
            val local = localMap[remote.id]
            // Preserve local offline edits or pending deletes until they are synced to server
            if (local != null && local.syncStatus != SyncStatus.SYNCED.name) {
                continue
            }
            val merged = remote.copy(
                syncStatus = SyncStatus.SYNCED,
                updatedAt = local?.updatedAt ?: System.currentTimeMillis()
            )
            toUpsert.add(merged.toEntity(userId, SyncStatus.SYNCED))
            scheduleOrCancelAlarm(merged)
        }

        if (toUpsert.isNotEmpty()) {
            taskDao.upsertTasks(toUpsert)
        }
    }

    private fun scheduleOrCancelAlarm(task: TodoTask) {
        if (task.reminder && !task.isCompleted) {
            TaskAlarmScheduler.scheduleTaskReminder(
                context = appContext,
                taskId = task.id,
                title = task.title,
                categoryName = task.category.tagName,
                date = task.date,
                time = task.time,
                reminder = true,
                reminderTime = task.reminderTime,
                isCompleted = false
            )
        } else {
            TaskAlarmScheduler.cancelTaskReminder(appContext, task.id)
        }
    }

    companion object {
        private const val TAG = "TaskRepository"
    }
}

