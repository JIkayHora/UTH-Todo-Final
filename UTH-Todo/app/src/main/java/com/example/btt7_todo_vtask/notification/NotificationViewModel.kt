package com.example.btt7_todo_vtask.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt7_todo_vtask.data.repository.AuthRepository
import com.example.btt7_todo_vtask.data.repository.NotificationRepository
import com.example.btt7_todo_vtask.data.repository.SettingsRepository
import com.example.btt7_todo_vtask.model.AppSettingsState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationViewModel(
    authRepository: AuthRepository,
    private val notificationRepository: NotificationRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(NotificationCategory.ALL)
    val selectedTab: StateFlow<NotificationCategory> = _selectedTab.asStateFlow()

    val settings: StateFlow<AppSettingsState> = settingsRepository.settings

    private val _allNotifications = MutableStateFlow<List<NotificationItem>>(emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val visibleNotifications: StateFlow<List<NotificationItem>> = combine(
        _allNotifications,
        _selectedTab
    ) { list, tab ->
        list.filter { item ->
            when (tab) {
                NotificationCategory.ALL -> true
                NotificationCategory.STUDY -> item.category == NotificationCategory.STUDY
                NotificationCategory.LIFE -> item.category == NotificationCategory.LIFE
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allUnreadCount: StateFlow<Int> = combine(_allNotifications, _selectedTab) { list, _ ->
        list.count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val studyUnreadCount: StateFlow<Int> = combine(_allNotifications, _selectedTab) { list, _ ->
        list.count { it.category == NotificationCategory.STUDY && !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val lifeUnreadCount: StateFlow<Int> = combine(_allNotifications, _selectedTab) { list, _ ->
        list.count { it.category == NotificationCategory.LIFE && !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    init {
        viewModelScope.launch {
            authRepository.session
                .flatMapLatest { session ->
                    notificationRepository.observeNotifications(session.userId)
                }
                .collect { realNotifications ->
                    _allNotifications.value = realNotifications.map { it.toNotificationItem() }
                    _isLoading.value = false
                }
        }
    }

    fun selectTab(tab: NotificationCategory) {
        _selectedTab.value = tab
    }

    fun markAllAsRead() {
        val ids = _allNotifications.value.map { it.id }
        _allNotifications.value = _allNotifications.value.map { it.copy(isRead = true) }
        notificationRepository.markAllAsRead(ids)
    }

    fun markAsRead(id: String) {
        val target = _allNotifications.value.find { it.id == id }
        if (target == null || target.isRead) return
        _allNotifications.value = _allNotifications.value.map { item ->
            if (item.id == id) item.copy(isRead = true) else item
        }
        notificationRepository.markAsRead(id)
    }

    fun deleteNotification(id: String) {
        _allNotifications.value = _allNotifications.value.filterNot { it.id == id }
        notificationRepository.deleteNotification(id)
    }

    fun clearAllNotifications() {
        val ids = _allNotifications.value.map { it.id }
        _allNotifications.value = emptyList()
        notificationRepository.clearAllNotifications(ids)
    }
}
