package com.example.libraryapp.data.repository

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

class BooksSaugykla(
    private val api: ApiService
) {
    suspend fun getBooks(): List<BookDto> {
        return api.getBooks()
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
        notes: String? = null,
        overrideReservation: Boolean = false,
        overrideReason: String? = null
    ): MessageResponse {
        return api.borrowBookCopy(
            id = id,
            request = BorrowRequest(
                user_id = userId,
                due_at = dueAt,
                no_due_date = noDueDate,
                notes = notes,
                override_reservation = overrideReservation,
                override_reason = overrideReason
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
        expiresAt: String? = null,
        notes: String? = null
    ): CreateReservationResponse {
        return api.createReservation(
            CreateReservationRequest(
                book_id = bookId,
                user_id = userId,
                scope = scope,
                branch_id = branchId,
                expires_at = expiresAt,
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







