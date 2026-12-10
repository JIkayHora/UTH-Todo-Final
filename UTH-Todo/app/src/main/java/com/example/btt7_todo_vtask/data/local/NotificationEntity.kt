package com.example.btt7_todo_vtask.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.btt7_todo_vtask.model.AppNotification
import com.example.btt7_todo_vtask.model.SyncStatus

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val time: String,
    val isRead: Boolean,
    val type: String,
    val deadlineMs: Long,
    val taskTime: String,
    val syncStatus: String = SyncStatus.SYNCED.name,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): AppNotification {
        return AppNotification(
            id = id,
            title = title,
            message = message,
            time = time,
            isRead = isRead,
            type = type,
            deadlineMs = deadlineMs,
            taskTime = taskTime
        )
    }
}

fun AppNotification.toEntity(
    userId: String,
    syncStatus: SyncStatus = SyncStatus.SYNCED
): NotificationEntity {
    return NotificationEntity(
        id = id,
        userId = userId,
        title = title,
        message = message,
        time = time,
        isRead = isRead,
        type = type,
        deadlineMs = deadlineMs,
        taskTime = taskTime,
        syncStatus = syncStatus.name,
        createdAt = id.toLongOrNull() ?: System.currentTimeMillis()
    )
}

