package com.example.btt7_todo_vtask.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.btt7_todo_vtask.R
import java.util.Calendar
import java.util.Locale

enum class SyncStatus {
    SYNCED,
    PENDING_UPSERT,
    PENDING_DELETE
}

data class Category(
    val tagName: String,
    val textColor: Color,
    val bgColor: Color
)

data class SubTaskItem(
    val id: String = "",
    val title: String = "",
    val isCompleted: Boolean = false
)

data class FirebaseTaskModel(
    val id: String = "",
    val title: String = "",
    val categoryName: String = "Học tập",
    val time: String = "08:00",
    val date: String = "Hôm nay",
    val note: String = "",
    val priority: String = "Vừa",
    val reminder: Boolean = false,
    val reminderTime: String = "Trước 15 phút",
    val completed: Boolean = false,
    val subTasks: List<SubTaskItem> = emptyList()
)

data class TodoTask(
    val id: String,
    val title: String,
    val category: Category,
    val time: String,
    val date: String = "Hôm nay",
    val note: String = "",
    val priority: String = "Vừa",
    val reminder: Boolean = false,
    val reminderTime: String = "Trước 15 phút",
    val isCompleted: Boolean = false,
    val subTasks: List<SubTaskItem> = emptyList(),
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis()
)

data class DailyStat(
    val dayLabel: String,
    val heightRatio: Float,
    val isHighlighted: Boolean = false
)

data class UserProfile(
    val initials: String,
    val fullName: String,
    val email: String,
    val accountBadge: String,
    val completedTasks: Int,
    val pendingTasks: Int,
    val completionRate: String,
    val weeklyStats: List<DailyStat>
)

data class UserSession(
    val isLoggedIn: Boolean = false,
    val userId: String = "guest_user",
    val isGuest: Boolean = true,
    val profile: UserProfile = AppDefaults.guestUserProfile
)

data class AppNotification(
    val id: String = System.currentTimeMillis().toString(),
    val title: String = "",
    val message: String = "",
    val time: String = "",
    val isRead: Boolean = false,
    val type: String = "fcm",
    val deadlineMs: Long = 0L,
    val taskTime: String = ""
)

data class StartScreenData(
    val route: String,
    val nextRoute: String,
    @get:DrawableRes val logoRes: Int,
    val appName: String,
    val slogan: String,
    val version: String
)

data class Onboarding(
    val route: String,
    val nextRoute: String,
    val stepIndex: Int,
    @get:DrawableRes val logoRes: Int,
    val appName: String,
    val skipText: String,
    val title: String,
    val description: String,
    val buttonText: String,
    val checklistStates: List<Boolean> = emptyList(),
    val categories: List<Category> = emptyList(),
    val reminderText: String = ""
)

data class LoginScreenData(
    val route: String,
    val nextRoute: String,
    @get:DrawableRes val logoRes: Int,
    val title: String,
    val description: String,
    val usernamePlaceholder: String,
    val passwordPlaceholder: String,
    val loginButtonText: String,
    val googleButtonText: String,
    val guestButtonText: String,
    val termsText: String
)

data class HomeScreenData(
    val route: String,
    val dateText: String,
    val progressTitle: String,
    val progressEncourage: String,
    val todaySectionTitle: String,
    val seeAllText: String
)

data class AppSettingsState(
    val themeMode: String = "light",
    val accentColor: Color = AppDefaults.DEFAULT_ACCENT_COLOR,
    val fontSizeScale: Float = 1.0f,
    val reminderEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val dailySummaryEnabled: Boolean = false,
    val language: String = "Tiếng Việt"
)

object AppDefaults {
    val DEFAULT_ACCENT_COLOR = Color(0xFF254EDB)

    val ACCENT_COLOR_PALETTE = listOf(
        Color(0xFF254EDB),
        Color(0xFF10B981),
        Color(0xFFEA580C),
        Color(0xFF7C3AED),
        Color(0xFFE11D48),
        Color(0xFF0D9488)
    )

    val studyCategory = Category("Học tập", Color(0xFF254EDB), Color(0xFFDCE6FF))
    val lifeCategory = Category("Cuộc sống", Color(0xFFD97706), Color(0xFFFEF3C7))

    fun getCategoryByName(name: String): Category {
        return if (name == lifeCategory.tagName) lifeCategory else studyCategory
    }

    val startData = StartScreenData(
        route = "start",
        nextRoute = "step_1",
        logoRes = R.drawable.logo_app,
        appName = "UTH Todo",
        slogan = "Việc học, việc nhà – gọn gàng mỗi ngày",
        version = "Phiên bản 2.1.0"
    )

