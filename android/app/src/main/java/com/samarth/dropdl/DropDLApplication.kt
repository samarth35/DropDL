package com.samarth.dropdl

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.samarth.dropdl.data.AppearancePrefsStore
import com.samarth.dropdl.service.DownloadRepository
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException

/**
 * Initializes the on-device yt-dlp and FFmpeg binaries, checks for app and yt-dlp updates,
 * and exposes the shared repository and appearance preferences store.
 */
class DropDLApplication : Application() {
    lateinit var repository: DownloadRepository
        private set

    lateinit var appearanceStore: AppearancePrefsStore
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        appearanceStore = AppearancePrefsStore(this)
        repository = DownloadRepository(this)
        initMediaEngine()
        repository.checkForAppUpdate(silent = true)
    }

    private fun initMediaEngine() {
        try {
            YoutubeDL.getInstance().init(this)
            FFmpeg.getInstance().init(this)
            val version = runCatching { YoutubeDL.getInstance().version(this) }.getOrNull()
            repository.setEngineState(ready = true, version = version, error = null)
            repository.autoUpdateEngineIfDue()
        } catch (exc: YoutubeDLException) {
            repository.setEngineState(
                ready = false,
                version = null,
                error = exc.message ?: "Failed to initialize on-device download engine."
            )
        } catch (exc: Exception) {
            repository.setEngineState(
                ready = false,
                version = null,
                error = exc.message ?: "Unexpected error starting download engine."
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DropDL Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows download progress and saved media notifications."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "dropdl_downloads"
    }
}
