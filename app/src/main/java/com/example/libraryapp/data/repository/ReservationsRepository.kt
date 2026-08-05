package com.example.libraryapp.data.repository

import com.example.libraryapp.data.pagination.PaginationController
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.pagination.toPagedResult
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.remote.dto.ReservationSummaryDto
import com.example.libraryapp.data.remote.dto.ReservationsResponseDto
import com.example.libraryapp.data.remote.isSessionExpiredError
import com.example.libraryapp.data.remote.readApiErrorMessage
import java.io.IOException
import java.lang.reflect.UndeclaredThrowableException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException

data class ReservationListFilters(
    val search: String = "",
    val status: String? = null,
    val perPage: Int = 20
)

data class ReservationCancelResult(
    val message: String,
    val reservation: ReservationDto
)

class ReservationCancellationException(
    val statusCode: Int?,
    override val message: String
) : Exception(message)

interface ReservationsRepository {
    val summary: StateFlow<ReservationSummaryDto?>
    val pagedReservations: StateFlow<PaginationState<ReservationDto, ReservationListFilters>>

    suspend fun loadFirstPage(filters: ReservationListFilters = pagedReservations.value.filters): PaginationState<ReservationDto, ReservationListFilters>
    suspend fun loadNextPage(): PaginationState<ReservationDto, ReservationListFilters>
    suspend fun refresh(): PaginationState<ReservationDto, ReservationListFilters>
    suspend fun retry(): PaginationState<ReservationDto, ReservationListFilters>
    suspend fun updateFilters(filters: ReservationListFilters): PaginationState<ReservationDto, ReservationListFilters>
    suspend fun getReservations(
        search: String? = null,
        status: String? = null,
        page: Int? = null,
        perPage: Int = 100
    ): ReservationsResponseDto
    suspend fun cancelReservation(reservationId: Int): ReservationCancelResult
}

class ReservationsSaugykla(
    private val api: ApiService
) : ReservationsRepository {
    private val _summary = MutableStateFlow<ReservationSummaryDto?>(null)
    override val summary: StateFlow<ReservationSummaryDto?> = _summary.asStateFlow()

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

    override val pagedReservations: StateFlow<PaginationState<ReservationDto, ReservationListFilters>> = paginationController.state

    override suspend fun loadFirstPage(filters: ReservationListFilters): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.loadFirstPage(filters)
    }

    override suspend fun loadNextPage(): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.loadNextPage()
    }

    override suspend fun refresh(): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.refresh()
    }

    override suspend fun retry(): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.retry()
    }

    override suspend fun updateFilters(filters: ReservationListFilters): PaginationState<ReservationDto, ReservationListFilters> {
        return paginationController.updateFilters(filters)
    }

    override suspend fun getReservations(
        search: String?,
        status: String?,
        page: Int?,
        perPage: Int
    ): ReservationsResponseDto {
        return api.getReservations(
            search = search?.takeIf { it.isNotBlank() },
            status = status,
            page = page,
            perPage = perPage
        )
    }

    override suspend fun cancelReservation(reservationId: Int): ReservationCancelResult {
        return try {
            val response = api.cancelReservation(reservationId)
            val reservation = response.reservation
                ?: throw ReservationCancellationException(
                    statusCode = null,
                    message = "Serveris negrąžino atnaujintos rezervacijos."
                )

            ReservationCancelResult(
                message = response.message,
                reservation = reservation
            )
        } catch (e: ReservationCancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.isSessionExpiredError()) {
                throw e
            }

            throw ReservationCancellationException(
                statusCode = e.code(),
                message = e.readApiErrorMessage(cancelFallbackForStatus(e.code()))
            )
        } catch (e: IOException) {
            if (e.isSessionExpiredError()) {
                throw e
            }

            throw ReservationCancellationException(
                statusCode = null,
                message = "Nepavyko prisijungti prie serverio. Patikrinkite interneto ryšį."
            )
        } catch (e: UndeclaredThrowableException) {
            if (e.undeclaredThrowable?.isSessionExpiredError() == true) {
                throw e.undeclaredThrowable
            }

            if (e.undeclaredThrowable is IOException) {
                throw ReservationCancellationException(
                    statusCode = null,
                    message = "Nepavyko prisijungti prie serverio. Patikrinkite interneto ryšį."
                )
            }
            throw e
        }
    }

    private fun cancelFallbackForStatus(statusCode: Int): String {
        return when (statusCode) {
            401 -> "Sesija baigėsi. Prisijunkite iš naujo."
            403 -> "Neturite teisės atšaukti šios rezervacijos."
            404 -> "Rezervacija nerasta arba nebeprieinama."
            409 -> "Rezervacijos būsena pasikeitė. Atnaujinkite sąrašą."
            422 -> "Rezervacijos atšaukti negalima."
            else -> "Nepavyko atšaukti rezervacijos."
        }
    }
}