    val onboardingList = listOf(
        Onboarding(
            route = "step_1",
            nextRoute = "step_2",
            logoRes = R.drawable.logo_nho,
            stepIndex = 0,
            appName = "UTH Todo",
            skipText = "Bỏ qua",
            title = "Mọi việc, gọn trong một chỗ",
            description = "Ghi lại bài tập, việc nhà, lịch hẹn. Không còn quên việc nào.",
            buttonText = "Tiếp tục",
            checklistStates = listOf(true, false, false)
        ),
        Onboarding(
            route = "step_2",
            nextRoute = "step_3",
            logoRes = R.drawable.logo_nho,
            stepIndex = 1,
            appName = "UTH Todo",
            skipText = "Bỏ qua",
            title = "Chia theo Học tập và Cuộc sống",
            description = "Mỗi việc có nhóm riêng, nhìn là biết hôm nay cần lo gì.",
            buttonText = "Tiếp tục",
            categories = listOf(studyCategory, lifeCategory)
        ),
        Onboarding(
            route = "step_3",
            nextRoute = "login",
            stepIndex = 2,
            logoRes = R.drawable.logo_nho,
            appName = "UTH Todo",
            skipText = "Bỏ qua",
            title = "Nhắc đúng lúc",
            description = "Bật thông báo để UTH Todo nhắc bạn trước hạn chót.",
            buttonText = "Bắt đầu ngay",
            reminderText = "Ôn bài Toán lúc 19:00"
        )
    )

    val loginData = LoginScreenData(
        route = "login",
        nextRoute = "home",
        logoRes = R.drawable.logo_nho,
        title = "Chào mừng đến với\nUTH Todo",
        description = "Đăng nhập để lưu công việc và đồng bộ\ntrên mọi thiết bị của bạn",
        usernamePlaceholder = "Tên đăng nhập hoặc Email",
        passwordPlaceholder = "Mật khẩu",
        loginButtonText = "Đăng nhập",
        googleButtonText = "Tiếp tục với Google",
        guestButtonText = "Dùng thử không cần tài khoản",
        termsText = "Khi tiếp tục, bạn đồng ý với Điều khoản sử dụng và Chính sách quyền riêng tư của UTH Todo"
    )

    val homeData = HomeScreenData(
        route = "home",
        dateText = "Thứ Ba, 20 tháng 10",
        progressTitle = "Tiến độ hôm nay",
        progressEncourage = "Bắt đầu từ việc nhỏ nhất nhé.",
        todaySectionTitle = "Việc hôm nay",
        seeAllText = "Xem tất cả"
    )

    val defaultStats = listOf(
        DailyStat("T2", 0.55f, false),
        DailyStat("T3", 0.85f, true),
        DailyStat("T4", 0.25f, false),
        DailyStat("T5", 0.65f, false),
        DailyStat("T6", 0.45f, false),
        DailyStat("T7", 0.15f, false),
        DailyStat("CN", 0.20f, false)
    )

    val guestUserProfile = UserProfile(
        initials = "KH",
        fullName = "Khách",
        email = "",
        accountBadge = "Tài khoản dùng thử (Khách)",
        completedTasks = 2,
        pendingTasks = 4,
        completionRate = "33%",
        weeklyStats = defaultStats
    )
}

fun isTaskForToday(dateStr: String): Boolean {
    val trimmed = dateStr.trim().lowercase(Locale.getDefault())
    if (trimmed.isEmpty() ||
        trimmed == "hôm nay" ||
        trimmed == "hom nay" ||
        trimmed == "today" ||
        trimmed == "2026-10-20" ||
        trimmed == "20/10/2026"
    ) {
        return true
    }

    val now = Calendar.getInstance()
    val todayDmy = String.format(
        Locale.getDefault(), "%02d/%02d/%04d",
        now.get(Calendar.DAY_OF_MONTH),
        now.get(Calendar.MONTH) + 1,
        now.get(Calendar.YEAR)
    )
    val todayIso = String.format(
        Locale.getDefault(), "%04d-%02d-%02d",
        now.get(Calendar.YEAR),
        now.get(Calendar.MONTH) + 1,
        now.get(Calendar.DAY_OF_MONTH)
    )

    if (trimmed == todayDmy.lowercase(Locale.getDefault()) || trimmed == todayIso.lowercase(Locale.getDefault())) {
        return true
    }

    val dmyRegex = Regex("""^(\d{1,2})[/\-](\d{1,2})(?:[/\-](\d{2,4}))?$""")
    val match = dmyRegex.find(trimmed)
    if (match != null) {
        val d = match.groupValues[1].toInt()
        val m = match.groupValues[2].toInt()
        val yStr = match.groupValues[3]
        val y = if (yStr.isNotEmpty()) {
            if (yStr.length == 2) 2000 + yStr.toInt() else yStr.toInt()
        } else {
            now.get(Calendar.YEAR)
        }
        if (d == now.get(Calendar.DAY_OF_MONTH) &&
            m == (now.get(Calendar.MONTH) + 1) &&
            y == now.get(Calendar.YEAR)
        ) {
            return true
        }
        if (d == 20 && m == 10 && y == 2026) {
            return true
        }
    }
    return false
}

