package com.zune.player

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.zune.player.playback.ZuneDownloadService
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ZuneApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val downloadChannel = NotificationChannel(
                ZuneDownloadService.DOWNLOAD_CHANNEL_ID,
                "Descargas offline",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progreso de descargas y caché de pistas para reproducción sin conexión"
                setShowBadge(false)
            }

            manager.createNotificationChannel(downloadChannel)
        }
    }
}
