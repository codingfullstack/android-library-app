package com.example.libraryapp.data.remote.dto

data class ReservationsResponseDto(
    val data: List<ReservationDto> = emptyList(),
    val links: PaginatorLinksDto? = null,
    val meta: PaginationMetaDto? = null,
    val summary: ReservationSummaryDto? = null
)

data class ReservationSummaryDto(
    val all_count: Int = 0,
    val active_count: Int = 0,
    val fulfilled_count: Int = 0,
    val cancelled_count: Int = 0,
    val expired_count: Int = 0
)







