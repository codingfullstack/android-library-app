package com.example.libraryapp.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.data.remote.dto.DashboardSummaryDto
import com.example.libraryapp.data.repository.BooksSaugykla
import com.example.libraryapp.data.repository.LoansSaugykla
import com.example.libraryapp.data.repository.NotificationsSaugykla
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

data class HomeState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val books: List<BookDto> = emptyList(),
    val loans: List<ActiveLoanListItemDto> = emptyList(),
    val dashboardSummary: DashboardSummaryDto? = null,
    val error: String? = null,
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val api = ApiClient.create(application)
    private val booksSaugykla = BooksSaugykla(api)
    private val loansSaugykla = LoansSaugykla(api)
    private val notificationsSaugykla = NotificationsSaugykla(api)

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()
    val unreadCount: StateFlow<Int> = notificationsSaugykla.unreadCount
    private var isDashboardRequestRunning = false

    init {
        loadDashboard()
    }

    fun loadDashboard(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isDashboardRequestRunning) return@launch

            isDashboardRequestRunning = true
            val current = _state.value
            _state.value = current.copy(
                isLoading = !isRefresh && current.dashboardSummary == null,
                isRefreshing = isRefresh,
                error = null
            )

            try {
                supervisorScope {
                    val dashboardDeferred = async { api.getDashboardSummary().summary }
                    val booksDeferred = async { booksSaugykla.getBooks() }
                    val loansDeferred = async { loansSaugykla.getActiveLoans() }
                    val unreadCountDeferred = async { notificationsSaugykla.refreshUnreadCount() }

                    _state.value = _state.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        dashboardSummary = dashboardDeferred.await(),
                        books = booksDeferred.await().data,
                        loans = loansDeferred.await().data,
                        error = null
                    )
                    unreadCountDeferred.await()
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readApiErrorMessage("Nepavyko gauti pagrindinio puslapio duomenu.")
                )
            } finally {
                isDashboardRequestRunning = false
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing || _state.value.isLoading) return
        loadDashboard(isRefresh = true)
    }
}








