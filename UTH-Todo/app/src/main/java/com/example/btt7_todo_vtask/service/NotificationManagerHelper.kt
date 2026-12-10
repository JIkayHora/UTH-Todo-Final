package com.example.btt7_todo_vtask.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.btt7_todo_vtask.MainActivity
import com.example.btt7_todo_vtask.TodoApplication

/**
 * Bridges system components (BroadcastReceiver, FirebaseMessagingService, Activity intents)
 * to NotificationRepository and Android system notifications.
 */
object NotificationManagerHelper {
    fun addNotification(
        context: Context,
        title: String,
        message: String,
        type: String = "fcm",
        deadlineMs: Long = 0L,
        taskTime: String = ""
    ) {
        val app = context.applicationContext as? TodoApplication ?: return
        app.container.notificationRepository.addNotification(
            title = title,
            message = message,
            type = type,
            deadlineMs = deadlineMs,
            taskTime = taskTime
        )
    }

    fun setPendingRoute(context: Context, route: String?) {
        val app = context.applicationContext as? TodoApplication ?: return
        app.container.notificationRepository.setPendingRoute(route)
    }

    fun setFcmToken(context: Context, token: String) {
        val app = context.applicationContext as? TodoApplication ?: return
        app.container.notificationRepository.setFcmToken(token)
    }

    fun showSystemNotification(context: Context, title: String, message: String) {
        try {
            val channelId = "uth_todo_fcm_channel"
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Thông báo UTH Todo",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Kênh nhận thông báo máy chủ và lời nhắc công việc"
                    enableLights(true)
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("fcm_title", title)
                putExtra("fcm_body", message)
                putExtra("open_route", "notifications")
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                (System.currentTimeMillis() % 100000).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            notificationManager.notify((System.currentTimeMillis() % 100000).toInt(), notification)
        } catch (e: Exception) {
            Log.e("NotificationHelper", "Lỗi hiển thị system notification: ${e.message}")
        }
    }
}

