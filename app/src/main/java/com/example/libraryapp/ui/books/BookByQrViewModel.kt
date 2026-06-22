package com.example.libraryapp.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.BookCopyDto
import com.example.libraryapp.data.remote.dto.BorrowRequest
import com.example.libraryapp.data.remote.dto.LifecycleRequest
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.readApiErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class BookByQrUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val data: BookCopyDto? = null,
    val error: String? = null,
    val members: List<MemberDto> = emptyList(),
    val isSearchingMembers: Boolean = false,
    val isActionLoading: Boolean = false,
    val actionMessage: String? = null
)

class BookByQrViewModel(
    private val apiService: ApiService
) : ViewModel() {

    private val _state = MutableStateFlow(BookByQrUiState())
    val state = _state.asStateFlow()

    private var lastQrCode: String? = null

    fun loadByQr(qrCode: String, isRefresh: Boolean = false) {
        if (qrCode.isBlank()) {
            _state.value = _state.value.copy(error = "Tuščias QR kodas")
            return
        }

        lastQrCode = qrCode

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = !isRefresh,
                isRefreshing = isRefresh,
                error = null
            )

            try {
                val response = apiService.getBookCopyByQr(qrCode)

                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    data = response,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readBookQrErrorMessage()
                )
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        lastQrCode?.let { loadByQr(it, isRefresh = true) }
    }

    fun searchMembers(query: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSearchingMembers = true)

            try {
                val members = apiService.searchMembers(query)
                _state.value = _state.value.copy(
                    members = members,
                    isSearchingMembers = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isSearchingMembers = false,
                    actionMessage = e.readApiErrorMessage("Nepavyko rasti nariu")
                )
            }
        }
    }

    fun clearMembers() {
        _state.value = _state.value.copy(
            members = emptyList(),
            isSearchingMembers = false
        )
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = null)
    }

    fun borrowCopyByQr(
        copyId: Int,
        readerUserId: Int,
        dueAt: String?,
        noDueDate: Boolean
    ) {
        borrowCopyByQr(
            copyId = copyId,
            readerUserId = readerUserId,
            dueAt = dueAt,
            noDueDate = noDueDate,
            overrideReservation = false,
            overrideReason = null
        )
    }

    fun borrowCopyByQr(
        copyId: Int,
        readerUserId: Int,
        dueAt: String?,
        noDueDate: Boolean,
        overrideReservation: Boolean,
        overrideReason: String?
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isActionLoading = true)

            try {
                val response = apiService.borrowBookCopy(
                    id = copyId,
                    request = BorrowRequest(
                        user_id = readerUserId,
                        due_at = dueAt,
                        no_due_date = noDueDate,
                        override_reservation = overrideReservation,
                        override_reason = overrideReason
                    )
                )

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    actionMessage = response.message ?: "Knyga sėkmingai išduota",
                    members = emptyList(),
                    isSearchingMembers = false
                )

                lastQrCode?.let { loadByQr(it) }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    actionMessage = e.readApiErrorMessage("Nepavyko išduoti knygos")
                )
            }
        }
    }

    fun updateLifecycle(copyId: Int, targetStatus: String, reasonNotes: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isActionLoading = true)

            try {
                val response = apiService.updateBookCopyLifecycle(
                    id = copyId,
                    request = LifecycleRequest(
                        target_status = targetStatus,
                        reason_notes = reasonNotes
                    )
                )

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    data = response.book_copy ?: _state.value.data,
                    actionMessage = response.message
                )

                lastQrCode?.let { loadByQr(it) }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    actionMessage = e.readApiErrorMessage("Nepavyko pakeisti kopijos būsenos")
                )
            }
        }
    }

    fun returnCopyByQr(copyId: Int) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isActionLoading = true)

            try {
                val response = apiService.returnBookCopy(copyId)

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    actionMessage = response.message ?: "Knyga sėkmingai grąžinta"
                )

                lastQrCode?.let { loadByQr(it) }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    actionMessage = e.readApiErrorMessage("Nepavyko grąžinti knygos")
                )
            }
        }
    }

    companion object {
        fun factory(apiService: ApiService): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BookByQrViewModel(apiService) as T
                }
            }
        }
    }
}

private fun Throwable.readBookQrErrorMessage(): String {
    if (this is HttpException && code() == 422) {
        return readApiErrorMessage("Nuskenuotas QR kodas neatitinka sistemos, prašome bandyti dar kartą.")
    }

    if (this is HttpException && code() == 404) {
        return "Knygos kopija pagal šį QR kodą nerasta."
    }

    return readApiErrorMessage("Nepavyko nuskaityti QR kodo.")
}





