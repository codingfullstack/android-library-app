package com.example.libraryapp.data.remote

import retrofit2.HttpException

fun isSessionExpiredStatus(statusCode: Int): Boolean {
    return statusCode == 401
}

fun isAccessDeniedStatus(statusCode: Int): Boolean {
    return statusCode == 403
}

fun Throwable.isSessionExpiredError(): Boolean {
    return this is HttpException && isSessionExpiredStatus(code())
}
