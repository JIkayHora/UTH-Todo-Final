package com.example.btt7_todo_vtask.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId AND syncStatus != 'PENDING_DELETE' ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSyncNotifications(userId: String): List<NotificationEntity>

    @Query("SELECT * FROM notifications WHERE userId = :userId")
    suspend fun getAllForUser(userId: String): List<NotificationEntity>

    @Upsert
    suspend fun upsertNotification(notification: NotificationEntity)

    @Upsert
    suspend fun upsertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1, syncStatus = :syncStatus WHERE id = :id AND userId = :userId")
    suspend fun markAsRead(userId: String, id: String, syncStatus: String)

    @Query("UPDATE notifications SET isRead = 1, syncStatus = :syncStatus WHERE userId = :userId AND isRead = 0")
    suspend fun markAllAsRead(userId: String, syncStatus: String)

    @Query("UPDATE notifications SET syncStatus = :syncStatus WHERE id = :id AND userId = :userId")
    suspend fun updateSyncStatus(userId: String, id: String, syncStatus: String)

    @Query("UPDATE notifications SET syncStatus = :syncStatus WHERE userId = :userId AND isRead = 1 AND syncStatus = :fromStatus")
    suspend fun updateReadSyncStatus(userId: String, fromStatus: String, syncStatus: String)

    @Query("UPDATE notifications SET syncStatus = :syncStatus WHERE id = :id AND userId = :userId")
    suspend fun markDeleted(userId: String, id: String, syncStatus: String)

    @Query("UPDATE notifications SET syncStatus = :syncStatus WHERE userId = :userId")
    suspend fun markAllDeleted(userId: String, syncStatus: String)

    @Query("DELETE FROM notifications WHERE id = :id AND userId = :userId")
    suspend fun hardDeleteNotification(userId: String, id: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}

