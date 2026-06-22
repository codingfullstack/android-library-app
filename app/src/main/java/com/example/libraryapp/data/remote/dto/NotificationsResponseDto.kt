package com.example.libraryapp.data.remote.dto

data class NotificationsResponseDto(
    val items: List<UserNotificationDto> = emptyList(),
    val unread_count: Int = 0
)







