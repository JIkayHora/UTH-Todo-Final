package com.example.btt7_todo_vtask

import com.example.btt7_todo_vtask.data.local.TaskEntity
import com.example.btt7_todo_vtask.data.local.toEntity
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppNotification
import com.example.btt7_todo_vtask.model.SyncStatus
import com.example.btt7_todo_vtask.model.TodoTask
import com.example.btt7_todo_vtask.model.isTaskForToday
import com.example.btt7_todo_vtask.notification.NotificationCategory
import com.example.btt7_todo_vtask.notification.determineCategory
import com.example.btt7_todo_vtask.notification.toNotificationItem
import com.example.btt7_todo_vtask.service.TaskAlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoMvvmUnitTest {

    @Test
    fun taskEntity_toDomain_preservesCoreFieldsAndSyncStatus() {
        val entity = TaskEntity(
            id = "task_1",
            userId = "user_1",
            title = "Ôn tập MVVM",
            categoryName = "Học tập",
            time = "19:30",
            date = "Hôm nay",
            note = "Ghi chú offline",
            priority = "Cao",
            reminder = true,
            reminderTime = "Trước 30 phút",
            isCompleted = false,
            subTasksJson = "",
            syncStatus = SyncStatus.PENDING_UPSERT.name,
            updatedAt = 123456L
        )

        val domain = entity.toDomain()
        assertEquals("task_1", domain.id)
        assertEquals("Ôn tập MVVM", domain.title)
        assertEquals(AppDefaults.studyCategory, domain.category)
        assertEquals(SyncStatus.PENDING_UPSERT, domain.syncStatus)
        assertEquals(123456L, domain.updatedAt)
        assertFalse(domain.isCompleted)
    }

    @Test
    fun todoTask_toEntity_mapsCategoryAndSyncStatus() {
        val task = TodoTask(
            id = "t2",
            title = "Mua thực phẩm",
            category = AppDefaults.lifeCategory,
            time = "17:00",
            date = "Ngày mai",
            isCompleted = true,
            syncStatus = SyncStatus.PENDING_DELETE,
            updatedAt = 999L
        )

        val entity = task.toEntity("uid_abc", SyncStatus.PENDING_DELETE)
        assertEquals("uid_abc", entity.userId)
        assertEquals("Cuộc sống", entity.categoryName)
        assertEquals("PENDING_DELETE", entity.syncStatus)
        assertTrue(entity.isCompleted)
    }

    @Test
    fun isTaskForToday_recognizesTodayLabels() {
        assertTrue(isTaskForToday("Hôm nay"))
        assertTrue(isTaskForToday("today"))
        assertTrue(isTaskForToday(""))
        assertFalse(isTaskForToday("Ngày mai"))
    }

    @Test
    fun parseOffsetMinutes_parsesReminderStringsCorrectly() {
        assertEquals(30, TaskAlarmScheduler.parseOffsetMinutes("Trước 30 phút"))
        assertEquals(15, TaskAlarmScheduler.parseOffsetMinutes("Trước 15 phút"))
        assertEquals(60, TaskAlarmScheduler.parseOffsetMinutes("Trước 1 giờ"))
        assertEquals(0, TaskAlarmScheduler.parseOffsetMinutes("Đúng giờ"))
    }

    @Test
    fun determineCategory_classifiesLifeAndStudy() {
        assertEquals(
            NotificationCategory.LIFE,
            determineCategory("Nhắc việc", "Uống đủ nước và tập thể dục")
        )
        assertEquals(
            NotificationCategory.STUDY,
            determineCategory("Sắp đến hạn", "Nộp bài tập Cấu trúc dữ liệu")
        )
    }

    @Test
    fun notificationEntity_preservesReadAndSyncStatus() {
        val notif = AppNotification(
            id = "1700000000000",
            title = "Nhắc việc",
            message = "Kiểm tra bài tập",
            time = "10:00",
            isRead = true,
            type = "reminder"
        )
        val entity = notif.toEntity("user_1", SyncStatus.PENDING_UPSERT)
        assertEquals("user_1", entity.userId)
        assertEquals(SyncStatus.PENDING_UPSERT.name, entity.syncStatus)
        assertTrue(entity.isRead)

        val item = entity.toDomain().toNotificationItem()
        assertTrue(item.isRead)
        assertEquals("Nhắc việc", item.title)
    }
}

