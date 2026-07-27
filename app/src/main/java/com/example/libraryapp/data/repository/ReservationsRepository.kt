package com.example.libraryapp.data.repository

import com.example.libraryapp.data.pagination.PaginationController
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.pagination.toPagedResult
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.remote.dto.ReservationSummaryDto
import com.example.libraryapp.data.remote.dto.ReservationsResponseDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReservationListFilters(
    val search: String = "",
    val status: String? = null,
    val perPage: Int = 20
)

class ReservationsSaugykla(
    private val api: ApiService
) {
    private val _summary = MutableStateFlow<ReservationSummaryDto?>(null)
    val summary: StateFlow<ReservationSummaryDto?> = _summary.asStateFlow()

    private val paginationController = PaginationController(
        initialFilters = ReservationListFilters(),
        getId = { reservation: ReservationDto -> reservation.id },
        loadPage = { filters, page ->
            val response = api.getReservations(
                search = filters.search.takeIf { it.isNotBlank() },
                status = filters.status,
                page = page,
                perPage = filters.perPage
            )
            _summary.value = response.summary
            response.toPagedResult()
        }
    )

    val pagedReservations: StateFlow<PaginationState<ReservationDto, ReservationListFilters>> = paginationController.state

    suspend fun loadFirstPage(filters: ReservationListFilters = pagedReservations.value.filters): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.loadFirstPage(filters)
    }

    suspend fun loadNextPage(): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.loadNextPage()
    }

    suspend fun refresh(): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.refresh()
    }

    suspend fun retry(): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.retry()
    }

    suspend fun updateFilters(filters: ReservationListFilters): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.updateFilters(filters)
    }

    suspend fun getReservations(
        search: String? = null,
        status: String? = null,
        page: Int? = null,
        perPage: Int = 100
    ): ReservationsResponseDto {
        return api.getReservations(
            search = search?.takeIf { it.isNotBlank() },
            status = status,
            page = page,
            perPage = perPage
        )
    }
}







