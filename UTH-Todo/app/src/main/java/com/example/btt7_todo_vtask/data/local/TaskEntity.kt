package com.example.btt7_todo_vtask.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.FirebaseTaskModel
import com.example.btt7_todo_vtask.model.SubTaskItem
import com.example.btt7_todo_vtask.model.SyncStatus
import com.example.btt7_todo_vtask.model.TodoTask
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val categoryName: String,
    val time: String,
    val date: String,
    val note: String,
    val priority: String,
    val reminder: Boolean,
    val reminderTime: String,
    val isCompleted: Boolean,
    val subTasksJson: String,
    val syncStatus: String = SyncStatus.SYNCED.name,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): TodoTask {
        return TodoTask(
            id = id,
            title = title,
            category = AppDefaults.getCategoryByName(categoryName),
            time = time,
            date = date,
            note = note,
            priority = priority,
            reminder = reminder,
            reminderTime = reminderTime,
            isCompleted = isCompleted,
            subTasks = parseSubTasksJson(subTasksJson),
            syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
            updatedAt = updatedAt
        )
    }

    fun toFirebaseModel(): FirebaseTaskModel {
        return FirebaseTaskModel(
            id = id,
            title = title,
            categoryName = categoryName,
            time = time,
            date = date,
            note = note,
            priority = priority,
            reminder = reminder,
            reminderTime = reminderTime,
            completed = isCompleted,
            subTasks = parseSubTasksJson(subTasksJson)
        )
    }
}

fun TodoTask.toEntity(userId: String, syncStatus: SyncStatus = this.syncStatus): TaskEntity {
    return TaskEntity(
        id = id,
        userId = userId,
        title = title,
        categoryName = category.tagName,
        time = time,
        date = date,
        note = note,
        priority = priority,
        reminder = reminder,
        reminderTime = reminderTime,
        isCompleted = isCompleted,
        subTasksJson = subTasksToJson(subTasks),
        syncStatus = syncStatus.name,
        updatedAt = updatedAt
    )
}

fun subTasksToJson(subTasks: List<SubTaskItem>): String {
    if (subTasks.isEmpty()) return "[]"
    val array = JSONArray()
    for (item in subTasks) {
        val obj = JSONObject().apply {
            put("id", item.id)
            put("title", item.title)
            put("isCompleted", item.isCompleted)
        }
        array.put(obj)
    }
    return array.toString()
}

fun parseSubTasksJson(json: String): List<SubTaskItem> {
    if (json.isBlank()) return emptyList()
    return try {
        val array = JSONArray(json)
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    SubTaskItem(
                        id = obj.optString("id", ""),
                        title = obj.optString("title", ""),
                        isCompleted = obj.optBoolean("isCompleted", false)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

