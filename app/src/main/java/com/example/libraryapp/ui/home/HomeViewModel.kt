package com.example.libraryapp.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.data.remote.dto.DashboardSummaryDto
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.repository.AuthSaugykla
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
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val user: UserDto? = null,
    val books: List<BookDto> = emptyList(),
    val loans: List<ActiveLoanListItemDto> = emptyList(),
    val dashboardSummary: DashboardSummaryDto? = null,
    val error: String? = null,
    val isLoggingOut: Boolean = false,
    val logoutSuccess: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application)
    private val api = ApiClient.create(application)
    private val authSaugykla = AuthSaugykla(api)
    private val booksSaugykla = BooksSaugykla(api)
    private val loansSaugykla = LoansSaugykla(api)
    private val notificationsSaugykla = NotificationsSaugykla(api)

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()
    val unreadCount: StateFlow<Int> = notificationsSaugykla.unreadCount

    init {
        loadDashboard()
    }

    fun loadDashboard(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = !isRefresh,
                isRefreshing = isRefresh,
                error = null
            )

            try {
                supervisorScope {
                    val userDeferred = async { authSaugykla.getMe() }
                    val dashboardDeferred = async { api.getDashboardSummary().summary }
                    val booksDeferred = async { booksSaugykla.getBooks() }
                    val loansDeferred = async { loansSaugykla.getActiveLoans() }
                    val unreadCountDeferred = async { notificationsSaugykla.refreshUnreadCount() }

                    _state.value = _state.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        user = userDeferred.await(),
                        dashboardSummary = dashboardDeferred.await(),
                        books = booksDeferred.await(),
                        loans = loansDeferred.await(),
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
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadDashboard(isRefresh = true)
    }

    fun logout() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoggingOut = true
            )

            try {
                authSaugykla.logout()
            } catch (_: Exception) {
                // Net jei serverio logout nepavyko, lokaliai vis tiek isloginsim.
            } finally {
                tokenManager.clearToken()

                _state.value = _state.value.copy(
                    isLoggingOut = false,
                    logoutSuccess = true
                )
            }
        }
    }
}








