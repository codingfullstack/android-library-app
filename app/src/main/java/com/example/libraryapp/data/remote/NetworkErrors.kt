package com.example.libraryapp.data.remote

import org.json.JSONObject
import retrofit2.HttpException

fun Throwable.readApiErrorMessage(fallback: String): String {
    return when (this) {
        is HttpException -> readHttpErrorMessage(fallback)
        else -> message ?: fallback
    }
}

fun Throwable.readDisplayableApiErrorMessage(fallback: String): String? {
    if (isSessionExpiredError()) {
        return null
    }

    return readApiErrorMessage(fallback)
}

private fun HttpException.readHttpErrorMessage(fallback: String): String {
    return try {
        val body = response()?.errorBody()?.string()
        if (body.isNullOrBlank()) {
            fallback
        } else {
            JSONObject(body).optString("message", fallback)
        }
    } catch (_: Exception) {
        fallback
    }
}







