package com.example.libraryapp.ui.common

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.SessionExpiredException
import com.example.libraryapp.data.remote.SessionExpiredSignal
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.remote.isSessionExpiredError
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.AuthSaugykla
import com.example.libraryapp.data.repository.NotificationsSaugykla
import com.example.libraryapp.notifications.FcmTokenRegistrar
import com.example.libraryapp.util.SafeLog
import com.example.libraryapp.util.SessionDebug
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
    private var sessionGeneration = 0L
    private var handledInvalidationGeneration = -1L

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        SessionExpiredSignal.activateGeneration(tokenManager.currentSessionGeneration())
        viewModelScope.launch {
            SessionExpiredSignal.invalidation.collect { request ->
                if (request != null) {
                    expireLocalSession(request.generation)
                }
            }
        }
    }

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
            val requestGeneration = sessionGeneration

            runCatching { repository.getMe() }
                .onSuccess { user ->
                    if (requestGeneration != sessionGeneration || SessionExpiredSignal.isExpired.value) {
                        return@onSuccess
                    }

                    SafeLog.debug("AUTH", "Session user loaded")
                    FcmTokenRegistrar.syncCurrentToken(getApplication())
                    _state.value = SessionState(user = user, isLoading = false)
                }
                .onFailure { throwable ->
                    if (requestGeneration != sessionGeneration && !throwable.isSessionExpiredError()) {
                        return@onFailure
                    }

                    val isAuthExpired = throwable.isSessionExpiredError()
                    if (isAuthExpired) {
                        val expiredGeneration = (throwable as? SessionExpiredException)?.generation
                            ?: tokenManager.currentSessionGeneration()
                        expireLocalSession(expiredGeneration)
                        return@onFailure
                    }

                    val message = when (throwable) {
                        is IOException -> "Nepavyko patikrinti sesijos. Patikrinkite interneto ryšį."
                        else -> throwable.readApiErrorMessage("Nepavyko patikrinti sesijos.")
                    }

                    SafeLog.debug("AUTH", "Session load failed", throwable)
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
        sessionGeneration += 1
        handledInvalidationGeneration = -1L
        SessionExpiredSignal.activateGeneration(tokenManager.currentSessionGeneration())
        hasRequestedSession = false
        _state.value = SessionState(isLoading = true)
    }

    fun prepareForLoginSuccess(user: UserDto) {
        sessionGeneration += 1
        handledInvalidationGeneration = -1L
        SessionExpiredSignal.activateGeneration(tokenManager.currentSessionGeneration())
        hasRequestedSession = true
        _state.value = SessionState(user = user, isLoading = false)
    }

    private fun expireLocalSession(generation: Long) {
        val currentGeneration = tokenManager.currentSessionGeneration()
        if (generation != currentGeneration) {
            SessionDebug.log(
                "Stale session cleanup ignored: generation=$generation, currentGeneration=$currentGeneration"
            )
            return
        }

        if (handledInvalidationGeneration == generation) {
            SessionDebug.log("Duplicate session cleanup ignored: generation=$generation")
            return
        }

        SessionDebug.log("Invalidation started: generation=$generation")
        handledInvalidationGeneration = generation
        sessionGeneration += 1
        tokenManager.clearTokenForGeneration(generation)
        SessionExpiredSignal.completeInvalidation(generation)
        NotificationsSaugykla.setUnreadCount(0)
        hasRequestedSession = false
        isSessionRequestRunning = false
        _state.value = SessionState(user = null, isLoading = false, authExpired = true)
        SessionDebug.log("Session state changed: Unauthenticated")
    }

    fun clearLocalSession() {
        viewModelScope.launch {
            expireLocalSession(tokenManager.currentSessionGeneration())
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            FcmTokenRegistrar.deleteCurrentToken(getApplication())
            runCatching { repository.logout() }
            sessionGeneration += 1
            tokenManager.clearTokenForGeneration(tokenManager.currentSessionGeneration())
            SessionExpiredSignal.activateGeneration(0L)
            NotificationsSaugykla.setUnreadCount(0)
            hasRequestedSession = false
            _state.value = SessionState(user = null, isLoading = false)
            onDone()
        }
    }
}







