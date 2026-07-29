package com.example.libraryapp.data.remote

import okhttp3.logging.HttpLoggingInterceptor

object HttpLoggingPolicy {
    private val sensitivePathFragments = listOf(
        "/auth/login",
        "/auth/logout",
        "/auth/me",
        "/auth/device-token",
        "/auth/reservations",
        "/auth/loans",
        "/auth/notifications"
    )

    val redactedHeaders = listOf(
        "Authorization",
        "Cookie",
        "Set-Cookie",
        "X-XSRF-TOKEN"
    )

    fun level(isDebugBuild: Boolean): HttpLoggingInterceptor.Level {
        return if (isDebugBuild) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    fun allowsBodyLogging(isDebugBuild: Boolean, encodedPath: String): Boolean {
        if (!isDebugBuild) return false
        if (sensitivePathFragments.any { encodedPath.contains(it, ignoreCase = true) }) return false
        return level(isDebugBuild) == HttpLoggingInterceptor.Level.BODY
    }
}
