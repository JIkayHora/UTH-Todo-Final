package com.example.btt7_todo_vtask.ui.taskdetail

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btt7_todo_vtask.addtask.AddTaskConstants
import com.example.btt7_todo_vtask.di.AppViewModelProvider
import com.example.btt7_todo_vtask.ui.components.TaskDetailSkeletonContent
import java.util.Calendar
import java.util.Locale

@Composable
fun TaskDetailScreen(
    onBack: () -> Unit,
    onTaskDeleted: () -> Unit,
    viewModel: TaskDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TaskDetailUiEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                TaskDetailUiEvent.TaskDeleted -> onTaskDeleted()
            }
        }
    }

    val isDark = when (uiState.settings.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accentColor = uiState.settings.accentColor
    val bgColor = if (isDark) Color(0xFF121212) else Color(0xFFF9FAFB)

    val task = uiState.task
    if (task == null) {
        LaunchedEffect(uiState.isLoaded) {
            if (uiState.isLoaded) {
                onBack()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .systemBarsPadding()
        ) {
            TaskDetailSkeletonContent(isDark = isDark)
        }
        return
    }

    val draft = uiState.draft
    val cardBgColor = if (isDark) Color(0xFF1E1E1E) else Color.White
    val textPrimary = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
    val textSecondary = if (isDark) Color(0xFF9CA3AF) else Color.Gray

    val showDatePicker = {
        val c = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                viewModel.onEditedDateChanged(
                    String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year)
                )
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val showTimePicker = {
        val c = Calendar.getInstance()
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                viewModel.onEditedTimeChanged(
                    String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute)
                )
            },
            c.get(Calendar.HOUR_OF_DAY),
            c.get(Calendar.MINUTE),
            true
        ).show()
    }

    val completedSubtasks = task.subTasks.count { it.isCompleted }
    val totalSubtasks = task.subTasks.size
    val subtaskRatio = if (totalSubtasks > 0) completedSubtasks.toFloat() / totalSubtasks else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .systemBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onBack() }
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = accentColor
                )
                Text(
                    "Danh sách",
                    fontSize = 15.sp,
                    color = accentColor,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = if (draft.isEditing) "Xong" else "Sửa",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.clickable { viewModel.toggleEditMode() }
            )
        }
        HorizontalDivider(color = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(task.category.bgColor)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = task.category.tagName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = task.category.textColor
                    )
                }
                val priorityColor = when (task.priority) {
                    "Cao" -> Color(0xFFEF4444)
                    "Thấp" -> Color(0xFF10B981)
                    else -> Color(0xFFF59E0B)
                }
                val priorityBg = when (task.priority) {
                    "Cao" -> Color(0xFFFEE2E2)
                    "Thấp" -> Color(0xFFD1FAE5)
                    else -> Color(0xFFFEF3C7)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(priorityBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Ưu tiên ${task.priority.lowercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = priorityColor
                    )
                }
            }

            if (draft.isEditing) {
                OutlinedTextField(
                    value = draft.editedTitle,
                    onValueChange = viewModel::onEditedTitleChanged,
                    label = { Text("Tên công việc") },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = task.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    lineHeight = 28.sp
                )
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    if (draft.isEditing) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showDatePicker() }
                            ) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Chọn ngày",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ngày:", fontSize = 14.sp, color = textPrimary)
                            }
                            OutlinedTextField(
                                value = draft.editedDate,
                                onValueChange = viewModel::onEditedDateChanged,
                                singleLine = true,
                                modifier = Modifier.width(150.dp)
                            )
                        }
                        HorizontalDivider(color = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showTimePicker() }
                            ) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = "Chọn giờ",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Giờ:", fontSize = 14.sp, color = textPrimary)
                            }
                            OutlinedTextField(
                                value = draft.editedTime,
                                onValueChange = viewModel::onEditedTimeChanged,
                                singleLine = true,
                                modifier = Modifier.width(120.dp)
                            )
                        }
                        HorizontalDivider(color = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Nhắc nhở:", fontSize = 14.sp, color = textPrimary)
                            }
                            Switch(
                                checked = draft.editedReminder,
                                onCheckedChange = viewModel::onEditedReminderChanged,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = accentColor
                                )
                            )
                        }
                        if (draft.editedReminder) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Thời điểm nhắc:", fontSize = 13.sp, color = textSecondary)
                                Box {
                                    OutlinedButton(
                                        onClick = { viewModel.onShowEditReminderMenu(true) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(draft.editedReminderTime, fontSize = 12.sp, color = accentColor)
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = draft.showEditReminderMenu,
                                        onDismissRequest = { viewModel.onShowEditReminderMenu(false) }
                                    ) {
                                        for (opt in AddTaskConstants.REMINDER_OPTIONS) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (opt == "Trước 15 phút") "$opt (Mặc định)" else opt,
                                                        fontWeight = if (opt == draft.editedReminderTime) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (opt == draft.editedReminderTime) accentColor else textPrimary
                                                    )
                                                },
                                                onClick = { viewModel.onEditedReminderTimeSelected(opt) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Hạn chót", fontSize = 14.sp, color = textSecondary)
                            }
                            Text(
                                "${task.date}, ${task.time}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary
                            )
                        }
                        HorizontalDivider(color = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = null,
                                    tint = textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Nhắc nhở", fontSize = 14.sp, color = textSecondary)
                            }
                            Text(
                                if (task.reminder) task.reminderTime else "Không",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary
                            )
                        }
                    }
                    HorizontalDivider(color = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Repeat,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Lặp lại", fontSize = 14.sp, color = textSecondary)
                        }
                        Text(
                            "Không",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary
                        )
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Ghi chú",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (draft.isEditing) {
                        OutlinedTextField(
                            value = draft.editedNote,
                            onValueChange = viewModel::onEditedNoteChanged,
                            placeholder = { Text("Thêm ghi chú") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = task.note.ifBlank { "Không có ghi chú" },
                            fontSize = 14.sp,
                            color = textPrimary,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Việc nhỏ",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            "$completedSubtasks/$totalSubtasks",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { subtaskRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accentColor,
                        trackColor = if (isDark) Color(0xFF333333) else Color(0xFFE5E7EB)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    for (st in task.subTasks) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (st.isCompleted) accentColor else Color.Transparent)
                                    .border(
                                        1.5.dp,
                                        if (st.isCompleted) accentColor else Color(0xFFD1D5DB),
                                        CircleShape
                                    )
                                    .clickable { viewModel.toggleSubTask(st.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (st.isCompleted) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = st.title,
                                fontSize = 13.sp,
                                color = if (st.isCompleted) textSecondary else textPrimary,
                                textDecoration = if (st.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.deleteSubTask(st.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft.newSubTaskTitle,
                            onValueChange = viewModel::onNewSubTaskTitleChanged,
                            placeholder = { Text("Thêm việc nhỏ...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.addSubTask() },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                        ) {
                            Text("Thêm", fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { viewModel.toggleCompleted() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (task.isCompleted) Color(0xFF10B981) else accentColor
                )
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (task.isCompleted) "Đã hoàn thành " else "Đánh dấu hoàn thành",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            TextButton(
                onClick = { viewModel.onShowDeleteConfirm(true) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Xóa công việc",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEF4444)
                )
            }
        }
    }

    if (draft.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.onShowDeleteConfirm(false) },
            title = { Text("Xác nhận xóa") },
            text = { Text("Bạn có chắc chắn muốn xóa công việc '${task.title}' không?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteTask() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onShowDeleteConfirm(false) }) { Text("Hủy") }
            }
        )
    }
}

