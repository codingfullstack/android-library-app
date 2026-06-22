package com.example.libraryapp.data.remote.dto

data class DashboardSummaryResponseDto(
    val summary: DashboardSummaryDto
)

data class DashboardSummaryDto(
    val book_copies_count: Int = 0,
    val available_book_copies_count: Int = 0,
    val active_loans_count: Int = 0,
    val active_reservations_count: Int = 0,
    val active_members_count: Int = 0,
    val overdue_loans_count: Int = 0
)
