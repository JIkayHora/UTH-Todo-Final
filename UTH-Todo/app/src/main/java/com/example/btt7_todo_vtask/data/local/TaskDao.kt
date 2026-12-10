package com.example.btt7_todo_vtask.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE userId = :userId AND syncStatus != 'PENDING_DELETE' ORDER BY updatedAt DESC")
    fun observeTasks(userId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId AND syncStatus != 'PENDING_DELETE' LIMIT 1")
    fun observeTaskById(taskId: String): Flow<TaskEntity?>

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND syncStatus != 'SYNCED'")
    fun observePendingSyncCount(userId: String): Flow<Int>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSyncTasks(userId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE userId = :userId")
    suspend fun getAllTasksForUser(userId: String): List<TaskEntity>

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Upsert
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET syncStatus = :syncStatus WHERE id = :taskId")
    suspend fun updateSyncStatus(taskId: String, syncStatus: String)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun hardDeleteTask(taskId: String)

    @Query("DELETE FROM tasks WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

