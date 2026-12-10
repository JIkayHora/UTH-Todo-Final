package com.example.btt7_todo_vtask.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.btt7_todo_vtask.MainActivity

class TaskReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TASK_REMINDER = "com.example.btt7_todo_vtask.ACTION_TASK_REMINDER"
        const val CHANNEL_ID = "uth_task_reminder_channel"
        const val CHANNEL_NAME = "Nhắc nhở hạn chót công việc"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("task_id") ?: ""
        val taskTitle = intent.getStringExtra("task_title") ?: "Công việc"
        val taskTime = intent.getStringExtra("task_time") ?: ""
        val taskDate = intent.getStringExtra("task_date") ?: ""
        var deadlineMs = intent.getLongExtra("deadline_ms", 0L)
        val offsetMinutes = intent.getIntExtra("reminder_offset_minutes", 15)

        if (deadlineMs <= 0L) {
            deadlineMs = TaskAlarmScheduler.calculateTriggerTime(taskDate, taskTime, offsetMinutes).second
        }

        val now = System.currentTimeMillis()
        val diffMs = deadlineMs - now
        val diffMinutes = if (diffMs > 0) ((diffMs + 59999) / 60000).toInt() else 0

        val remainingText = when {
            diffMinutes > 60 -> {
                val h = diffMinutes / 60
                val m = diffMinutes % 60
                if (m > 0) "còn ${h}h ${m}p" else "còn ${h}h"
            }
            diffMinutes > 0 -> "còn $diffMinutes phút"
            diffMinutes == 0 && diffMs >= -60000L -> "đến hạn ngay bây giờ"
            else -> "đã đến hạn chót"
        }

        showReminderNotification(
            context = context,
            taskId = taskId,
            taskTitle = taskTitle,
            taskTime = taskTime,
            taskDate = taskDate,
            remainingText = remainingText
        )

        val displayTimeText = if (taskTime.isNotBlank()) " lúc $taskTime" else ""
        val displayDateText = if (taskDate.isNotBlank() && taskDate != "Hôm nay") " ngày $taskDate" else ""
        val notifTitle = "⏰ Nhắc nhở hạn chót: $taskTitle"
        val notifMessage = "Công việc '$taskTitle' sẽ đến hạn$displayTimeText$displayDateText ($remainingText). Hãy chuẩn bị hoàn thành nhé!"

        NotificationManagerHelper.addNotification(
            context = context,
            title = notifTitle,
            message = notifMessage,
            type = "reminder",
            deadlineMs = deadlineMs,
            taskTime = taskTime
        )

        TaskAlarmScheduler.removeScheduledTask(context, taskId)
    }

    private fun showReminderNotification(
        context: Context,
        taskId: String,
        taskTitle: String,
        taskTime: String,
        taskDate: String,
        remainingText: String
    ) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Kênh thông báo nhắc nhở trước hạn chót của công việc (mặc định 15 phút)"
                    enableLights(true)
                    lightColor = android.graphics.Color.BLUE
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 500, 200, 500)
                    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    setSound(soundUri, null)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("task_id", taskId)
                putExtra("open_route", "task_detail")
                putExtra("title", "⏰ Nhắc việc: $taskTitle")
                putExtra("message", "Công việc sắp đến hạn lúc $taskTime ($remainingText)")
            }

            val requestCode = (taskId.hashCode() and 0x7FFFFFFF)
            val tapPendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val displayTime = if (taskTime.isNotBlank()) " lúc $taskTime" else ""
            val displayDate = if (taskDate.isNotBlank() && taskDate != "Hôm nay") " ngày $taskDate" else ""
            val bigText = "Công việc '$taskTitle' sẽ đến hạn$displayTime$displayDate. Bạn $remainingText để hoàn thành đúng hạn!"

            val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("⏰ Nhắc nhở hạn chót: $taskTitle")
                .setContentText("Hạn chót$displayTime ($remainingText)!")
                .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(tapPendingIntent)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis())

            notificationManager.notify(requestCode, notificationBuilder.build())
        } catch (e: Exception) {
            Log.e("TaskReminderReceiver", "Lỗi hiển thị thông báo nhắc nhở: ${e.message}")
        }
    }
}

