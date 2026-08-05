package com.example.libraryapp.ui.member

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.MemberDashboardDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import com.example.libraryapp.data.repository.AuthSaugykla
import com.example.libraryapp.data.repository.NotificationsSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MemberHomeState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val user: UserDto? = null,
    val dashboard: MemberDashboardDto? = null,
    val error: String? = null
)

class MemberHomeViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.create(application)
    private val authSaugykla = AuthSaugykla(api)
    private val notificationsSaugykla = NotificationsSaugykla(api)

    private val _state = MutableStateFlow(MemberHomeState())
    val state: StateFlow<MemberHomeState> = _state.asStateFlow()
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
                isLoading = !isRefresh && current.dashboard == null,
                isRefreshing = isRefresh,
                error = null
            )

            try {
                val user = authSaugykla.getMe()
                val dashboard = api.getMemberDashboard()
                NotificationsSaugykla.setUnreadCount(dashboard.unread_notifications_count)

                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    user = user,
                    dashboard = dashboard,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readDisplayableApiErrorMessage("Nepavyko gauti nario duomenu.")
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

internal fun MemberDashboardDto.recentLoans(limit: Int = 3): List<ActiveLoanListItemDto> =
    active_loans.take(limit)

internal fun MemberDashboardDto.recentReservations(limit: Int = 3): List<ReservationDto> =
    active_reservations.take(limit)








