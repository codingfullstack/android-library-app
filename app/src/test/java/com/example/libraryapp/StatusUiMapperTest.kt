package com.example.libraryapp

import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.ui.common.LoanDisplayStatus
import com.example.libraryapp.ui.common.ReservationDisplayStatus
import com.example.libraryapp.ui.common.StatusColorToken
import com.example.libraryapp.ui.common.displayStatus
import com.example.libraryapp.ui.common.loanDisplayStatus
import com.example.libraryapp.ui.common.uiStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusUiMapperTest {
    @Test
    fun mapsAllReservationStatuses() {
        assertEquals(ReservationDisplayStatus.ACTIVE, reservation(status = "laukia").displayStatus())
        assertEquals(ReservationDisplayStatus.READY, reservation(status = "paruošta", isReady = true).displayStatus())
        assertEquals(ReservationDisplayStatus.FULFILLED, reservation(status = "įvykdyta").displayStatus())
        assertEquals(ReservationDisplayStatus.CANCELLED, reservation(status = "atšaukta", isPending = false).displayStatus())
        assertEquals(ReservationDisplayStatus.EXPIRED, reservation(status = "pasibaigusi", isPending = false).displayStatus())
    }

    @Test
    fun mapsAllLoanStatuses() {
        assertEquals(LoanDisplayStatus.ACTIVE, loan(status = "aktyvi").displayStatus())
        assertEquals(LoanDisplayStatus.DUE_SOON, loan(status = "aktyvi", isDueSoon = true).displayStatus())
        assertEquals(LoanDisplayStatus.OVERDUE, loan(status = "vėluoja", isOverdue = true).displayStatus())
        assertEquals(LoanDisplayStatus.RETURNED, loan(status = "grąžinta", returnedAt = "2026-07-27T10:00:00Z").displayStatus())
    }

    @Test
    fun unknownStatusesUseSafeFallback() {
        assertEquals(ReservationDisplayStatus.UNKNOWN, reservation(status = "new-server-status", isPending = false).displayStatus())
        assertEquals(LoanDisplayStatus.UNKNOWN, loanDisplayStatus("new-server-status", null, null, null))
        assertEquals(R.string.status_unknown, ReservationDisplayStatus.UNKNOWN.uiStyle().labelRes)
        assertEquals(R.string.status_unknown, LoanDisplayStatus.UNKNOWN.uiStyle().labelRes)
    }

    @Test
    fun readyOverdueCancelledAndExpiredPresentationUsesExpectedTokens() {
        assertEquals(StatusColorToken.INFO, reservation(status = "ready", isReady = true).displayStatus().uiStyle().colorToken)
        assertEquals(StatusColorToken.DANGER, loan(status = "aktyvi", isOverdue = true).displayStatus().uiStyle().colorToken)
        assertEquals(StatusColorToken.DANGER, reservation(status = "cancelled", isPending = false).displayStatus().uiStyle().colorToken)
        assertEquals(StatusColorToken.NEUTRAL, reservation(status = "expired", isPending = false).displayStatus().uiStyle().colorToken)
    }

    private fun reservation(
        status: String,
        isReady: Boolean = false,
        isPending: Boolean = true
    ): ReservationDto {
        return ReservationDto(
            id = 1,
            library_id = 1,
            book_id = 1,
            user_id = 1,
            scope = "library",
            branch_id = null,
            status = status,
            status_label = null,
            reserved_at = null,
            ready_at = null,
            expires_at = null,
            notes = null,
            is_pending = isPending,
            is_ready = isReady,
            is_current = isPending || isReady,
            can_cancel = isPending || isReady,
            display_status = null,
            reservation_scope = "library",
            book = null,
            user = null,
            branch = null,
            pickup_branch = null,
            queuePosition = null,
            queueSize = null
        )
    }

    private fun loan(
        status: String,
        returnedAt: String? = null,
        isOverdue: Boolean? = null,
        isDueSoon: Boolean? = null
    ): ActiveLoanListItemDto {
        return ActiveLoanListItemDto(
            id = 1,
            library_id = 1,
            book_copy_id = 1,
            user_id = 1,
            borrowed_at = null,
            due_at = null,
            returned_at = returnedAt,
            status = status,
            status_label = null,
            display_status = null,
            is_overdue = isOverdue,
            is_due_soon = isDueSoon,
            overdue_days = null,
            can_renew = null,
            can_return = null,
            renewal_count = null,
            notes = null,
            user = null,
            bookCopy = null
        )
    }
}
