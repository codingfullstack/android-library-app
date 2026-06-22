package com.example.libraryapp.ui.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.UserNotificationDto
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.NotificationsSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val notifications: List<UserNotificationDto> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null,
    val isMarkingRead: Boolean = false,
    val actionMessage: String? = null
)

class NotificationsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NotificationsSaugykla(ApiClient.create(application))

    private val _state = MutableStateFlow(NotificationsState())
    val state: StateFlow<NotificationsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.unreadCount.collect { count ->
                _state.update { current -> current.copy(unreadCount = count) }
            }
        }
        loadNotifications()
    }

    fun loadNotifications(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = !isRefresh,
                isRefreshing = isRefresh,
                error = null
            )

            try {
                val response = repository.getNotifications()
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    notifications = response.items,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readApiErrorMessage("Nepavyko gauti pranešimų.")
                )
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadNotifications(isRefresh = true)
    }

    fun markRead(notification: UserNotificationDto) {
        if (notification.read_at != null) {
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(actionMessage = null)

            try {
                repository.markRead(notification.id)
                val refreshed = repository.getNotifications()

                _state.value = _state.value.copy(
                    notifications = refreshed.items
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    actionMessage = e.readApiErrorMessage("Nepavyko pažymėti pranešimo.")
                )
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isMarkingRead = true,
                actionMessage = null
            )

            try {
                val response = repository.markAllRead()
                val refreshed = repository.getNotifications()

                _state.value = _state.value.copy(
                    isMarkingRead = false,
                    notifications = refreshed.items,
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isMarkingRead = false,
                    actionMessage = e.readApiErrorMessage("Nepavyko pažymėti pranešimų.")
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = null)
    }
}
