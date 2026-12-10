package com.example.btt7_todo_vtask.data.remote

import android.util.Log
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.SubTaskItem
import com.example.btt7_todo_vtask.model.SyncStatus
import com.example.btt7_todo_vtask.model.TodoTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object MockTeachApiService {
    const val BASE_URL = "https://share.tryapps.store/mock/teach"
    const val TOKEN = "TuanTruong-uth-student"
    private const val TAG = "MockTeachApi"

    fun formatDisplayDate(dateStr: String): String {
        return when (dateStr.trim()) {
            "2026-10-20" -> "Hôm nay"
            "2026-10-21" -> "Ngày mai"
            "2026-10-25" -> "Tuần này"
            else -> dateStr.ifBlank { "Hôm nay" }
        }
    }

    fun parseJsonToTask(obj: JSONObject): TodoTask {
        val id = obj.optString("id", System.currentTimeMillis().toString())
        val title = obj.optString("title", "Công việc")
        val note = obj.optString("note", "")
        val catStr = obj.optString("category", "study")
        val category = if (catStr.equals("life", ignoreCase = true) || catStr.contains("cuộc sống", ignoreCase = true)) {
            AppDefaults.lifeCategory
        } else {
            AppDefaults.studyCategory
        }
        val rawDate = obj.optString("date", "2026-10-20")
        val date = formatDisplayDate(rawDate)
        val time = obj.optString("time", "09:00")
        val priorityRaw = obj.optString("priority", "medium").lowercase(Locale.getDefault())
        val priority = when {
            priorityRaw.contains("high") || priorityRaw.contains("cao") -> "Cao"
            priorityRaw.contains("low") || priorityRaw.contains("thấp") -> "Thấp"
            else -> "Vừa"
        }
        val remind = obj.optBoolean("remind", true)
        val done = obj.optBoolean("done", false)
        val subTasksList = mutableListOf<SubTaskItem>()
        val subtasksArray = obj.optJSONArray("subtasks")
        if (subtasksArray != null) {
            for (i in 0 until subtasksArray.length()) {
                val subObj = subtasksArray.optJSONObject(i) ?: continue
                subTasksList.add(
                    SubTaskItem(
                        id = "${id}_sub_$i",
                        title = subObj.optString("title", "Việc nhỏ"),
                        isCompleted = subObj.optBoolean("done", false)
                    )
                )
            }
        }
        return TodoTask(
            id = id,
            title = title,
            category = category,
            time = time,
            date = date,
            note = note,
            priority = priority,
            reminder = remind,
            reminderTime = "Trước 15 phút",
            isCompleted = done,
            subTasks = subTasksList,
            syncStatus = SyncStatus.SYNCED
        )
    }

    private fun createConnection(endpoint: String, method: String): HttpURLConnection {
        val url = URL("$BASE_URL$endpoint")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
        } catch (_: Exception) {
            try {
                val methodField = HttpURLConnection::class.java.getDeclaredField("method")
                methodField.isAccessible = true
                methodField.set(conn, method)
            } catch (_: Exception) {
            }
        }
        conn.setRequestProperty("Authorization", "Bearer $TOKEN")
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        return conn
    }

    suspend fun fetchTasks(): Result<List<TodoTask>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = createConnection("/tasks", "GET")
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP Error $code")
                val stream = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(stream)
                buildList(jsonArray.length()) {
                    for (i in 0 until jsonArray.length()) {
                        add(parseJsonToTask(jsonArray.getJSONObject(i)))
                    }
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.e(TAG, "Lỗi fetchTasks: ${it.message}") }
    }

    suspend fun fetchTaskDetail(taskId: String): Result<TodoTask> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = createConnection("/tasks/$taskId", "GET")
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP Error $code")
                val stream = conn.inputStream.bufferedReader().use { it.readText() }
                parseJsonToTask(JSONObject(stream))
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.e(TAG, "Lỗi fetchTaskDetail: ${it.message}") }
    }

    suspend fun patchTaskStatus(taskId: String, done: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = createConnection("/tasks/$taskId", "PATCH")
            try {
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.doOutput = true
                val body = JSONObject().apply { put("done", done) }.toString()
                conn.outputStream.bufferedWriter().use { it.write(body) }
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP Error $code")
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.e(TAG, "Lỗi patchTaskStatus: ${it.message}") }
    }

    suspend fun patchTaskFull(taskId: String, task: TodoTask): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = createConnection("/tasks/$taskId", "PATCH")
            try {
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.doOutput = true
                val subArray = JSONArray()
                for (st in task.subTasks) {
                    subArray.put(JSONObject().apply {
                        put("title", st.title)
                        put("done", st.isCompleted)
                    })
                }
                val body = JSONObject().apply {
                    put("title", task.title)
                    put("note", task.note)
                    put("done", task.isCompleted)
                    put("subtasks", subArray)
                }.toString()
                conn.outputStream.bufferedWriter().use { it.write(body) }
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP Error $code")
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.e(TAG, "Lỗi patchTaskFull: ${it.message}") }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = createConnection("/tasks/$taskId", "DELETE")
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP Error $code")
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.e(TAG, "Lỗi deleteTask: ${it.message}") }
    }

    suspend fun createTask(task: TodoTask): Result<TodoTask> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = createConnection("/tasks", "POST")
            try {
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.doOutput = true
                val body = JSONObject().apply {
                    put("title", task.title)
                    put("category", if (task.category.tagName == "Cuộc sống") "life" else "study")
                    put("date", task.date)
                    put("time", task.time)
                    put("note", task.note)
                    put(
                        "priority",
                        when (task.priority) {
                            "Cao" -> "high"
                            "Thấp" -> "low"
                            else -> "medium"
                        }
                    )
                    put("remind", task.reminder)
                    put("done", task.isCompleted)
                }.toString()
                conn.outputStream.bufferedWriter().use { it.write(body) }
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP Error $code")
                val stream = conn.inputStream.bufferedReader().use { it.readText() }
                parseJsonToTask(JSONObject(stream))
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.e(TAG, "Lỗi createTask: ${it.message}") }
    }
}

