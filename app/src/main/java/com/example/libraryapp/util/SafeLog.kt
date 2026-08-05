package com.example.libraryapp.util

import android.util.Log
import com.example.libraryapp.BuildConfig

object SafeLog {
    fun debug(tag: String, message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return

        if (throwable == null) {
            Log.d(tag, message)
        } else {
            Log.d(tag, message, throwable)
        }
    }
}
