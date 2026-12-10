package com.example.btt7_todo_vtask.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppBottomNavigation(
    currentRoute: String,
    accentColor: Color,
    isDark: Boolean,
    unreadNotificationCount: Int = 0,
    onNavigate: (String) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val bgColor = if (isDark) Color(0xFF1E1E1E) else Color.White
    val borderColor = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB)
    val inactiveColor = if (isDark) Color(0xFF9CA3AF) else Color.Gray

    Column {
        HorizontalDivider(color = borderColor, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(bgColor),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isHome = currentRoute == "home"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onNavigate("home") }
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Trang chủ",
                    tint = if (isHome) accentColor else inactiveColor
                )
                Text(
                    text = "Trang chủ",
                    fontSize = 10.sp,
                    color = if (isHome) accentColor else inactiveColor,
                    fontWeight = if (isHome) FontWeight.Bold else FontWeight.Normal
                )
            }

            val isList = currentRoute == "task_list"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onNavigate("task_list") }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = "Danh sách",
                    tint = if (isList) accentColor else inactiveColor
                )
                Text(
                    text = "Danh sách",
                    fontSize = 10.sp,
                    color = if (isList) accentColor else inactiveColor,
                    fontWeight = if (isList) FontWeight.Bold else FontWeight.Normal
                )
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable { onOpenAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add",
                    tint = Color.White
                )
            }

            val isNotifications = currentRoute == "notifications"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onOpenNotifications() }
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotificationCount > 0) {
                            Badge(containerColor = Color(0xFFEF4444)) {
                                Text(
                                    text = "$unreadNotificationCount",
                                    color = Color.White,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isNotifications) Icons.Default.Notifications else Icons.Outlined.Notifications,
                        contentDescription = "Thông báo",
                        tint = if (isNotifications) accentColor else inactiveColor
                    )
                }
                Text(
                    text = "Thông báo",
                    fontSize = 10.sp,
                    color = if (isNotifications) accentColor else inactiveColor,
                    fontWeight = if (isNotifications) FontWeight.Bold else FontWeight.Normal
                )
            }

            val isSettings = currentRoute == "settings"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onNavigate("settings") }
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Cài đặt",
                    tint = if (isSettings) accentColor else inactiveColor
                )
                Text(
                    text = "Cài đặt",
                    fontSize = 10.sp,
                    color = if (isSettings) accentColor else inactiveColor,
                    fontWeight = if (isSettings) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

