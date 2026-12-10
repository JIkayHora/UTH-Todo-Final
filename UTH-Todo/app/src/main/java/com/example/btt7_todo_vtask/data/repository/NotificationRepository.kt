package com.example.btt7_todo_vtask.data.repository

import android.content.Context
import com.example.btt7_todo_vtask.data.local.AppPreferences
import com.example.btt7_todo_vtask.data.local.NotificationDao
import com.example.btt7_todo_vtask.data.local.toEntity
import com.example.btt7_todo_vtask.data.network.NetworkMonitor
import com.example.btt7_todo_vtask.data.remote.FirebaseService
import com.example.btt7_todo_vtask.model.AppNotification
import com.example.btt7_todo_vtask.model.SyncStatus
import com.example.btt7_todo_vtask.service.NotificationManagerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationRepository(
    private val appContext: Context,
    private val notificationDao: NotificationDao,
    private val preferences: AppPreferences,
    private val networkMonitor: NetworkMonitor,
    private val authRepository: AuthRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _latestInAppReminder = MutableStateFlow<AppNotification?>(null)
    val latestInAppReminder: StateFlow<AppNotification?> = _latestInAppReminder.asStateFlow()

    private val _pendingRoute = MutableStateFlow<String?>(null)
    val pendingRoute: StateFlow<String?> = _pendingRoute.asStateFlow()

    private val _currentFcmToken = MutableStateFlow("")
    val currentFcmToken: StateFlow<String> = _currentFcmToken.asStateFlow()

    private var listeningUserId: String? = null

    init {
        scope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online && authRepository.session.value.isLoggedIn) {
                    syncPendingNotifications(authRepository.getCurrentUserId())
                }
            }
        }
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        notificationDao.observeNotifications(userId).map { list -> list.map { it.toDomain() } }

    fun setPendingRoute(route: String?) {
        _pendingRoute.value = route
    }

    fun dismissInAppReminder() {
        _latestInAppReminder.value = null
    }

    fun setFcmToken(token: String) {
        _currentFcmToken.value = token
    }

    fun startListeningForUser(userId: String) {
        if (listeningUserId == userId) return
        listeningUserId = userId

        scope.launch {
            seedInitialNotificationsIfNeeded(userId)
        }

        FirebaseService.listenToNotificationsForUser(
            userId = userId,
            onUserNotifications = { remoteList ->
                scope.launch {
                    val localMap = notificationDao.getAllForUser(userId).associateBy { it.id }
                    val entities = remoteList.mapNotNull { remote ->
                        val local = localMap[remote.id]
                        if (local != null && local.syncStatus != SyncStatus.SYNCED.name) {
                            null
                        } else {
                            remote.toEntity(userId, SyncStatus.SYNCED)
                        }
                    }
                    if (entities.isNotEmpty()) {
                        preferences.setSeededInitialNotifications(userId, true)
                        notificationDao.upsertNotifications(entities)
                    }
                }
            },
            onNewGlobalServerNotifications = { globalList, wasInitial ->
                scope.launch {
                    val localIds = notificationDao.getAllForUser(userId).map { it.id }.toSet()
                    val newEntities = globalList.filter { !localIds.contains(it.id) }
                    if (newEntities.isNotEmpty()) {
                        preferences.setSeededInitialNotifications(userId, true)
                        notificationDao.upsertNotifications(newEntities.map { it.toEntity(userId, SyncStatus.SYNCED) })
                        if (!wasInitial) {
                            for (item in newEntities.filter { !it.isRead }) {
                                NotificationManagerHelper.showSystemNotification(appContext, item.title, item.message)
                            }
                        }
                    }
                }
            }
        )
    }

    fun stopListening() {
        listeningUserId = null
        FirebaseService.stopListeningToNotifications()
        _latestInAppReminder.value = null
    }

    fun addNotification(
        title: String,
        message: String,
        type: String = "fcm",
        deadlineMs: Long = 0L,
        taskTime: String = ""
    ) {
        val userId = authRepository.getCurrentUserId()
        val sdf = SimpleDateFormat("HH:mm - dd/MM", Locale.getDefault())
        val item = AppNotification(
            id = System.currentTimeMillis().toString(),
            title = title.ifBlank { "Thông báo từ UTH Todo" },
            message = message,
            time = sdf.format(Date()),
            isRead = false,
            type = type,
            deadlineMs = deadlineMs,
            taskTime = taskTime
        )
        if (type == "reminder") {
            _latestInAppReminder.value = item
        }
        scope.launch {
            preferences.setSeededInitialNotifications(userId, true)
            notificationDao.upsertNotification(item.toEntity(userId, SyncStatus.PENDING_UPSERT))
            if (networkMonitor.isOnline.value) {
                val ok = FirebaseService.saveNotificationAwait(userId, item)
                if (ok) {
                    notificationDao.updateSyncStatus(userId, item.id, SyncStatus.SYNCED.name)
                }
            }
        }
    }

    fun markAsRead(id: String) {
        val userId = authRepository.getCurrentUserId()
        scope.launch {
            notificationDao.markAsRead(userId, id, SyncStatus.PENDING_UPSERT.name)
            if (networkMonitor.isOnline.value) {
                val ok = FirebaseService.markNotificationAsReadAwait(userId, id)
                if (ok) {
                    notificationDao.updateSyncStatus(userId, id, SyncStatus.SYNCED.name)
                }
            }
        }
    }

    fun markAllAsRead(allIds: List<String>) {
        val userId = authRepository.getCurrentUserId()
        scope.launch {
            notificationDao.markAllAsRead(userId, SyncStatus.PENDING_UPSERT.name)
            if (networkMonitor.isOnline.value) {
                val ok = FirebaseService.markAllNotificationsAsReadAwait(userId, allIds)
                if (ok) {
                    notificationDao.updateReadSyncStatus(
                        userId = userId,
                        fromStatus = SyncStatus.PENDING_UPSERT.name,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                }
            }
        }
    }

    fun deleteNotification(id: String) {
        val userId = authRepository.getCurrentUserId()
        scope.launch {
            notificationDao.markDeleted(userId, id, SyncStatus.PENDING_DELETE.name)
            if (networkMonitor.isOnline.value) {
                val ok = FirebaseService.deleteNotificationAwait(userId, id)
                if (ok) {
                    notificationDao.hardDeleteNotification(userId, id)
                }
            }
        }
    }

    fun clearAllNotifications(ids: List<String>) {
        val userId = authRepository.getCurrentUserId()
        scope.launch {
            notificationDao.markAllDeleted(userId, SyncStatus.PENDING_DELETE.name)
            if (networkMonitor.isOnline.value) {
                val ok = FirebaseService.clearAllNotificationsAwait(userId, ids)
                if (ok) {
                    notificationDao.clearAllForUser(userId)
                }
            }
        }
    }

    fun countUnread(notifications: List<AppNotification>): Int {
        return notifications.count { !it.isRead }
    }

    private suspend fun seedInitialNotificationsIfNeeded(userId: String) {
        if (preferences.hasSeededInitialNotifications(userId)) return
        if (notificationDao.getAllForUser(userId).isNotEmpty()) {
            preferences.setSeededInitialNotifications(userId, true)
            return
        }
        if (networkMonitor.checkCurrentConnectivity() && FirebaseService.hasNotificationHistoryAwait(userId)) {
            preferences.setSeededInitialNotifications(userId, true)
            return
        }

        val now = System.currentTimeMillis()
        val initialSamples = listOf(
            AppNotification(
                id = (now - 1000L).toString(),
                title = "Sắp đến hạn",
                message = "Ôn chương 3 - Cấu trúc dữ liệu lúc 14:00.",
                time = "13:45",
                isRead = false,
                type = "upcoming"
            ),
            AppNotification(
                id = (now - 2000L).toString(),
                title = "Đã quá hạn",
                message = "Bài đọc tham khảo môn Mạng máy tính chưa xong.",
                time = "10:10",
                isRead = false,
                type = "overdue"
            ),
            AppNotification(
                id = (now - 3000L).toString(),
                title = "Thông báo máy chủ",
                message = "Server FCM vừa đồng bộ dữ liệu công việc vào hệ thống.",
                time = "11:00",
                isRead = false,
                type = "fcm"
            ),
            AppNotification(
                id = (now - 4000L).toString(),
                title = "Làm tốt lắm!",
                message = "Bạn đã xong 2 việc trong sáng nay.",
                time = "11:30",
                isRead = false,
                type = "completed"
            ),
            AppNotification(
                id = (now - 5000L).toString(),
                title = "Nhắc việc",
                message = "Họp nhóm đồ án trong tuần này.",
                time = "Hôm qua",
                isRead = false,
                type = "reminder"
            ),
            AppNotification(
                id = (now - 6000L).toString(),
                title = "Nhắc việc",
                message = "Uống đủ nước và tập thể dục 30 phút chiều nay.",
                time = "15:00",
                isRead = false,
                type = "reminder"
            )
        )

        preferences.setSeededInitialNotifications(userId, true)
        notificationDao.upsertNotifications(initialSamples.map { it.toEntity(userId, SyncStatus.PENDING_UPSERT) })
        if (networkMonitor.checkCurrentConnectivity()) {
            for (item in initialSamples) {
                if (FirebaseService.saveNotificationAwait(userId, item)) {
                    notificationDao.updateSyncStatus(userId, item.id, SyncStatus.SYNCED.name)
                }
            }
        }
    }

    private suspend fun syncPendingNotifications(userId: String) {
        val pending = notificationDao.getPendingSyncNotifications(userId)
        for (entity in pending) {
            when (entity.syncStatus) {
                SyncStatus.PENDING_DELETE.name -> {
                    if (FirebaseService.deleteNotificationAwait(userId, entity.id)) {
                        notificationDao.hardDeleteNotification(userId, entity.id)
                    }
                }
                SyncStatus.PENDING_UPSERT.name -> {
                    val item = entity.toDomain()
                    val saved = FirebaseService.saveNotificationAwait(userId, item)
                    val readSynced = if (item.isRead) {
                        FirebaseService.markNotificationAsReadAwait(userId, item.id)
                    } else {
                        true
                    }
                    if (saved && readSynced) {
                        notificationDao.updateSyncStatus(userId, entity.id, SyncStatus.SYNCED.name)
                    }
                }
            }
        }
    }
}
