package com.example.libraryapp.data.repository

import com.example.libraryapp.data.pagination.PaginationController
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.pagination.toPagedResult
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.MessageResponse
import com.example.libraryapp.data.remote.dto.NotificationsResponseDto
import com.example.libraryapp.data.remote.dto.UserNotificationDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NotificationListFilters(
    val category: String? = null,
    val unreadOnly: Boolean = false,
    val perPage: Int = 20
)

class NotificationsSaugykla(
    private val apiService: ApiService
) {
    companion object {
        private val _unreadCount = MutableStateFlow(0)
        val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

        fun incrementUnreadCount() {
            _unreadCount.update { count -> count + 1 }
        }

        fun setUnreadCount(count: Int) {
            _unreadCount.value = count.coerceAtLeast(0)
        }
    }

    val unreadCount: StateFlow<Int> = Companion.unreadCount

    private val paginationController = PaginationController(
        initialFilters = NotificationListFilters(),
        getId = { notification: UserNotificationDto -> notification.id },
        loadPage = { filters, page ->
            val response = apiService.getNotifications(page = page, perPage = filters.perPage)
            setUnreadCount(response.unread_count)
            response.toPagedResult()
        }
    )

    val pagedNotifications: StateFlow<PaginationState<UserNotificationDto, NotificationListFilters>> = paginationController.state

    suspend fun loadFirstPage(filters: NotificationListFilters = pagedNotifications.value.filters): PaginationState<UserNotificationDto, NotificationListFilters> {
        return paginationController.loadFirstPage(filters)
    }

    suspend fun loadNextPage(): PaginationState<UserNotificationDto, NotificationListFilters> {
        return paginationController.loadNextPage()
    }

    suspend fun refresh(): PaginationState<UserNotificationDto, NotificationListFilters> {
        return paginationController.refresh()
    }

    suspend fun retry(): PaginationState<UserNotificationDto, NotificationListFilters> {
        return paginationController.retry()
    }

    suspend fun updateFilters(filters: NotificationListFilters): PaginationState<UserNotificationDto, NotificationListFilters> {
        return paginationController.updateFilters(filters)
    }

    suspend fun getNotifications(page: Int? = null, perPage: Int = 100): NotificationsResponseDto {
        val response = apiService.getNotifications(page = page, perPage = perPage)
        setUnreadCount(response.unread_count)
        return response
    }

    suspend fun getUnreadCount(): Int = refreshUnreadCount()

    suspend fun refreshUnreadCount(): Int {
        val count = apiService.getUnreadNotificationCount().unread_count
        setUnreadCount(count)
        return count
    }

    suspend fun markAllRead(): MessageResponse {
        val response = apiService.markAllNotificationsRead()
        refreshUnreadCount()
        return response
    }

    suspend fun markRead(id: String): MessageResponse {
        val response = apiService.markNotificationRead(id)
        refreshUnreadCount()
        return response
    }
}







