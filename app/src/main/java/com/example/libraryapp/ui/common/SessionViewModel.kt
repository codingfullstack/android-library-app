package com.example.libraryapp.ui.common

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.remote.isSessionExpiredError
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.AuthSaugykla
import com.example.libraryapp.notifications.FcmTokenRegistrar
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SessionState(
    val user: UserDto? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val authExpired: Boolean = false
)

class SessionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthSaugykla(ApiClient.create(application))
    private val tokenManager = TokenManager(application)
    private var hasRequestedSession = false
    private var isSessionRequestRunning = false

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun loadIfNeeded() {
        val current = _state.value
        if (current.user != null || hasRequestedSession || isSessionRequestRunning) {
            return
        }

        loadSession()
    }

    fun refresh() {
        loadSession(force = true)
    }

    private fun loadSession(force: Boolean = false) {
        viewModelScope.launch {
            if (isSessionRequestRunning) return@launch
            if (!force && hasRequestedSession && _state.value.user != null) return@launch

            hasRequestedSession = true
            isSessionRequestRunning = true

            if (!tokenManager.isLoggedIn()) {
                _state.value = SessionState(isLoading = false, authExpired = true)
                isSessionRequestRunning = false
                return@launch
            }

            _state.value = _state.value.copy(
                isLoading = true,
                error = null,
                authExpired = false
            )

            runCatching { repository.getMe() }
                .onSuccess { user ->
                    Log.d("AUTH", "SESSION USER LOADED = ${user.email}, role=${user.role}")
                    FcmTokenRegistrar.syncCurrentToken(getApplication())
                    _state.value = SessionState(user = user, isLoading = false)
                }
                .onFailure { throwable ->
                    val isAuthExpired = throwable.isSessionExpiredError()
                    val message = when (throwable) {
                        is IOException -> "Nepavyko patikrinti sesijos. Patikrinkite interneto ryšį."
                        else -> throwable.readApiErrorMessage("Nepavyko patikrinti sesijos.")
                    }

                    Log.d("AUTH", "SESSION LOAD FAILED = $message", throwable)
                    _state.value = SessionState(
                        user = null,
                        isLoading = false,
                        error = message,
                        authExpired = isAuthExpired
                    )
                }

            isSessionRequestRunning = false
        }
    }

    fun prepareForLoginSuccess() {
        hasRequestedSession = false
        _state.value = SessionState(isLoading = true)
    }

    fun prepareForLoginSuccess(user: UserDto) {
        hasRequestedSession = true
        _state.value = SessionState(user = user, isLoading = false)
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            FcmTokenRegistrar.deleteCurrentToken(getApplication())
            runCatching { repository.logout() }
            tokenManager.clearToken()
            hasRequestedSession = false
            _state.value = SessionState(user = null, isLoading = false)
            onDone()
        }
    }
}







