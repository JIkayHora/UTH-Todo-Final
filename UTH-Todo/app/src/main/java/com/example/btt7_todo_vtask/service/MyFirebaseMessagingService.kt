package com.example.btt7_todo_vtask.service

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "Thông báo từ UTH Todo"

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: remoteMessage.data["message"]
            ?: remoteMessage.data["content"]
            ?: ""

        Log.d("FCM", "Đã nhận thông báo từ Server: Title='$title', Body='$body'")

        NotificationManagerHelper.addNotification(
            context = applicationContext,
            title = title,
            message = body,
            type = "fcm"
        )

        NotificationManagerHelper.showSystemNotification(applicationContext, title, body)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "FCM Token mới: $token")
        NotificationManagerHelper.setFcmToken(applicationContext, token)
    }
}

