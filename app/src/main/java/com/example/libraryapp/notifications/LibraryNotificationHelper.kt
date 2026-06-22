package com.example.libraryapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.libraryapp.MainActivity
import com.example.libraryapp.R
import kotlin.math.absoluteValue

object LibraryNotificationHelper {
    const val CHANNEL_ID = "library_notifications"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Bibliotekos pranešimai",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Rezervacijų ir knygų termino pranešimai"
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showSystemNotification(
        context: Context,
        title: String,
        body: String,
        data: Map<String, String>
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                return
            }
        }

        createNotificationChannel(context)

        val notificationId = data["notification_id"].orEmpty()
        val deepLink = data["deep_link"]
            ?.takeIf { it.isNotBlank() }
            ?: notificationId.takeIf { it.isNotBlank() }?.let { "libraryapp://notification/$it" }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            deepLink?.let { setData(Uri.parse(it)) }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId.hashCode().absoluteValue,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Bibliotekos pranešimas" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(
            notificationId.ifBlank { "$title-$body" }.hashCode().absoluteValue,
            notification
        )
    }
}
