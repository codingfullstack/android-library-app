package com.example.libraryapp.notifications

import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.repository.NotificationsSaugykla
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LibraryFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmTokenRegistrar.registerToken(this, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Bibliotekos pranešimas"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["message"]
            ?: ""

        LibraryNotificationHelper.showSystemNotification(
            context = this,
            title = title,
            body = body,
            data = message.data
        )

        if (TokenManager(this).isLoggedIn()) {
            NotificationsSaugykla.incrementUnreadCount()
            serviceScope.launch {
                runCatching {
                    NotificationsSaugykla(ApiClient.create(this@LibraryFirebaseMessagingService))
                        .refreshUnreadCount()
                }
            }
        }
    }
}
