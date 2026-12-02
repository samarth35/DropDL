package com.samarth.dropdl.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.samarth.dropdl.DropDLApplication
import com.samarth.dropdl.MainActivity
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.data.MediaExporter
import com.samarth.dropdl.data.RecordStatus
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.DownloadOptions
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Foreground service executing yt-dlp downloads locally on-device and exporting
 * completed files into Android MediaStore.
 */
class DownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val jobId = intent.getStringExtra(EXTRA_JOB_ID)
                if (!jobId.isNullOrBlank()) {
                    serviceScope.launch {
                        runCatching { YoutubeDL.getInstance().destroyProcessById(jobId) }
                    }
                }
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val jobId = intent.getStringExtra(EXTRA_JOB_ID) ?: return START_NOT_STICKY
                @Suppress("DEPRECATION")
                val config = intent.getSerializableExtra(EXTRA_CONFIG) as? DownloadConfig
                    ?: return START_NOT_STICKY
                val initialTitle = intent.getStringExtra(EXTRA_TITLE)
                val initialThumb = intent.getStringExtra(EXTRA_THUMBNAIL)

                promoteToForeground(
                    title = initialTitle ?: "Downloading media",
                    detail = "Starting...",
                    progress = 0,
                    indeterminate = true
                )

                serviceScope.launch {
                    executeJob(jobId, config, initialTitle, initialThumb)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun executeJob(
        jobId: String,
        config: DownloadConfig,
        initialTitle: String?,
        initialThumb: String?
    ) {
        val app = application as DropDLApplication
        val repo = app.repository
        val jobDir = File(cacheDir, "jobs/$jobId")
        var resolvedTitle = initialTitle ?: "Downloaded media"
        var resolvedThumb = initialThumb
        var lastNotifyTime = 0L

        try {
            if (!jobDir.exists() && !jobDir.mkdirs()) {
                throw IllegalStateException("Could not create temporary download folder.")
            }

            if (initialTitle.isNullOrBlank()) {
                repo.updateProgress(jobId, statusText = "Reading link details...")
                val info = runCatching { YoutubeDL.getInstance().getInfo(config.url) }.getOrNull()
                if (info != null) {
                    resolvedTitle = info.title?.takeIf { it.isNotBlank() } ?: resolvedTitle
                    resolvedThumb = info.thumbnail?.takeIf { it.isNotBlank() } ?: resolvedThumb
                    repo.updateProgress(jobId, title = resolvedTitle, thumbnailUrl = resolvedThumb)
                }
            }

            if (repo.isCancelled(jobId)) {
                throw InterruptedException("Cancelled")
            }

            val request = YoutubeDLRequest(config.url)
            val outputTemplate = File(jobDir, "%(title).120B.%(ext)s").absolutePath
            DownloadOptions.applyToRequest(request, config, outputTemplate)

            repo.updateProgress(jobId, statusText = "Downloading...", progress = 0f)
            updateNotification(resolvedTitle, "Downloading...", 0, indeterminate = false)

            YoutubeDL.getInstance().execute(request, jobId) { progress, etaInSeconds, line ->
                if (repo.isCancelled(jobId)) return@execute
                val clamped = progress.coerceIn(0f, 100f)
                val statusText = when {
                    line.contains("[ExtractAudio]", ignoreCase = true) ||
                        line.contains("[Merger]", ignoreCase = true) ||
                        line.contains("[ffmpeg]", ignoreCase = true) -> "Finalizing file..."
                    clamped >= 99.5f -> "Processing..."
                    etaInSeconds > 0 -> "Downloading... (${etaInSeconds}s left)"
                    else -> "Downloading..."
                }
                repo.updateProgress(
                    jobId = jobId,
                    progress = clamped,
                    statusText = statusText,
                    etaSeconds = etaInSeconds
                )
                val now = System.currentTimeMillis()
                if (now - lastNotifyTime >= 600L) {
                    lastNotifyTime = now
                    updateNotification(
                        title = resolvedTitle,
                        detail = "$statusText ${clamped.roundToInt()}%",
                        progress = clamped.roundToInt(),
                        indeterminate = progress < 0f
                    )
                }
            }

            if (repo.isCancelled(jobId)) {
                throw InterruptedException("Cancelled")
            }

            repo.updateProgress(jobId, progress = 100f, statusText = "Saving to device...")
            updateNotification(resolvedTitle, "Saving to device...", 100, indeterminate = true)

            val mediaFile = MediaExporter.findPrimaryMediaFile(jobDir)
                ?: throw IllegalStateException("Download finished, but no media file was produced.")
            val exported = MediaExporter.exportMedia(applicationContext, mediaFile, config.mode)

            for (subFile in MediaExporter.findSubtitleFiles(jobDir)) {
                runCatching { MediaExporter.exportSubtitle(applicationContext, subFile) }
            }

            val record = DownloadRecord(
                id = jobId,
                url = config.url,
                title = resolvedTitle,
                thumbnailUrl = resolvedThumb,
                mode = config.mode,
                fileName = exported.fileName,
                contentUri = exported.uri.toString(),
                mimeType = exported.mimeType,
                status = RecordStatus.COMPLETE
            )
            repo.finishJob(record, "Saved: ${exported.fileName}")
            postCompletionNotification(resolvedTitle, "Saved to ${if (config.mode.name == "AUDIO") "Music/DropDL" else "Movies/DropDL"}")
        } catch (exc: Exception) {
            val isCancelled = repo.isCancelled(jobId) ||
                exc is InterruptedException ||
                exc is YoutubeDL.CanceledException
            val status = if (isCancelled) RecordStatus.CANCELLED else RecordStatus.ERROR
            val errorText = if (isCancelled) "Cancelled" else DownloadRepository.friendlyError(exc)
            val record = DownloadRecord(
                id = jobId,
                url = config.url,
                title = resolvedTitle,
                thumbnailUrl = resolvedThumb,
                mode = config.mode,
                fileName = null,
                contentUri = null,
                mimeType = null,
                status = status,
                error = errorText
            )
            repo.finishJob(
                record = record,
                bannerMessage = if (isCancelled) "Download cancelled." else errorText
            )
            if (!isCancelled) {
                postCompletionNotification(resolvedTitle, errorText)
            }
        } finally {
            runCatching { jobDir.deleteRecursively() }
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun promoteToForeground(
        title: String,
        detail: String,
        progress: Int,
        indeterminate: Boolean
    ) {
        val notification = buildNotification(title, detail, progress, indeterminate, ongoing = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(
        title: String,
        detail: String,
        progress: Int,
        indeterminate: Boolean
    ) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(
            NOTIFICATION_ID,
            buildNotification(title, detail, progress, indeterminate, ongoing = true)
        )
    }

    private fun postCompletionNotification(title: String, detail: String) {
        val manager = getSystemService(NotificationManager::class.java)
        val notification = buildNotification(title, detail, 100, indeterminate = false, ongoing = false)
        manager.notify(COMPLETION_NOTIFICATION_ID, notification)
    }

    private fun buildNotification(
        title: String,
        detail: String,
        progress: Int,
        indeterminate: Boolean,
        ongoing: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, DropDLApplication.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download.takeIf { ongoing } ?: android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)

        if (ongoing) {
            builder.setProgress(100, progress.coerceIn(0, 100), indeterminate)
        }
        return builder.build()
    }

    private fun stopForegroundCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.samarth.dropdl.action.START"
        const val ACTION_CANCEL = "com.samarth.dropdl.action.CANCEL"
        const val EXTRA_JOB_ID = "job_id"
        const val EXTRA_CONFIG = "config"
        const val EXTRA_TITLE = "title"
        const val EXTRA_THUMBNAIL = "thumbnail"
        private const val NOTIFICATION_ID = 1001
        private const val COMPLETION_NOTIFICATION_ID = 1002
    }
}
