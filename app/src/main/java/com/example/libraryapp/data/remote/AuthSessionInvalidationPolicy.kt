package com.example.libraryapp.data.remote

import java.util.concurrent.atomic.AtomicBoolean

fun shouldClearStoredSessionToken(
    requestHadBearerToken: Boolean,
    responseStatusCode: Int,
    encodedPath: String
): Boolean {
    return requestHadBearerToken &&
        isSessionExpiredStatus(responseStatusCode) &&
        !isAuthenticationCreationPath(encodedPath)
}

fun isAuthenticationCreationPath(encodedPath: String): Boolean {
    return encodedPath.endsWith("/auth/login") ||
        encodedPath.endsWith("/auth/register")
}

object SessionExpiredSignal {
    private val published = AtomicBoolean(false)

    fun publishOnce(): Boolean {
        return published.compareAndSet(false, true)
    }

    fun reset() {
        published.set(false)
    }
}
