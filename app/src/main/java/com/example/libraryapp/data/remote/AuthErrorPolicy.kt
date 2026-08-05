package com.example.libraryapp.data.remote

import java.io.IOException
import retrofit2.HttpException

class SessionExpiredException(val generation: Long? = null) : IOException()

fun isSessionExpiredStatus(statusCode: Int): Boolean {
    return statusCode == 401
}

fun isAccessDeniedStatus(statusCode: Int): Boolean {
    return statusCode == 403
}

fun Throwable.isSessionExpiredError(): Boolean {
    return this is SessionExpiredException ||
        (this is HttpException && isSessionExpiredStatus(code()))
}
