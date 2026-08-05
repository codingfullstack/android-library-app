package com.example.libraryapp.util

import android.util.Log
import com.example.libraryapp.BuildConfig

object SessionDebug {
    fun log(message: String) {
        if (BuildConfig.DEBUG) {
            runCatching { Log.d("SessionDebug", message) }
        }
    }
}
