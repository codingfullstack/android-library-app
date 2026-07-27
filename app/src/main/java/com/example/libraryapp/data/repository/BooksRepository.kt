package com.example.libraryapp.data.repository

import com.example.libraryapp.data.pagination.PaginationController
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.pagination.toPagedResult
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.BookDetailsDto
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.data.remote.dto.BorrowRequest
import com.example.libraryapp.data.remote.dto.CreateReservationRequest
import com.example.libraryapp.data.remote.dto.CreateReservationResponse
import com.example.libraryapp.data.remote.dto.LifecycleRequest
import com.example.libraryapp.data.remote.dto.LifecycleResponse
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.MessageResponse
import com.example.libraryapp.data.remote.dto.PaginatedResponseDto
import kotlinx.coroutines.flow.StateFlow

data class BookListFilters(
    val search: String = "",
    val viewFilter: String = "ALL",
    val availability: String? = null,
    val sort: String? = "title",
    val direction: String? = "asc",
    val perPage: Int = 20
)

class BooksSaugykla(
    private val api: ApiService
) {
    private val paginationController = PaginationController(
        initialFilters = BookListFilters(),
        getId = { book: BookDto -> book.id },
        loadPage = { filters, page ->
            api.getBooks(
                search = filters.search.takeIf { it.isNotBlank() },
                availability = filters.availability,
                sort = filters.sort,
                direction = filters.direction,
                page = page,
                perPage = filters.perPage
            ).toPagedResult()
        }
    )

    val pagedBooks: StateFlow<PaginationState<BookDto, BookListFilters>> = paginationController.state

    suspend fun loadFirstPage(filters: BookListFilters = pagedBooks.value.filters): PaginationState<BookDto, BookListFilters> {
        return paginationController.loadFirstPage(filters)
    }

    suspend fun loadNextPage(): PaginationState<BookDto, BookListFilters> {
        return paginationController.loadNextPage()
    }

    suspend fun refresh(): PaginationState<BookDto, BookListFilters> {
        return paginationController.refresh()
    }

    suspend fun retry(): PaginationState<BookDto, BookListFilters> {
        return paginationController.retry()
    }

    suspend fun updateFilters(filters: BookListFilters): PaginationState<BookDto, BookListFilters> {
        return paginationController.updateFilters(filters)
    }

    suspend fun getBooks(
        search: String? = null,
        availability: String? = null,
        sort: String? = null,
        direction: String? = null,
        page: Int? = null,
        perPage: Int = 100
    ): PaginatedResponseDto<BookDto> {
        return api.getBooks(
            search = search?.takeIf { it.isNotBlank() },
            availability = availability,
            sort = sort,
            direction = direction,
            page = page,
            perPage = perPage
        )
    }

    suspend fun getBookDetails(id: Int): BookDetailsDto {
        return api.getBookDetails(id)
    }

    suspend fun searchMembers(query: String): List<MemberDto> {
        return api.searchMembers(query)
    }

    suspend fun borrowBookCopy(
        id: Int,
        userId: Int,
        dueAt: String? = null,
        noDueDate: Boolean = false,
        notes: String? = null
    ): MessageResponse {
        return api.borrowBookCopy(
            id = id,
            request = BorrowRequest(
                user_id = userId,
                due_at = dueAt,
                no_due_date = noDueDate,
                notes = notes
            )
        )
    }

    suspend fun returnBookCopy(id: Int): MessageResponse {
        return api.returnBookCopy(id)
    }

    suspend fun createReservation(
        bookId: Int,
        userId: Int? = null,
        scope: String? = null,
        branchId: Int? = null,
        notes: String? = null
    ): CreateReservationResponse {
        return api.createReservation(
            CreateReservationRequest(
                book_id = bookId,
                user_id = userId,
                scope = scope,
                branch_id = branchId,
                notes = notes
            )
        )
    }

    suspend fun updateBookCopyLifecycle(
        copyId: Int,
        targetStatus: String,
        reasonNotes: String
    ): LifecycleResponse {
        return api.updateBookCopyLifecycle(
            id = copyId,
            request = LifecycleRequest(
                target_status = targetStatus,
                reason_notes = reasonNotes
            )
        )
    }
}







