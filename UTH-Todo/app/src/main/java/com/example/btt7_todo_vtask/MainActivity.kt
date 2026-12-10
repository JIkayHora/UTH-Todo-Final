package com.example.btt7_todo_vtask

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.btt7_todo_vtask.service.NotificationManagerHelper
import com.example.btt7_todo_vtask.service.TaskAlarmScheduler
import com.example.btt7_todo_vtask.ui.TodoApp
import com.example.btt7_todo_vtask.ui.theme.Btt7_todo_vtaskTheme

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        Log.d("MainActivity", "Quyen thong bao: $isGranted")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        TaskAlarmScheduler.rescheduleAll(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleNotificationIntent(intent)

        val settingsFlow = (application as TodoApplication).container.settingsRepository.settings

        setContent {
            val settings by settingsFlow.collectAsState()
            val isDark = when (settings.themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            Btt7_todo_vtaskTheme(
                darkTheme = isDark,
                accentColor = settings.accentColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (isDark) Color(0xFF121212) else Color(0xFFF9FAFB)
                ) {
                    TodoApp()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val title = intent?.getStringExtra("fcm_title")
            ?: intent?.getStringExtra("title")
            ?: intent?.getStringExtra("gcm.notification.title")
        val body = intent?.getStringExtra("fcm_body")
            ?: intent?.getStringExtra("body")
            ?: intent?.getStringExtra("gcm.notification.body")
            ?: intent?.getStringExtra("message")
        val openRoute = intent?.getStringExtra("open_route")
        val taskId = intent?.getStringExtra("task_id")

        if (!title.isNullOrBlank() || !body.isNullOrBlank()) {
            val notifType = if (title?.contains("Nhắc") == true || body?.contains("hạn") == true) "reminder" else "fcm"
            NotificationManagerHelper.addNotification(
                context = applicationContext,
                title = title ?: "Thông báo từ máy chủ",
                message = body ?: "",
                type = notifType
            )
        }

        if (taskId != null) {
            NotificationManagerHelper.setPendingRoute(applicationContext, "task_detail/$taskId")
        } else if (openRoute != null || !title.isNullOrBlank() || !body.isNullOrBlank()) {
            NotificationManagerHelper.setPendingRoute(applicationContext, openRoute ?: "notifications")
        }
    }
}
