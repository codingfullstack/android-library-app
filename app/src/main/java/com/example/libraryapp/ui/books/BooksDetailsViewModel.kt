package com.example.libraryapp.ui.books

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.BookDetailsDto
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import com.example.libraryapp.data.repository.AuthSaugykla
import com.example.libraryapp.data.repository.BooksSaugykla
import com.example.libraryapp.data.repository.ReservationCancellationException
import com.example.libraryapp.data.repository.ReservationsSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BookDetailsState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isActionLoading: Boolean = false,
    val cancelReservationId: Int? = null,
    val isSearchingMembers: Boolean = false,
    val book: BookDetailsDto? = null,
    val currentUser: UserDto? = null,
    val members: List<MemberDto> = emptyList(),
    val error: String? = null,
    val actionMessage: String? = null
)

class BookDetailsViewModel(application: Application) : AndroidViewModel(application) {

    private val api = ApiClient.create(application)
    private val booksSaugykla = BooksSaugykla(api)
    private val authSaugykla = AuthSaugykla(api)
    private val reservationsSaugykla = ReservationsSaugykla(api)

    private val _state = MutableStateFlow(BookDetailsState())
    val state: StateFlow<BookDetailsState> = _state.asStateFlow()

    private var currentBookId: Int? = null

    fun loadBook(id: Int, isRefresh: Boolean = false) {
        currentBookId = id

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = !isRefresh && _state.value.book == null,
                isRefreshing = isRefresh,
                error = null,
                actionMessage = null
            )

            try {
                val currentUser = authSaugykla.getMe()
                val book = booksSaugykla.getBookDetails(id)

                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    book = book,
                    currentUser = currentUser
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko gauti knygos detaliu.")
                )
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing || _state.value.isLoading) return
        currentBookId?.let { loadBook(it, isRefresh = true) }
    }

    fun searchMembers(query: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isSearchingMembers = true,
                error = null
            )

            try {
                val members = booksSaugykla.searchMembers(query)

                _state.value = _state.value.copy(
                    isSearchingMembers = false,
                    members = members
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isSearchingMembers = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko rasti nariu.")
                )
            }
        }
    }

    fun clearMembers() {
        _state.value = _state.value.copy(members = emptyList())
    }

    fun borrowCopy(
        bookId: Int,
        copyId: Int,
        readerUserId: Int,
        dueAt: String? = null,
        noDueDate: Boolean = false
    ) {
        if (_state.value.isActionLoading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isActionLoading = true,
                actionMessage = null,
                error = null
            )

            try {
                val response = booksSaugykla.borrowBookCopy(
                    id = copyId,
                    userId = readerUserId,
                    dueAt = dueAt,
                    noDueDate = noDueDate
                )

                val updatedBook = booksSaugykla.getBookDetails(bookId)

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    book = updatedBook,
                    members = emptyList(),
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko išduoti kopijos.")
                )
            }
        }
    }

    fun returnCopy(bookId: Int, copyId: Int) {
        if (_state.value.isActionLoading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isActionLoading = true,
                actionMessage = null,
                error = null
            )

            try {
                val response = booksSaugykla.returnBookCopy(copyId)
                val updatedBook = booksSaugykla.getBookDetails(bookId)

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    book = updatedBook,
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko grąžinti kopijos.")
                )
            }
        }
    }

    fun reserveBook(
        bookId: Int,
        memberId: Int? = null,
        scope: String? = null,
        branchId: Int? = null,
        notes: String? = null
    ) {
        if (_state.value.isActionLoading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isActionLoading = true,
                actionMessage = null,
                error = null
            )

            try {
                val response = booksSaugykla.createReservation(
                    bookId = bookId,
                    userId = memberId,
                    scope = scope,
                    branchId = branchId,
                    notes = notes
                )
                val updatedBook = booksSaugykla.getBookDetails(bookId)

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    book = updatedBook,
                    members = emptyList(),
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko sukurti rezervacijos.")
                )
            }
        }
    }

    fun updateLifecycle(
        bookId: Int,
        copyId: Int,
        targetStatus: String,
        reasonNotes: String
    ) {
        if (_state.value.isActionLoading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isActionLoading = true,
                actionMessage = null,
                error = null
            )

            try {
                val response = booksSaugykla.updateBookCopyLifecycle(
                    copyId = copyId,
                    targetStatus = targetStatus,
                    reasonNotes = reasonNotes
                )
                val updatedBook = booksSaugykla.getBookDetails(bookId)

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    book = updatedBook,
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko pakeisti kopijos būsenos.")
                )
            }
        }
    }

    fun cancelReservation(bookId: Int, reservationId: Int) {
        if (_state.value.cancelReservationId != null) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                cancelReservationId = reservationId,
                actionMessage = null,
                error = null
            )

            try {
                val response = reservationsSaugykla.cancelReservation(reservationId)
                val updatedBook = booksSaugykla.getBookDetails(bookId)

                _state.value = _state.value.copy(
                    cancelReservationId = null,
                    book = updatedBook,
                    actionMessage = response.message
                )
            } catch (e: ReservationCancellationException) {
                val updatedBook = runCatching { booksSaugykla.getBookDetails(bookId) }.getOrNull()
                _state.value = _state.value.copy(
                    cancelReservationId = null,
                    book = updatedBook ?: _state.value.book,
                    error = e.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    cancelReservationId = null,
                    error = e.readDisplayableApiErrorMessage("Nepavyko atsaukti rezervacijos.")
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = null)
    }
}







