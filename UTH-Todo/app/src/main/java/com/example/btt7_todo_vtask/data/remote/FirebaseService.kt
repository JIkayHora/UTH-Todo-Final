package com.example.btt7_todo_vtask.data.remote

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppNotification
import com.example.btt7_todo_vtask.model.FirebaseTaskModel
import com.example.btt7_todo_vtask.model.SyncStatus
import com.example.btt7_todo_vtask.model.TodoTask
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

object FirebaseService {
    private const val RTDB_URL = "https://fir-login-app-25e44-default-rtdb.asia-southeast1.firebasedatabase.app"
    private const val TAG = "FirebaseService"

    private fun getDb(): FirebaseDatabase = FirebaseDatabase.getInstance(RTDB_URL)

    fun getCurrentUserId(): String {
        val authUser = FirebaseAuth.getInstance().currentUser
        return if (authUser != null && authUser.uid.isNotBlank()) authUser.uid else "guest_user"
    }

    private var currentTasksListener: ValueEventListener? = null
    private var currentTasksRef: DatabaseReference? = null

    private var userNotifListener: ValueEventListener? = null
    private var userNotifRef: DatabaseReference? = null
    private var globalNotifListener: ValueEventListener? = null
    private var globalNotifRef: Query? = null

    fun stopListeningToTasks() {
        currentTasksListener?.let { listener ->
            currentTasksRef?.removeEventListener(listener)
        }
        currentTasksListener = null
        currentTasksRef = null
    }

