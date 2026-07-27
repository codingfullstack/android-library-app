package com.example.libraryapp.data.pagination

import com.example.libraryapp.data.remote.dto.NotificationsResponseDto
import com.example.libraryapp.data.remote.dto.PaginatedResponseDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.remote.dto.ReservationsResponseDto
import com.example.libraryapp.data.remote.dto.UserNotificationDto

fun <T> PaginatedResponseDto<T>.toPagedResult(): PagedResult<T> {
    return PagedResult(
        data = data,
        links = links,
        meta = meta
    )
}

fun ReservationsResponseDto.toPagedResult(): PagedResult<ReservationDto> {
    return PagedResult(
        data = data,
        links = links,
        meta = meta
    )
}

fun NotificationsResponseDto.toPagedResult(): PagedResult<UserNotificationDto> {
    return PagedResult(
        data = data,
        links = links,
        meta = meta
    )
}
