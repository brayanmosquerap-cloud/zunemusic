package com.zune.player.playback

import android.app.Notification
import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.PlatformScheduler
import androidx.media3.exoplayer.scheduler.Scheduler
import com.zune.player.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Servicio en primer plano basado en Media3 DownloadService para almacenar pistas
 * remotas de YouTube Music en caché persistente y habilitar reproducción 100% offline.
 */
@UnstableApi
@AndroidEntryPoint
class ZuneDownloadService : DownloadService(
    FOREGROUND_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    DOWNLOAD_CHANNEL_ID,
    R.string.download_channel_name,
    R.string.download_channel_description
) {

    companion object {
        const val DOWNLOAD_CHANNEL_ID = "zune_downloads_channel"
        private const val FOREGROUND_NOTIFICATION_ID = 1002
        private const val JOB_ID = 2001

        /**
         * Encola una pista remota ya resuelta para descarga offline en segundo plano.
         */
        fun enqueueDownload(
            context: Context,
            trackId: String,
            streamUrl: String,
            title: String
        ) {
            val request = DownloadRequest.Builder(trackId, Uri.parse(streamUrl))
                .setData(title.toByteArray(Charsets.UTF_8))
                .build()

            sendAddDownload(
                context,
                ZuneDownloadService::class.java,
                request,
                /* foreground = */ false
            )
        }

        fun removeDownload(context: Context, trackId: String) {
            sendRemoveDownload(
                context,
                ZuneDownloadService::class.java,
                trackId,
                /* foreground = */ false
            )
        }
    }

    @Inject lateinit var injectedDownloadManager: DownloadManager

    private lateinit var notificationHelper: DownloadNotificationHelper

    override fun onCreate() {
        super.onCreate()
        notificationHelper = DownloadNotificationHelper(this, DOWNLOAD_CHANNEL_ID)
    }

    override fun getDownloadManager(): DownloadManager = injectedDownloadManager

    override fun getScheduler(): Scheduler = PlatformScheduler(this, JOB_ID)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val activeTitle = downloads
            .firstOrNull { it.state == Download.STATE_DOWNLOADING }
            ?.request?.data
            ?.toString(Charsets.UTF_8)
            ?.takeIf { it.isNotBlank() }

        return notificationHelper.buildProgressNotification(
            this,
            R.drawable.ic_zune_notification,
            /* contentIntent = */ null,
            activeTitle ?: "Descargando pistas para modo offline",
            downloads,
            notMetRequirements
        )
    }
}
