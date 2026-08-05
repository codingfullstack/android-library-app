package com.example.libraryapp.ui.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.UserNotificationDto
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import com.example.libraryapp.data.repository.NotificationListFilters
import com.example.libraryapp.data.repository.NotificationsSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsState(
    val pagination: PaginationState<UserNotificationDto, NotificationListFilters> = PaginationState(filters = NotificationListFilters(), isLoading = true),
    val unreadCount: Int = 0,
    val error: String? = null,
    val isMarkingRead: Boolean = false,
    val actionMessage: String? = null
) {
    val notifications: List<UserNotificationDto>
        get() = pagination.items

    val isLoading: Boolean
        get() = pagination.isLoading

    val isRefreshing: Boolean
        get() = pagination.isRefreshing
}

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
        viewModelScope.launch {
            repository.pagedNotifications.collect { pagination ->
                _state.update { current -> current.copy(pagination = pagination, error = pagination.error) }
            }
        }
        loadNotifications()
    }

    fun loadNotifications(isRefresh: Boolean = false) {
        viewModelScope.launch {
            try {
                if (isRefresh) repository.refresh() else repository.loadFirstPage()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.readDisplayableApiErrorMessage("Nepavyko gauti pranesimu.")) }
            }
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            repository.loadNextPage()
        }
    }

    fun retry() {
        viewModelScope.launch {
            repository.retry()
        }
    }

    fun updateFilters(category: String?, unreadOnly: Boolean) {
        viewModelScope.launch {
            repository.updateFilters(
                _state.value.pagination.filters.copy(
                    category = category,
                    unreadOnly = unreadOnly
                )
            )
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
                repository.refresh()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    actionMessage = e.readDisplayableApiErrorMessage("Nepavyko pazymeti pranesimo.")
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
                repository.refresh()

                _state.value = _state.value.copy(
                    isMarkingRead = false,
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isMarkingRead = false,
                    actionMessage = e.readDisplayableApiErrorMessage("Nepavyko pazymeti pranesimu.")
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = null)
    }
}
