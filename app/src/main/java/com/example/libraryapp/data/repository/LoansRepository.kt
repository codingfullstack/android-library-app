package com.example.libraryapp.data.repository

import com.example.libraryapp.data.pagination.PaginationController
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.pagination.toPagedResult
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.MessageResponse
import com.example.libraryapp.data.remote.dto.PaginatedResponseDto
import kotlinx.coroutines.flow.StateFlow

data class LoanListFilters(
    val search: String = "",
    val viewFilter: String = "ALL",
    val status: String? = null,
    val sort: String? = "NEWEST",
    val perPage: Int = 20
)

class LoansSaugykla(
    private val api: ApiService
) {
    private val paginationController = PaginationController(
        initialFilters = LoanListFilters(),
        getId = { loan: ActiveLoanListItemDto -> loan.id ?: loan.book_copy_id },
        loadPage = { filters, page ->
            api.getActiveLoans(
                search = filters.search.takeIf { it.isNotBlank() },
                status = filters.status,
                page = page,
                perPage = filters.perPage
            ).toPagedResult()
        }
    )

    val pagedLoans: StateFlow<PaginationState<ActiveLoanListItemDto, LoanListFilters>> = paginationController.state

    suspend fun loadFirstPage(filters: LoanListFilters = pagedLoans.value.filters): PaginationState<ActiveLoanListItemDto, LoanListFilters> {
        return paginationController.loadFirstPage(filters)
    }

    suspend fun loadNextPage(): PaginationState<ActiveLoanListItemDto, LoanListFilters> {
        return paginationController.loadNextPage()
    }

    suspend fun refresh(): PaginationState<ActiveLoanListItemDto, LoanListFilters> {
        return paginationController.refresh()
    }

    suspend fun retry(): PaginationState<ActiveLoanListItemDto, LoanListFilters> {
        return paginationController.retry()
    }

    suspend fun updateFilters(filters: LoanListFilters): PaginationState<ActiveLoanListItemDto, LoanListFilters> {
        return paginationController.updateFilters(filters)
    }

    suspend fun getActiveLoans(
        search: String? = null,
        status: String? = null,
        page: Int? = null,
        perPage: Int = 100
    ): PaginatedResponseDto<ActiveLoanListItemDto> {
        return api.getActiveLoans(
            search = search?.takeIf { it.isNotBlank() },
            status = status,
            page = page,
            perPage = perPage
        )
    }

    suspend fun returnBookCopy(copyId: Int): MessageResponse {
        return api.returnBookCopy(copyId)
    }
}






