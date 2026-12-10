package com.example.btt7_todo_vtask.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.AppSettingsState
import com.example.btt7_todo_vtask.model.UserProfile
import com.example.btt7_todo_vtask.model.UserSession

/**
 * Local key-value persistence using SharedPreferences for auth session,
 * theme/accent color settings, notification flags, and Remote Config cache.
 */
class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Settings & Primary Color ---
    fun loadSettings(): AppSettingsState {
        val defaultArgb = AppDefaults.DEFAULT_ACCENT_COLOR.toArgb()
        val savedArgb = prefs.getInt(KEY_ACCENT_COLOR_ARGB, defaultArgb)
        return AppSettingsState(
            themeMode = prefs.getString(KEY_THEME_MODE, "light") ?: "light",
            accentColor = Color(savedArgb),
            fontSizeScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f),
            reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            dailySummaryEnabled = prefs.getBoolean(KEY_DAILY_SUMMARY, false),
            language = prefs.getString(KEY_LANGUAGE, "Tiếng Việt") ?: "Tiếng Việt"
        )
    }

    fun saveSettings(settings: AppSettingsState) {
        prefs.edit {
            putString(KEY_THEME_MODE, settings.themeMode)
            putInt(KEY_ACCENT_COLOR_ARGB, settings.accentColor.toArgb())
            putFloat(KEY_FONT_SCALE, settings.fontSizeScale)
            putBoolean(KEY_REMINDER_ENABLED, settings.reminderEnabled)
            putBoolean(KEY_SOUND_ENABLED, settings.soundEnabled)
            putBoolean(KEY_DAILY_SUMMARY, settings.dailySummaryEnabled)
            putString(KEY_LANGUAGE, settings.language)
        }
    }

    // --- Auth Session ---
    fun loadSession(): UserSession {
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val userId = prefs.getString(KEY_SESSION_UID, "guest_user") ?: "guest_user"
        val isGuest = prefs.getBoolean(KEY_SESSION_IS_GUEST, true)
        val initials = prefs.getString(KEY_SESSION_INITIALS, AppDefaults.guestUserProfile.initials)
            ?: AppDefaults.guestUserProfile.initials
        val fullName = prefs.getString(KEY_SESSION_FULL_NAME, AppDefaults.guestUserProfile.fullName)
            ?: AppDefaults.guestUserProfile.fullName
        val email = prefs.getString(KEY_SESSION_EMAIL, "") ?: ""
        val badge = prefs.getString(KEY_SESSION_BADGE, AppDefaults.guestUserProfile.accountBadge)
            ?: AppDefaults.guestUserProfile.accountBadge

        val profile = UserProfile(
            initials = initials,
            fullName = fullName,
            email = email,
            accountBadge = badge,
            completedTasks = 0,
            pendingTasks = 0,
            completionRate = if (isGuest) AppDefaults.guestUserProfile.completionRate else "0%",
            weeklyStats = AppDefaults.defaultStats
        )
        return UserSession(
            isLoggedIn = isLoggedIn,
            userId = userId,
            isGuest = isGuest,
            profile = profile
        )
    }

    fun saveSession(session: UserSession) {
        prefs.edit {
            putBoolean(KEY_IS_LOGGED_IN, session.isLoggedIn)
            putString(KEY_SESSION_UID, session.userId)
            putBoolean(KEY_SESSION_IS_GUEST, session.isGuest)
            putString(KEY_SESSION_INITIALS, session.profile.initials)
            putString(KEY_SESSION_FULL_NAME, session.profile.fullName)
            putString(KEY_SESSION_EMAIL, session.profile.email)
            putString(KEY_SESSION_BADGE, session.profile.accountBadge)
        }
    }

    fun clearSession() {
        prefs.edit {
            putBoolean(KEY_IS_LOGGED_IN, false)
            remove(KEY_SESSION_UID)
            remove(KEY_SESSION_IS_GUEST)
            remove(KEY_SESSION_INITIALS)
            remove(KEY_SESSION_FULL_NAME)
            remove(KEY_SESSION_EMAIL)
            remove(KEY_SESSION_BADGE)
        }
    }

    // --- Notification Demo / Read Flags ---
    fun isInitialDemoCleared(userId: String): Boolean =
        prefs.getBoolean("initial_demo_cleared_$userId", false)

    fun setInitialDemoCleared(userId: String, cleared: Boolean) {
        prefs.edit { putBoolean("initial_demo_cleared_$userId", cleared) }
    }

    fun getPersistentReadIds(userId: String): Set<String> =
        prefs.getStringSet("persistent_read_ids_$userId", emptySet()) ?: emptySet()

    fun addPersistentReadIds(userId: String, ids: Collection<String>) {
        val current = getPersistentReadIds(userId).toMutableSet()
        current.addAll(ids)
        prefs.edit { putStringSet("persistent_read_ids_$userId", current) }
    }

    fun clearPersistentReadIds(userId: String) {
        prefs.edit {
            remove("persistent_read_ids_$userId")
            remove("initial_demo_cleared_$userId")
        }
    }

    fun hasSeededInitialNotifications(userId: String): Boolean =
        prefs.getBoolean("initial_notifications_seeded_$userId", false)

    fun setSeededInitialNotifications(userId: String, seeded: Boolean) {
        prefs.edit { putBoolean("initial_notifications_seeded_$userId", seeded) }
    }

    // --- Remote Config Cache ---
    fun saveRemoteConfigCache(encourageText: String, todayTitle: String) {
        prefs.edit {
            putString(KEY_REMOTE_ENCOURAGE, encourageText)
            putString(KEY_REMOTE_TODAY_TITLE, todayTitle)
        }
    }

    fun getRemoteEncourageText(): String =
        prefs.getString(KEY_REMOTE_ENCOURAGE, AppDefaults.homeData.progressEncourage)
            ?: AppDefaults.homeData.progressEncourage

    fun getRemoteTodayTitle(): String =
        prefs.getString(KEY_REMOTE_TODAY_TITLE, AppDefaults.homeData.todaySectionTitle)
            ?: AppDefaults.homeData.todaySectionTitle

    companion object {
        private const val PREFS_NAME = "uth_todo_app_prefs"

        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_COLOR_ARGB = "accent_color_argb"
        private const val KEY_FONT_SCALE = "font_size_scale"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_DAILY_SUMMARY = "daily_summary_enabled"
        private const val KEY_LANGUAGE = "language"

        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_SESSION_UID = "session_uid"
        private const val KEY_SESSION_IS_GUEST = "session_is_guest"
        private const val KEY_SESSION_INITIALS = "session_initials"
        private const val KEY_SESSION_FULL_NAME = "session_full_name"
        private const val KEY_SESSION_EMAIL = "session_email"
        private const val KEY_SESSION_BADGE = "session_badge"

        private const val KEY_REMOTE_ENCOURAGE = "remote_encourage_text"
        private const val KEY_REMOTE_TODAY_TITLE = "remote_today_title"
    }
}

