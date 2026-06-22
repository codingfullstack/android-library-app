package com.example.libraryapp.data.repository

import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.MessageResponse
import com.example.libraryapp.data.remote.dto.NotificationsResponseDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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

    suspend fun getNotifications(): NotificationsResponseDto {
        val response = apiService.getNotifications()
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







