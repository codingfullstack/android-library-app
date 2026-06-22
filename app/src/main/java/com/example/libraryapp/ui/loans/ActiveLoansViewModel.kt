package com.example.libraryapp.ui.loans

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.LoansSaugykla
import com.example.libraryapp.data.repository.NotificationsSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveLoansState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isActionLoading: Boolean = false,
    val loans: List<ActiveLoanListItemDto> = emptyList(),
    val error: String? = null,
    val actionMessage: String? = null
)

class ActiveLoansViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LoansSaugykla(ApiClient.create(application))
    private val notificationsSaugykla = NotificationsSaugykla(ApiClient.create(application))

    private val _state = MutableStateFlow(ActiveLoansState())
    val state: StateFlow<ActiveLoansState> = _state.asStateFlow()
    val unreadCount: StateFlow<Int> = notificationsSaugykla.unreadCount

    init {
        loadLoans()
    }

    fun loadLoans(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = !isRefresh,
                isRefreshing = isRefresh,
                error = null,
                actionMessage = null
            )

            try {
                val loans = repository.getActiveLoans()
                notificationsSaugykla.refreshUnreadCount()
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    loans = loans
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readApiErrorMessage("Nepavyko gauti aktyvių išduotų knygų.")
                )
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadLoans(isRefresh = true)
    }

    fun returnLoan(bookCopyId: Int) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isActionLoading = true,
                error = null,
                actionMessage = null
            )

            try {
                val response = repository.returnBookCopy(bookCopyId)
                val updated = repository.getActiveLoans()

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    loans = updated,
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    error = e.readApiErrorMessage("Nepavyko grąžinti kopijos.")
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = null)
    }
}