    fun listenToTasks(userId: String, onTasksLoaded: (List<TodoTask>) -> Unit) {
        stopListeningToTasks()
        try {
            val userRef = getDb().getReference("users").child(userId)
            val tasksRef = userRef.child("tasks")
            currentTasksRef = tasksRef

            userRef.child("initialized").addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(initSnapshot: DataSnapshot) {
                    val isInitialized = initSnapshot.getValue(Boolean::class.java) == true
                    if (!isInitialized) {
                        userRef.child("initialized").setValue(true)
                        val sample1 = FirebaseTaskModel(
                            id = "sample_1",
                            title = "Chào mừng bạn đến với UTH Todo! 🎉",
                            categoryName = "Học tập",
                            time = "09:00",
                            date = "Hôm nay",
                            note = "Đây là công việc mẫu được lưu trực tiếp trên Firebase Realtime Database. Bạn có thể nhấn để hoàn thành hoặc vuốt để chỉnh sửa.",
                            priority = "Cao",
                            reminder = true,
                            reminderTime = "Trước 15 phút",
                            completed = false
                        )
                        val sample2 = FirebaseTaskModel(
                            id = "sample_2",
                            title = "Khám phá các tính năng của ứng dụng",
                            categoryName = "Cuộc sống",
                            time = "14:30",
                            date = "Hôm nay",
                            note = "Thử nhấn nút (+) ở góc dưới màn hình để tạo thêm công việc mới của riêng bạn.",
                            priority = "Vừa",
                            reminder = false,
                            reminderTime = "Trước 15 phút",
                            completed = false
                        )
                        tasksRef.child(sample1.id).setValue(sample1)
                        tasksRef.child(sample2.id).setValue(sample2)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "Lỗi kiểm tra initialized: ${error.message}")
                }
            })

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val loadedList = mutableListOf<TodoTask>()
                    if (snapshot.exists()) {
                        for (child in snapshot.children) {
                            try {
                                if (child.hasChildren()) {
                                    val model = child.getValue(FirebaseTaskModel::class.java)
                                    if (model != null) {
                                        val fallbackId = child.key ?: java.util.UUID.randomUUID().toString()
                                        val resolvedId = if (model.id.isNotBlank()) model.id else fallbackId
                                        val resolvedTitle = if (model.title.isNotBlank()) model.title else "Công việc"
                                        loadedList.add(
                                            TodoTask(
                                                id = resolvedId,
                                                title = resolvedTitle,
                                                category = AppDefaults.getCategoryByName(model.categoryName),
                                                time = model.time,
                                                date = model.date,
                                                note = model.note,
                                                priority = model.priority,
                                                reminder = model.reminder,
                                                reminderTime = model.reminderTime,
                                                isCompleted = model.completed,
                                                subTasks = model.subTasks,
                                                syncStatus = SyncStatus.SYNCED
                                            )
                                        )
                                    }
                                } else {
                                    child.ref.removeValue()
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Bỏ qua child lỗi ${child.key}: ${e.message}")
                            }
                        }
                    }
                    onTasksLoaded(loadedList)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "Lỗi đọc dữ liệu người dùng: ${error.message}")
                }
            }
            currentTasksListener = listener
            tasksRef.addValueEventListener(listener)
        } catch (e: Exception) {
            Log.e(TAG, "Chưa cấu hình Realtime Database: ${e.message}")
        }
    }

    suspend fun upsertTaskAwait(userId: String, task: TodoTask): Boolean {
        return withTimeoutOrNull(8000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val model = FirebaseTaskModel(
                        id = task.id,
                        title = task.title,
                        categoryName = task.category.tagName,
                        time = task.time,
                        date = task.date,
                        note = task.note,
                        priority = task.priority,
                        reminder = task.reminder,
                        reminderTime = task.reminderTime,
                        completed = task.isCompleted,
                        subTasks = task.subTasks
                    )
                    getDb().getReference("users")
                        .child(userId)
                        .child("tasks")
                        .child(task.id)
                        .setValue(model)
                        .addOnCompleteListener { result ->
                            if (cont.isActive) cont.resume(result.isSuccessful)
                        }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi upsertTaskAwait: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    suspend fun deleteTaskAwait(userId: String, taskId: String): Boolean {
        if (taskId.isBlank()) return true
        return withTimeoutOrNull(8000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    getDb().getReference("users")
                        .child(userId)
                        .child("tasks")
                        .child(taskId)
                        .removeValue()
                        .addOnCompleteListener { result ->
                            if (cont.isActive) cont.resume(result.isSuccessful)
                        }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi deleteTaskAwait: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    fun fetchRemoteConfig(onConfigFetched: (encourageText: String, sectionTitle: String) -> Unit) {
        try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            val configSettings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(0)
                .build()
            remoteConfig.setConfigSettingsAsync(configSettings)
            val defaults = mapOf(
                "progress_encourage" to AppDefaults.homeData.progressEncourage,
                "today_section_title" to AppDefaults.homeData.todaySectionTitle
            )
            remoteConfig.setDefaultsAsync(defaults)
            remoteConfig.fetchAndActivate().addOnCompleteListener {
                val encourage = remoteConfig.getString("progress_encourage").ifBlank {
                    AppDefaults.homeData.progressEncourage
                }
                val sectionTitle = remoteConfig.getString("today_section_title").ifBlank {
                    AppDefaults.homeData.todaySectionTitle
                }
                onConfigFetched(encourage, sectionTitle)
            }
        } catch (e: Exception) {
            Log.e("RemoteConfig", "Lỗi Remote Config: ${e.message}")
        }
    }

    fun stopListeningToNotifications() {
        userNotifListener?.let { userNotifRef?.removeEventListener(it) }
        userNotifListener = null
        userNotifRef = null

        globalNotifListener?.let { globalNotifRef?.removeEventListener(it) }
        globalNotifListener = null
        globalNotifRef = null
    }

    suspend fun saveNotificationAwait(userId: String, item: AppNotification): Boolean {
        return withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    getDb().getReference("users")
                        .child(userId)
                        .child("notifications")
                        .child(item.id)
                        .setValue(item)
                        .addOnCompleteListener { result ->
                            if (cont.isActive) cont.resume(result.isSuccessful)
                        }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi lưu notification vào Firebase: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    suspend fun markNotificationAsReadAwait(userId: String, notificationId: String): Boolean {
        return withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val userRef = getDb().getReference("users").child(userId)
                    val updates = mapOf<String, Any>(
                        "notifications/$notificationId/isRead" to true,
                        "read_notifications/$notificationId" to true
                    )
                    userRef.updateChildren(updates).addOnCompleteListener { result ->
                        if (cont.isActive) cont.resume(result.isSuccessful)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi cập nhật đã đọc trên Firebase: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    suspend fun markAllNotificationsAsReadAwait(userId: String, ids: List<String>): Boolean {
        if (ids.isEmpty()) return true
        return withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val userRef = getDb().getReference("users").child(userId)
                    val updates = mutableMapOf<String, Any>()
                    for (id in ids) {
                        updates["notifications/$id/isRead"] = true
                        updates["read_notifications/$id"] = true
                    }
                    userRef.updateChildren(updates).addOnCompleteListener { result ->
                        if (cont.isActive) cont.resume(result.isSuccessful)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi đánh dấu đọc hết trên Firebase: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    suspend fun deleteNotificationAwait(userId: String, notificationId: String): Boolean {
        return withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val userRef = getDb().getReference("users").child(userId)
                    val updates = hashMapOf<String, Any?>(
                        "notifications/$notificationId" to null,
                        "deleted_notifications/$notificationId" to true
                    )
                    userRef.updateChildren(updates).addOnCompleteListener { result ->
                        if (cont.isActive) cont.resume(result.isSuccessful)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi xóa thông báo trên Firebase: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    suspend fun clearAllNotificationsAwait(userId: String, ids: List<String>): Boolean {
        return withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val userRef = getDb().getReference("users").child(userId)
                    val updates = hashMapOf<String, Any?>(
                        "notifications" to null,
                        "cleared_all_timestamp" to System.currentTimeMillis()
                    )
                    for (id in ids) {
                        updates["deleted_notifications/$id"] = true
                    }
                    userRef.updateChildren(updates).addOnCompleteListener { result ->
                        if (cont.isActive) cont.resume(result.isSuccessful)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi xóa tất cả thông báo trên Firebase: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    suspend fun hasNotificationHistoryAwait(userId: String): Boolean {
        return withTimeoutOrNull(5000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val userRef = getDb().getReference("users").child(userId)
                    userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            val hasHistory = snapshot.child("notifications").exists() ||
                                snapshot.child("deleted_notifications").exists() ||
                                snapshot.child("cleared_all_timestamp").exists()
                            if (cont.isActive) cont.resume(hasHistory)
                        }

                        override fun onCancelled(error: DatabaseError) {
                            if (cont.isActive) cont.resume(false)
                        }
                    })
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    fun listenToNotificationsForUser(
        userId: String,
        onUserNotifications: (List<AppNotification>) -> Unit,
        onNewGlobalServerNotifications: (List<AppNotification>, Boolean) -> Unit
    ) {
        stopListeningToNotifications()
        try {
            val userRef = getDb().getReference("users").child(userId)
            val notifRef = userRef.child("notifications")
            userNotifRef = notifRef

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(userSnap: DataSnapshot) {
                            val clearedAllTimestamp =
                                userSnap.child("cleared_all_timestamp").getValue(Long::class.java) ?: 0L
                            val deletedIds = userSnap.child("deleted_notifications").children
                                .filter { it.getValue(Boolean::class.java) == true }
                                .mapNotNull { it.key }
                                .toSet()
                            val readIds = userSnap.child("read_notifications").children
                                .filter { it.getValue(Boolean::class.java) == true }
                                .mapNotNull { it.key }
                                .toSet()

                            val list = mutableListOf<AppNotification>()
                            if (snapshot.exists()) {
                                for (child in snapshot.children) {
                                    val id = child.key ?: ""
                                    if (deletedIds.contains(id)) continue
                                    val idTimestamp = id.toLongOrNull() ?: 0L
                                    if (clearedAllTimestamp > 0L && idTimestamp > 0L && idTimestamp < clearedAllTimestamp) continue
                                    val rawItem = child.getValue(AppNotification::class.java)
                                    if (rawItem != null && (rawItem.title.isNotBlank() || rawItem.message.isNotBlank())) {
                                        list.add(rawItem.copy(id = id, isRead = readIds.contains(id) || rawItem.isRead))
                                    }
                                }
                            }
                            list.sortByDescending { it.id.toLongOrNull() ?: 0L }
                            onUserNotifications(list)
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.e(TAG, "Lỗi đọc deleted/read notifications: ${error.message}")
                        }
                    })
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "Lỗi đọc notifications của user: ${error.message}")
                }
            }
            userNotifListener = listener
            notifRef.addValueEventListener(listener)

            listenToGlobalServerNotifications(userId, onNewGlobalServerNotifications)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi listenToNotificationsForUser: ${e.message}")
        }
    }

    private fun listenToGlobalServerNotifications(
        userId: String,
        onNewGlobalServerNotifications: (List<AppNotification>, Boolean) -> Unit
    ) {
        try {
            var isInitial = true
            val userRef = getDb().getReference("users").child(userId)
            val globalRef = getDb().getReference("notifications").limitToLast(30)
            globalNotifRef = globalRef

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val wasInitial = isInitial
                    isInitial = false
                    if (!snapshot.exists()) return

                    userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(userSnap: DataSnapshot) {
                            val clearedAllTimestamp =
                                userSnap.child("cleared_all_timestamp").getValue(Long::class.java) ?: 0L
                            val deletedIds = userSnap.child("deleted_notifications").children
                                .filter { it.getValue(Boolean::class.java) == true }
                                .mapNotNull { it.key }
                                .toSet()
                            val readIds = userSnap.child("read_notifications").children
                                .filter { it.getValue(Boolean::class.java) == true }
                                .mapNotNull { it.key }
                                .toSet()

                            val parsed = mutableListOf<AppNotification>()
                            val updates = mutableMapOf<String, Any>()

                            for (child in snapshot.children) {
                                val id = child.key ?: ""
                                if (deletedIds.contains(id)) continue
                                val idTimestamp = id.toLongOrNull() ?: 0L
                                if (clearedAllTimestamp > 0L && idTimestamp > 0L && idTimestamp < clearedAllTimestamp) continue

                                val title = child.child("title").getValue(String::class.java)
                                    ?: child.child("subject").getValue(String::class.java)
                                    ?: "Thông báo từ máy chủ"
                                val body = child.child("message").getValue(String::class.java)
                                    ?: child.child("body").getValue(String::class.java)
                                    ?: child.child("content").getValue(String::class.java)
                                    ?: child.child("text").getValue(String::class.java)
                                    ?: (child.value as? String ?: "")
                                val time = child.child("time").getValue(String::class.java)
                                    ?: child.child("timestamp").getValue(String::class.java)
                                    ?: child.child("createdAt").getValue(String::class.java)
                                    ?: ""

                                val isRead = readIds.contains(id)
                                if (title.isNotBlank() || body.isNotBlank()) {
                                    val item = AppNotification(
                                        id = id,
                                        title = title.ifBlank { "Thông báo từ máy chủ" },
                                        message = body,
                                        time = time.ifBlank {
                                            SimpleDateFormat("HH:mm - dd/MM", Locale.getDefault()).format(Date())
                                        },
                                        isRead = isRead,
                                        type = "server_rtdb"
                                    )
                                    parsed.add(item)
                                    updates["notifications/$id"] = item
                                }
                            }
                            if (updates.isNotEmpty()) {
                                userRef.updateChildren(updates)
                            }
                            onNewGlobalServerNotifications(parsed, wasInitial)
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.e(TAG, "Lỗi đọc dữ liệu user: ${error.message}")
                        }
                    })
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "Lỗi listenToGlobalServerNotifications: ${error.message}")
                }
            }
            globalNotifListener = listener
            globalRef.addValueEventListener(listener)
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi listenToGlobalServerNotifications: ${e.message}")
        }
    }

    fun initCloudMessaging(onTokenReceived: (String) -> Unit) {
        try {
            FirebaseMessaging.getInstance().subscribeToTopic("uth_todo")
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onTokenReceived(task.result ?: "Không lấy được Token")
                } else {
                    onTokenReceived("Lỗi lấy FCM Token: ${task.exception?.message}")
                }
            }
        } catch (e: Exception) {
            onTokenReceived("Chưa khởi tạo FCM: ${e.message}")
        }
    }

    fun logEvent(context: Context, eventName: String, paramKey: String, paramValue: String) {
        try {
            val bundle = Bundle().apply { putString(paramKey, paramValue) }
            FirebaseAnalytics.getInstance(context).logEvent(eventName, bundle)
        } catch (e: Exception) {
            Log.e("Analytics", "Lỗi ghi Analytics: ${e.message}")
        }
    }

    fun recordNonFatalError(context: Context) {
        try {
            FirebaseCrashlytics.getInstance().log("Người dùng bấm kiểm tra lỗi trên UTH Todo")
            FirebaseCrashlytics.getInstance().recordException(
                RuntimeException("Test Non-Fatal Error từ UTH Todo App")
            )
            Toast.makeText(context, "Đã gửi báo cáo lỗi lên Firebase Crashlytics!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Lỗi Crashlytics: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

