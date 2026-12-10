package com.example.btt7_todo_vtask.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TaskAlarmScheduler {
    private const val TAG = "TaskAlarmScheduler"
    private const val PREFS_NAME = "task_reminders_prefs"
    private const val KEY_SCHEDULED_TASKS = "scheduled_tasks"

    data class ScheduledTaskInfo(
        val id: String,
        val title: String,
        val categoryName: String,
        val date: String,
        val time: String,
        val offsetMinutes: Int,
        val triggerTimeMs: Long,
        val deadlineTimeMs: Long
    )

    fun scheduleTaskReminder(
        context: Context,
        taskId: String,
        title: String,
        categoryName: String = "",
        date: String,
        time: String,
        reminder: Boolean,
        reminderTime: String = "Trước 15 phút",
        isCompleted: Boolean = false
    ) {
        if (!reminder || isCompleted) {
            cancelTaskReminder(context, taskId)
            return
        }

        val offsetMinutes = parseOffsetMinutes(reminderTime)
        val (triggerTimeMs, deadlineTimeMs) = calculateTriggerTime(date, time, offsetMinutes)
        val now = System.currentTimeMillis()

        if (deadlineTimeMs <= now) {
            cancelTaskReminder(context, taskId)
            return
        }

        val effectiveTriggerMs = if (triggerTimeMs <= now) now + 2000L else triggerTimeMs
        setAlarm(
            context = context,
            taskId = taskId,
            title = title,
            categoryName = categoryName,
            date = date,
            time = time,
            offsetMinutes = offsetMinutes,
            triggerTimeMs = effectiveTriggerMs,
            deadlineTimeMs = deadlineTimeMs
        )
    }

    private fun setAlarm(
        context: Context,
        taskId: String,
        title: String,
        categoryName: String,
        date: String,
        time: String,
        offsetMinutes: Int,
        triggerTimeMs: Long,
        deadlineTimeMs: Long,
        persist: Boolean = true
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = TaskReminderReceiver.ACTION_TASK_REMINDER
            putExtra("task_id", taskId)
            putExtra("task_title", title)
            putExtra("task_category", categoryName)
            putExtra("task_date", date)
            putExtra("task_time", time)
            putExtra("reminder_offset_minutes", offsetMinutes)
            putExtra("deadline_ms", deadlineTimeMs)
        }

        val requestCode = (taskId.hashCode() and 0x7FFFFFFF)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
            }
            if (persist) {
                saveScheduledTask(
                    context = context,
                    taskId = taskId,
                    title = title,
                    categoryName = categoryName,
                    date = date,
                    time = time,
                    offsetMinutes = offsetMinutes,
                    triggerTimeMs = triggerTimeMs,
                    deadlineTimeMs = deadlineTimeMs
                )
            }
            Log.d(TAG, "Đã lên lịch nhắc nhở task '$title' vào lúc ${Date(triggerTimeMs)}")
        } catch (e: SecurityException) {
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                if (persist) {
                    saveScheduledTask(
                        context = context,
                        taskId = taskId,
                        title = title,
                        categoryName = categoryName,
                        date = date,
                        time = time,
                        offsetMinutes = offsetMinutes,
                        triggerTimeMs = triggerTimeMs,
                        deadlineTimeMs = deadlineTimeMs
                    )
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Lỗi khi đặt báo thức dự phòng: ${ex.message}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi đặt báo thức cho task $taskId: ${e.message}")
        }
    }

    fun cancelTaskReminder(context: Context, taskId: String) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, TaskReminderReceiver::class.java).apply {
                action = TaskReminderReceiver.ACTION_TASK_REMINDER
            }
            val requestCode = (taskId.hashCode() and 0x7FFFFFFF)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
            removeScheduledTask(context, taskId)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi hủy báo thức cho task $taskId: ${e.message}")
        }
    }

    fun rescheduleAll(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val tasks = getScheduledTasks(context)
            val now = System.currentTimeMillis()
            for ((id, itemTitle, catName, itemDate, itemTime, offsetMins, trigMs, dlineMs) in tasks) {
                if (dlineMs > now) {
                    val effectiveTrigger = if (trigMs <= now) now + 2000L else trigMs
                    setAlarm(
                        context = context,
                        taskId = id,
                        title = itemTitle,
                        categoryName = catName,
                        date = itemDate,
                        time = itemTime,
                        offsetMinutes = offsetMins,
                        triggerTimeMs = effectiveTrigger,
                        deadlineTimeMs = dlineMs,
                        persist = false
                    )
                } else {
                    removeScheduledTask(context, id)
                }
            }
        }
    }

    fun parseOffsetMinutes(reminderTime: String): Int {
        val lower = reminderTime.lowercase(Locale.getDefault())
        return when {
            lower.contains("1 ngày") || lower.contains("24") -> 24 * 60
            lower.contains("1 giờ") || lower.contains("60") -> 60
            lower.contains("30") -> 30
            lower.contains("15") -> 15
            lower.contains("10") -> 10
            lower.contains("5") -> 5
            lower.contains("đúng giờ") || lower.contains("0") -> 0
            else -> 15
        }
    }

    fun calculateTriggerTime(dateStr: String, timeStr: String, offsetMinutes: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val timeRegex = Regex("""(\d{1,2})[:hH](\d{2})""")
        val timeMatch = timeRegex.find(timeStr.trim())
        if (timeMatch != null) {
            cal.set(Calendar.HOUR_OF_DAY, timeMatch.groupValues[1].toInt())
            cal.set(Calendar.MINUTE, timeMatch.groupValues[2].toInt())
        } else {
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
        }
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val lowerDate = dateStr.lowercase(Locale.getDefault()).trim()
        when {
            lowerDate.contains("hôm nay") || lowerDate.contains("hom nay") || lowerDate.contains("today") -> {}
            lowerDate.contains("ngày mai") || lowerDate.contains("ngay mai") || lowerDate.contains("tomorrow") -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            lowerDate.contains("tuần này") || lowerDate.contains("tuan nay") || lowerDate.contains("week") -> {
                cal.add(Calendar.DAY_OF_YEAR, 5)
            }
            else -> {
                val isoMatch = Regex("""(\d{4})[/\-](\d{1,2})[/\-](\d{1,2})""").find(lowerDate)
                if (isoMatch != null) {
                    cal.set(
                        isoMatch.groupValues[1].toInt(),
                        isoMatch.groupValues[2].toInt() - 1,
                        isoMatch.groupValues[3].toInt()
                    )
                } else {
                    val dmyMatch = Regex("""(\d{1,2})[/\-](\d{1,2})(?:[/\-](\d{2,4}))?""").find(lowerDate)
                    if (dmyMatch != null) {
                        val d = dmyMatch.groupValues[1].toInt()
                        val m = dmyMatch.groupValues[2].toInt() - 1
                        val yStr = dmyMatch.groupValues[3]
                        val y = if (yStr.isNotEmpty()) {
                            if (yStr.length == 2) 2000 + yStr.toInt() else yStr.toInt()
                        } else {
                            cal.get(Calendar.YEAR)
                        }
                        cal.set(y, m, d)
                    }
                }
            }
        }

        val deadlineTimeMs = cal.timeInMillis
        val triggerTimeMs = deadlineTimeMs - (offsetMinutes * 60 * 1000L)
        return Pair(triggerTimeMs, deadlineTimeMs)
    }

    private fun saveScheduledTask(
        context: Context,
        taskId: String,
        title: String,
        categoryName: String,
        date: String,
        time: String,
        offsetMinutes: Int,
        triggerTimeMs: Long,
        deadlineTimeMs: Long
    ) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentList = getScheduledTasks(context).toMutableList()
            currentList.removeAll { it.id == taskId }
            currentList.add(
                ScheduledTaskInfo(taskId, title, categoryName, date, time, offsetMinutes, triggerTimeMs, deadlineTimeMs)
            )
            prefs.edit { putString(KEY_SCHEDULED_TASKS, encodeScheduledTasks(currentList)) }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi lưu ScheduledTask vào prefs: ${e.message}")
        }
    }

    fun removeScheduledTask(context: Context, taskId: String) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentList = getScheduledTasks(context).toMutableList()
            if (currentList.removeAll { it.id == taskId }) {
                prefs.edit { putString(KEY_SCHEDULED_TASKS, encodeScheduledTasks(currentList)) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi xóa ScheduledTask khỏi prefs: ${e.message}")
        }
    }

    private fun encodeScheduledTasks(list: List<ScheduledTaskInfo>): String {
        val jsonArray = JSONArray()
        for (info in list) {
            jsonArray.put(JSONObject().apply {
                put("id", info.id)
                put("title", info.title)
                put("categoryName", info.categoryName)
                put("date", info.date)
                put("time", info.time)
                put("offsetMinutes", info.offsetMinutes)
                put("triggerTimeMs", info.triggerTimeMs)
                put("deadlineTimeMs", info.deadlineTimeMs)
            })
        }
        return jsonArray.toString()
    }

    fun getScheduledTasks(context: Context): List<ScheduledTaskInfo> {
        val result = mutableListOf<ScheduledTaskInfo>()
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val jsonStr = prefs.getString(KEY_SCHEDULED_TASKS, null) ?: return result
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                result.add(
                    ScheduledTaskInfo(
                        id = obj.getString("id"),
                        title = obj.optString("title", ""),
                        categoryName = obj.optString("categoryName", ""),
                        date = obj.optString("date", ""),
                        time = obj.optString("time", ""),
                        offsetMinutes = obj.optInt("offsetMinutes", 15),
                        triggerTimeMs = obj.optLong("triggerTimeMs", 0L),
                        deadlineTimeMs = obj.optLong("deadlineTimeMs", 0L)
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi đọc danh sách ScheduledTask: ${e.message}")
        }
        return result
    }
}

