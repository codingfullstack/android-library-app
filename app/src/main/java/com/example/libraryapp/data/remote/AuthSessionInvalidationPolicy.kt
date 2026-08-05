package com.example.libraryapp.data.remote

import com.example.libraryapp.util.SessionDebug
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun shouldInvalidateAuthenticatedSession(
    requestHadBearerToken: Boolean,
    responseStatusCode: Int,
    encodedPath: String,
    errorCode: String? = null
): Boolean {
    if (!requestHadBearerToken || isAuthenticationCreationPath(encodedPath)) {
        return false
    }

    return isSessionExpiredStatus(responseStatusCode) ||
        (responseStatusCode == 403 && errorCode == SESSION_INVALID_ACCOUNT_INACTIVE)
}

fun isAuthenticationCreationPath(encodedPath: String): Boolean {
    return encodedPath.endsWith("/auth/login") ||
        encodedPath.endsWith("/auth/register")
}

const val SESSION_INVALID_ACCOUNT_INACTIVE = "account_inactive"

data class SessionInvalidationRequest(
    val generation: Long,
    val encodedPath: String,
    val reason: String
)

object SessionExpiredSignal {
    private const val NO_INVALIDATED_GENERATION = -1L

    private val activeGeneration = AtomicLong(0L)
    private val invalidatedGeneration = AtomicLong(NO_INVALIDATED_GENERATION)
    private val _invalidation = MutableStateFlow<SessionInvalidationRequest?>(null)
    private val _isExpired = MutableStateFlow(false)

    val invalidation: StateFlow<SessionInvalidationRequest?> = _invalidation.asStateFlow()
    val isExpired: StateFlow<Boolean> = _isExpired.asStateFlow()

    fun activateGeneration(generation: Long) {
        activeGeneration.set(generation)
        invalidatedGeneration.set(NO_INVALIDATED_GENERATION)
        _invalidation.value = null
        _isExpired.value = false
        SessionDebug.log("Session generation activated: generation=$generation")
    }

    fun requestInvalidation(generation: Long, encodedPath: String, reason: String): Boolean {
        SessionDebug.log("Invalidation requested: generation=$generation, request=$encodedPath")

        val currentActiveGeneration = activeGeneration.get()
        if (generation <= 0L || generation != currentActiveGeneration) {
            SessionDebug.log(
                "Stale invalidation ignored: generation=$generation, activeGeneration=$currentActiveGeneration"
            )
            return false
        }

        val didStart = invalidatedGeneration.compareAndSet(NO_INVALIDATED_GENERATION, generation)
        if (didStart) {
            _invalidation.value = SessionInvalidationRequest(generation, encodedPath, reason)
            _isExpired.value = true
        } else {
            SessionDebug.log("Duplicate invalidation ignored: generation=$generation")
        }
        return didStart
    }

    fun completeInvalidation(generation: Long) {
        activeGeneration.compareAndSet(generation, 0L)
        _invalidation.value = null
    }

    fun reset() {
        activateGeneration(activeGeneration.get())
    }
}
