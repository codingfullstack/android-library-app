package com.example.libraryapp.data.remote.dto

data class NotificationsResponseDto(
    val data: List<UserNotificationDto> = emptyList(),
    val links: PaginatorLinksDto? = null,
    val meta: PaginationMetaDto? = null,
    val unread_count: Int = 0
) {
    val items: List<UserNotificationDto>
        get() = data
}







