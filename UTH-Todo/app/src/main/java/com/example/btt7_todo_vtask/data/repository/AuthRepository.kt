package com.example.btt7_todo_vtask.data.repository

import com.example.btt7_todo_vtask.data.local.AppPreferences
import com.example.btt7_todo_vtask.model.AppDefaults
import com.example.btt7_todo_vtask.model.UserProfile
import com.example.btt7_todo_vtask.model.UserSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthRepository(
    private val preferences: AppPreferences
) {
    private val _session = MutableStateFlow(resolveInitialSession())
    val session: StateFlow<UserSession> = _session.asStateFlow()

    private fun resolveInitialSession(): UserSession {
        val saved = preferences.loadSession()
        val firebaseUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        return if (firebaseUser != null) {
            val profile = buildUserProfile(firebaseUser)
            val resolved = UserSession(
                isLoggedIn = true,
                userId = firebaseUser.uid.ifBlank { saved.userId },
                isGuest = firebaseUser.isAnonymous,
                profile = if (saved.isLoggedIn && saved.userId == firebaseUser.uid && saved.profile.email.isNotBlank() && profile.email.isBlank()) {
                    saved.profile
                } else {
                    profile
                }
            )
            preferences.saveSession(resolved)
            resolved
        } else {
            saved
        }
    }

    fun getCurrentUserId(): String = _session.value.userId.ifBlank { "guest_user" }

    fun saveSession(userId: String, profile: UserProfile, isGuest: Boolean) {
        val newSession = UserSession(
            isLoggedIn = true,
            userId = userId.ifBlank { "guest_user" },
            isGuest = isGuest,
            profile = profile
        )
        preferences.saveSession(newSession)
        _session.value = newSession
    }

    fun logout() {
        runCatching { FirebaseAuth.getInstance().signOut() }
        preferences.clearSession()
        _session.value = UserSession(
            isLoggedIn = false,
            userId = "guest_user",
            isGuest = true,
            profile = AppDefaults.guestUserProfile
        )
    }

    companion object {
        fun buildUserProfile(firebaseUser: FirebaseUser?): UserProfile {
            if (firebaseUser == null) {
                return AppDefaults.guestUserProfile
            }

            val googleAccount = firebaseUser.providerData.firstOrNull { it.providerId == "google.com" }
            val email = when {
                !googleAccount?.email.isNullOrBlank() -> googleAccount!!.email!!.trim()
                !firebaseUser.email.isNullOrBlank() -> firebaseUser.email!!.trim()
                else -> ""
            }
            val rawName = when {
                !googleAccount?.displayName.isNullOrBlank() -> googleAccount!!.displayName!!.trim()
                !firebaseUser.displayName.isNullOrBlank() -> firebaseUser.displayName!!.trim()
                else -> ""
            }
            val fullName = when {
                rawName.isNotBlank() -> rawName
                email.isNotBlank() -> email.substringBefore("@")
                !firebaseUser.phoneNumber.isNullOrBlank() -> firebaseUser.phoneNumber!!
                firebaseUser.isAnonymous -> "Khách"
                else -> "Người dùng"
            }
            val initials = when {
                rawName.isNotBlank() -> rawName.take(2).uppercase()
                email.isNotBlank() -> email.take(2).uppercase()
                !firebaseUser.phoneNumber.isNullOrBlank() -> firebaseUser.phoneNumber!!.takeLast(2)
                firebaseUser.isAnonymous -> "KH"
                else -> "ND"
            }
            val badge = when {
                firebaseUser.providerData.any { it.providerId == "google.com" } -> "✓ Đã liên kết tài khoản Google"
                email.isNotBlank() -> "✓ Đã đăng nhập bằng Email"
                !firebaseUser.phoneNumber.isNullOrBlank() -> "✓ Đã đăng nhập bằng SĐT"
                firebaseUser.isAnonymous -> "Tài khoản dùng thử (Khách)"
                else -> "✓ Đã đăng nhập"
            }

            return UserProfile(
                initials = initials,
                fullName = fullName,
                email = email,
                accountBadge = badge,
                completedTasks = 0,
                pendingTasks = 0,
                completionRate = "0%",
                weeklyStats = AppDefaults.defaultStats
            )
        }
    }
}

