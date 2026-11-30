package com.eduardomzm.android_firebase

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

/**
 * Clase Application: se ejecuta una sola vez al iniciar la app.
 * Aquí se crea el canal de notificaciones que usa Firebase Cloud Messaging.
 */
class AndroidFirebaseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                getString(R.string.default_notification_channel_id),
                "Notificaciones push",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Mensajes enviados desde Firebase Cloud Messaging" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
