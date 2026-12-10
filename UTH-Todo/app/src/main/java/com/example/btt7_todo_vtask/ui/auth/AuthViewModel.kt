package com.example.btt7_todo_vtask.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.remote.FirebaseService
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.TaskRepository
import com.example.btt7_todo_vtask.model.AppDefaults
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false
)

sealed interface AuthUiEvent {
    data class ShowMessage(val message: String) : AuthUiEvent
    data object NavigateHome : AuthUiEvent
}

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun signInWithGoogleCredential(
        context: Context,
        firebaseCredential: AuthCredential,
        googleEmail: String,
        googleDisplayName: String
    ) {
        _uiState.update { it.copy(isLoading = true) }
        FirebaseAuth.getInstance().signInWithCredential(firebaseCredential)
            .addOnCompleteListener { task ->
                _uiState.update { it.copy(isLoading = false) }
                if (task.isSuccessful) {
                    val user = FirebaseAuth.getInstance().currentUser
                    val base = AuthRepository.buildUserProfile(user)
                    val finalEmail = base.email.ifBlank { googleEmail }
                    val finalName = when {
                        base.fullName != "Người dùng" && base.fullName.isNotBlank() -> base.fullName
                        googleDisplayName.isNotBlank() -> googleDisplayName
                        finalEmail.isNotBlank() -> finalEmail.substringBefore("@")
                        else -> "Người dùng"
                    }
                    val profile = base.copy(
                        email = finalEmail,
                        fullName = finalName,
                        accountBadge = "✓ Đã liên kết tài khoản Google"
                    )
                    val uid = user?.uid?.ifBlank { "guest_user" } ?: "guest_user"
                    authRepository.saveSession(userId = uid, profile = profile, isGuest = false)
                    taskRepository.startSyncForUser(uid)
                    notificationRepository.startListeningForUser(uid)
                    FirebaseService.logEvent(context, "login_success", "user_email", profile.email)
                    viewModelScope.launch {
                        _events.send(AuthUiEvent.ShowMessage("Đăng nhập Google thành công!"))
                        _events.send(AuthUiEvent.NavigateHome)
                    }
                } else {
                    val errorMsg = task.exception?.localizedMessage ?: task.exception?.message ?: "Lỗi xác thực"
                    viewModelScope.launch {
                        _events.send(AuthUiEvent.ShowMessage("Đăng nhập Firebase thất bại: $errorMsg"))
                    }
                }
            }
    }

    fun signInAsGuest(context: Context) {
        _uiState.update { it.copy(isLoading = true) }
        FirebaseAuth.getInstance().signInAnonymously()
            .addOnCompleteListener { task ->
                _uiState.update { it.copy(isLoading = false) }
                if (task.isSuccessful) {
                    val user = FirebaseAuth.getInstance().currentUser
                    val uid = user?.uid?.ifBlank { "guest_user" } ?: "guest_user"
                    val profile = AuthRepository.buildUserProfile(user)
                    authRepository.saveSession(userId = uid, profile = profile, isGuest = true)
                    taskRepository.startSyncForUser(uid)
                    notificationRepository.startListeningForUser(uid)
                    FirebaseService.logEvent(context, "login_success", "user_email", "guest")
                    viewModelScope.launch {
                        _events.send(AuthUiEvent.ShowMessage("Đang dùng thử với tư cách Khách!"))
                        _events.send(AuthUiEvent.NavigateHome)
                    }
                } else {
                    // Allow offline guest mode using local Room database
                    authRepository.saveSession(
                        userId = "guest_user",
                        profile = AppDefaults.guestUserProfile,
                        isGuest = true
                    )
                    taskRepository.startSyncForUser("guest_user")
                    notificationRepository.startListeningForUser("guest_user")
                    viewModelScope.launch {
                        _events.send(AuthUiEvent.ShowMessage("Đang dùng thử ngoại tuyến với tư cách Khách!"))
                        _events.send(AuthUiEvent.NavigateHome)
                    }
                }
            }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.send(AuthUiEvent.ShowMessage(message))
        }
    }
}

