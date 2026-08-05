package com.example.libraryapp.ui.member

import android.app.Application
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.remote.dto.ReservationSummaryDto
import com.example.libraryapp.data.remote.dto.ReservationsResponseDto
import com.example.libraryapp.data.repository.ReservationCancelResult
import com.example.libraryapp.data.repository.ReservationCancellationException
import com.example.libraryapp.data.repository.ReservationListFilters
import com.example.libraryapp.data.repository.ReservationsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MemberReservationsViewModelCancelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cancelReservationReplacesItemWithServerStateAndRefreshes() = runTest {
        val active = reservation(id = 1, status = "laukia", canCancel = true)
        val cancelled = active.copy(status = "atsaukta", status_label = "Atsaukta", can_cancel = false, is_pending = false)
        val repository = FakeReservationsRepository(
            initialItems = listOf(active),
            cancelResult = ReservationCancelResult("Rezervacija atsaukta.", cancelled)
        )
        val viewModel = MemberReservationsViewModel(Application(), repository)
        advanceUntilIdle()

        viewModel.cancelReservation(1)
        advanceUntilIdle()

        assertEquals(1, repository.cancelCalls)
        assertEquals(1, repository.refreshCalls)
        assertEquals("Rezervacija atsaukta.", viewModel.state.value.actionMessage)
        assertEquals("atsaukta", viewModel.state.value.reservations.single().status)
        assertFalse(viewModel.state.value.reservations.single().can_cancel == true)
        assertNull(viewModel.state.value.cancelMutation.pendingReservationId)
    }

    @Test
    fun cancelReservationMaps403() = runTest {
        assertViewModelError(
            ReservationCancellationException(403, "Neturite teises atsaukti."),
            "Neturite teises atsaukti."
        )
    }

    @Test
    fun cancelReservationMaps409() = runTest {
        assertViewModelError(
            ReservationCancellationException(409, "Rezervacija jau pasikeite."),
            "Rezervacija jau pasikeite."
        )
    }

    @Test
    fun cancelReservationMaps422StaleCanCancel() = runTest {
        assertViewModelError(
            ReservationCancellationException(422, "Rezervacijos atsaukti nebegalima."),
            "Rezervacijos atsaukti nebegalima."
        )
    }

    @Test
    fun cancelReservationMapsNetworkError() = runTest {
        assertViewModelError(
            ReservationCancellationException(null, "Nepavyko prisijungti prie serverio."),
            "Nepavyko prisijungti prie serverio."
        )
    }

    @Test
    fun doubleClickDoesNotSendSecondRequest() = runTest {
        val release = CompletableDeferred<Unit>()
        val repository = FakeReservationsRepository(
            initialItems = listOf(reservation(id = 1, canCancel = true)),
            cancelResult = ReservationCancelResult("ok", reservation(id = 1, status = "atsaukta", canCancel = false)),
            waitForCancel = release
        )
        val viewModel = MemberReservationsViewModel(Application(), repository)
        advanceUntilIdle()

        viewModel.cancelReservation(1)
        advanceUntilIdle()
        viewModel.cancelReservation(1)
        advanceUntilIdle()

        assertEquals(1, repository.cancelCalls)
        assertEquals(1, viewModel.state.value.cancelMutation.pendingReservationId)

        release.complete(Unit)
        advanceUntilIdle()

        assertNull(viewModel.state.value.cancelMutation.pendingReservationId)
    }

    private suspend fun TestScope.assertViewModelError(error: ReservationCancellationException, expected: String) {
        val repository = FakeReservationsRepository(
            initialItems = listOf(reservation(id = 1, canCancel = true)),
            cancelError = error
        )
        val viewModel = MemberReservationsViewModel(Application(), repository)
        advanceUntilIdle()

        viewModel.cancelReservation(1)
        advanceUntilIdle()

        assertEquals(1, repository.cancelCalls)
        assertEquals(1, repository.refreshCalls)
        assertEquals(expected, viewModel.state.value.error)
        assertNull(viewModel.state.value.cancelMutation.pendingReservationId)
    }

    private class FakeReservationsRepository(
        initialItems: List<ReservationDto>,
        private val cancelResult: ReservationCancelResult? = null,
        private val cancelError: ReservationCancellationException? = null,
        private val waitForCancel: CompletableDeferred<Unit>? = null
    ) : ReservationsRepository {
        override val summary = MutableStateFlow(ReservationSummaryDto(active_count = initialItems.size))
        override val pagedReservations = MutableStateFlow(
            PaginationState(
                items = initialItems,
                filters = ReservationListFilters(),
                currentPage = 1,
                lastPage = 1,
                isLoading = false
            )
        )
        var cancelCalls = 0
        var refreshCalls = 0

        override suspend fun loadFirstPage(filters: ReservationListFilters) = pagedReservations.value
        override suspend fun loadNextPage() = pagedReservations.value
        override suspend fun retry() = pagedReservations.value
        override suspend fun updateFilters(filters: ReservationListFilters) = pagedReservations.value
        override suspend fun getReservations(search: String?, status: String?, page: Int?, perPage: Int) = ReservationsResponseDto()

        override suspend fun refresh(): PaginationState<ReservationDto, ReservationListFilters> {
            refreshCalls += 1
            return pagedReservations.value
        }

        override suspend fun cancelReservation(reservationId: Int): ReservationCancelResult {
            cancelCalls += 1
            waitForCancel?.await()
            cancelError?.let { throw it }
            return requireNotNull(cancelResult)
        }
    }

    private fun reservation(
        id: Int,
        status: String = "laukia",
        canCancel: Boolean = true
    ): ReservationDto {
        return ReservationDto(
            id = id,
            library_id = 1,
            book_id = 7,
            user_id = 9,
            scope = "library",
            branch_id = null,
            status = status,
            status_label = status,
            reserved_at = "2026-07-27T10:00:00Z",
            ready_at = null,
            expires_at = null,
            notes = null,
            is_pending = status != "atsaukta",
            is_ready = false,
            is_current = status != "atsaukta",
            can_cancel = canCancel,
            display_status = status,
            reservation_scope = "library",
            book = null,
            user = null,
            branch = null,
            pickup_branch = null,
            queuePosition = 1,
            queueSize = 1
        )
    }
}
