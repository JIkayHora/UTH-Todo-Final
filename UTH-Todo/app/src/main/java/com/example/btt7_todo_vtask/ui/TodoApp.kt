package com.example.btt7_todo_vtask.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.btt7_todo_vtask.addtask.AddTaskScreen
import com.example.btt7_todo_vtask.di.AppViewModelProvider
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.notification.NotificationsScreen
import com.example.btt7_todo_vtask.ui.auth.LoginScreen
import com.example.btt7_todo_vtask.ui.auth.OnboardingScreen
import com.example.btt7_todo_vtask.ui.auth.StartScreen
import com.example.btt7_todo_vtask.ui.home.HomeScreen
import com.example.btt7_todo_vtask.ui.profile.ProfileScreen
import com.example.btt7_todo_vtask.ui.settings.SettingsScreen
import com.example.btt7_todo_vtask.ui.taskdetail.TaskDetailScreen
import com.example.btt7_todo_vtask.ui.tasklist.TaskListScreen

@Composable
fun TodoApp(
    mainViewModel: MainViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val navControl = rememberNavController()
    val startScreen = AppDefaults.startData
    val pages = AppDefaults.onboardingList

    val settings by mainViewModel.settings.collectAsState()
    val pendingRoute by mainViewModel.pendingRoute.collectAsState()
    val latestInAppReminder by mainViewModel.latestInAppReminder.collectAsState()

    val isDark = when (settings.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val currentDensity = LocalDensity.current

    LaunchedEffect(pendingRoute) {
        val route = pendingRoute
        if (route != null) {
            navControl.navigate(route)
            mainViewModel.consumePendingRoute()
        }
    }

    CompositionLocalProvider(
        LocalDensity provides Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * settings.fontSizeScale
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(navController = navControl, startDestination = mainViewModel.startDestination) {
                composable(startScreen.route) {
                    StartScreen(
                        data = startScreen,
                        accentColor = settings.accentColor,
                        onNavigate = { route -> navControl.navigate(route) }
                    )
                }
                for (page in pages) {
                    composable(page.route) {
                        OnboardingScreen(
                            data = page,
                            totalSteps = pages.size,
                            accentColor = settings.accentColor,
                            onNavigate = { route -> navControl.navigate(route) }
                        )
                    }
                }
                composable(AppDefaults.loginData.route) {
                    LoginScreen(
                        accentColor = settings.accentColor,
                        onLoginSuccess = {
                            navControl.navigate(AppDefaults.homeData.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onBack = { navControl.popBackStack() }
                    )
                }
                composable(AppDefaults.homeData.route) {
                    HomeScreen(
                        onNavigate = { route -> navControl.navigate(route) },
                        onOpenNotifications = { navControl.navigate("notifications") }
                    )
                }
                composable("task_list") {
                    TaskListScreen(
                        onNavigate = { route -> navControl.navigate(route) },
                        onOpenNotifications = { navControl.navigate("notifications") }
                    )
                }
                composable("add_task") {
                    AddTaskScreen(
                        onCancel = { navControl.popBackStack() },
                        onTaskCreated = { navControl.popBackStack() }
                    )
                }
                composable(
                    route = "task_detail/{taskId}",
                    arguments = listOf(navArgument("taskId") { type = NavType.StringType })
                ) {
                    TaskDetailScreen(
                        onBack = { navControl.popBackStack() },
                        onTaskDeleted = { navControl.popBackStack() }
                    )
                }
                composable("notifications") {
                    NotificationsScreen(
                        onNavigate = { route -> navControl.navigate(route) }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        onNavigate = { route -> navControl.navigate(route) },
                        onOpenNotifications = { navControl.navigate("notifications") }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        onBack = { navControl.popBackStack() },
                        onLoggedOut = {
                            navControl.navigate(AppDefaults.loginData.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }

            latestInAppReminder?.let { reminderItem ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                        .statusBarsPadding()
                        .clickable {
                            mainViewModel.dismissInAppReminder()
                            navControl.navigate("notifications")
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF1E1E2E) else Color.White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    border = BorderStroke(1.5.dp, settings.accentColor)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(settings.accentColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = settings.accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reminderItem.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val bannerMsg = if (reminderItem.deadlineMs > 0L) {
                                val diffMs = reminderItem.deadlineMs - System.currentTimeMillis()
                                val diffMinutes = if (diffMs > 0) ((diffMs + 59999) / 60000).toInt() else 0
                                val remainingText = if (diffMinutes > 0) "còn $diffMinutes phút" else "đến hạn ngay bây giờ"
                                val timeInfo = if (reminderItem.taskTime.isNotBlank()) " lúc ${reminderItem.taskTime}" else ""
                                "Hạn chót$timeInfo ($remainingText). Nhấn để xem!"
                            } else {
                                reminderItem.message
                            }
                            Text(
                                text = bannerMsg,
                                fontSize = 12.sp,
                                color = if (isDark) Color(0xFF9CA3AF) else Color.Gray,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { mainViewModel.dismissInAppReminder() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = if (isDark) Color(0xFF9CA3AF) else Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

