package com.example.libraryapp.notifications

import android.content.Context
import android.os.Build
import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.repository.DeviceTokenRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object FcmTokenRegistrar {
    fun syncCurrentToken(context: Context) {
        val appContext = context.applicationContext
        val tokenManager = TokenManager(appContext)

        if (!tokenManager.isLoggedIn()) {
            return
        }

        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                registerToken(appContext, token)
            }
    }

    fun registerToken(context: Context, token: String) {
        val appContext = context.applicationContext
        val tokenManager = TokenManager(appContext)

        if (!tokenManager.isLoggedIn() || token.isBlank()) {
            tokenManager.saveFcmToken(token)
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                DeviceTokenRepository(ApiClient.create(appContext)).store(
                    token = token,
                    deviceName = deviceName()
                )
            }.onSuccess {
                tokenManager.saveFcmToken(token)
            }
        }
    }

    fun deleteCurrentToken(context: Context) {
        val appContext = context.applicationContext
        val tokenManager = TokenManager(appContext)
        val token = tokenManager.getFcmToken()

        if (!tokenManager.isLoggedIn() || token.isNullOrBlank()) {
            tokenManager.clearFcmToken()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                DeviceTokenRepository(ApiClient.create(appContext)).delete(token)
            }
            tokenManager.clearFcmToken()
        }
    }

    private fun deviceName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()

        return listOf(manufacturer, model)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Android" }
    }
}
