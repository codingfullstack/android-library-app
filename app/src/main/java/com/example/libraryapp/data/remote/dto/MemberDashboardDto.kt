package com.example.libraryapp.data.remote.dto

data class MemberDashboardDto(
    val active_loans_count: Int,
    val active_reservations_count: Int,
    val overdue_loans_count: Int,
    val unread_notifications_count: Int,
    val active_loans: List<ActiveLoanListItemDto>,
    val active_reservations: List<ReservationDto>,
    val recent_notifications: List<UserNotificationDto>
)








