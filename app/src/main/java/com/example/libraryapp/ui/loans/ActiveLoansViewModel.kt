package com.example.libraryapp.ui.loans

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import com.example.libraryapp.data.repository.LoanListFilters
import com.example.libraryapp.data.repository.LoansSaugykla
import com.example.libraryapp.data.repository.NotificationsSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveLoansState(
    val pagination: PaginationState<ActiveLoanListItemDto, LoanListFilters> = PaginationState(filters = LoanListFilters(), isLoading = true),
    val isActionLoading: Boolean = false,
    val error: String? = null,
    val actionMessage: String? = null
) {
    val loans: List<ActiveLoanListItemDto>
        get() = pagination.items

    val isLoading: Boolean
        get() = pagination.isLoading

    val isRefreshing: Boolean
        get() = pagination.isRefreshing
}

class ActiveLoansViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LoansSaugykla(ApiClient.create(application))
    private val notificationsSaugykla = NotificationsSaugykla(ApiClient.create(application))

    private val _state = MutableStateFlow(ActiveLoansState())
    val state: StateFlow<ActiveLoansState> = _state.asStateFlow()
    val unreadCount: StateFlow<Int> = notificationsSaugykla.unreadCount

    init {
        viewModelScope.launch {
            repository.pagedLoans.collect { pagination ->
                _state.update { current -> current.copy(pagination = pagination, error = pagination.error) }
            }
        }
        loadLoans()
    }

    fun loadLoans(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(error = null, actionMessage = null) }

            try {
                if (isRefresh) {
                    repository.refresh()
                } else {
                    repository.loadFirstPage()
                }
                notificationsSaugykla.refreshUnreadCount()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.readDisplayableApiErrorMessage("Nepavyko gauti aktyviu isduotu knygu.")) }
            }
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            repository.loadNextPage()
        }
    }

    fun retry() {
        viewModelScope.launch {
            repository.retry()
        }
    }

    fun updateFilters(
        search: String = _state.value.pagination.filters.search,
        viewFilter: String = _state.value.pagination.filters.viewFilter,
        status: String? = _state.value.pagination.filters.status,
        sort: String? = _state.value.pagination.filters.sort
    ) {
        viewModelScope.launch {
            repository.updateFilters(
                _state.value.pagination.filters.copy(
                    search = search,
                    viewFilter = viewFilter,
                    status = status,
                    sort = sort
                )
            )
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadLoans(isRefresh = true)
    }

    fun returnLoan(bookCopyId: Int) {
        if (_state.value.isActionLoading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isActionLoading = true,
                error = null,
                actionMessage = null
            )

            try {
                val response = repository.returnBookCopy(bookCopyId)
                repository.refresh()

                _state.value = _state.value.copy(
                    isActionLoading = false,
                    actionMessage = response.message
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isActionLoading = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko grazinti kopijos.")
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(actionMessage = null)
    }
}
