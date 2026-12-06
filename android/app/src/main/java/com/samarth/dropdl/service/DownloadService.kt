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
import com.samarth.dropdl.data.MediaCategory
import com.samarth.dropdl.data.MediaExporter
import com.samarth.dropdl.data.RecordStatus
import com.samarth.dropdl.ffmpeg.FfmpegCommandBuilder
import com.samarth.dropdl.ffmpeg.FfmpegRunner
import com.samarth.dropdl.util.DirectMediaFetcher
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.DownloadMode
import com.samarth.dropdl.util.DownloadOptions
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Foreground service executing yt-dlp downloads (single, playlist, or GIF) locally on-device
 * and exporting completed files into Android MediaStore.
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
                        runCatching { FfmpegRunner.cancel(jobId) }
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
        var resolvedTitle = initialTitle ?: if (config.downloadPlaylist) "Playlist download" else "Downloaded media"
        var resolvedThumb = initialThumb
        var lastNotifyTime = 0L

        try {
            if (!jobDir.exists() && !jobDir.mkdirs()) {
                throw IllegalStateException("Could not create temporary download folder.")
            }

            val normalizedUrl = DirectMediaFetcher.normalizeSocialUrl(config.url)

            if (initialTitle.isNullOrBlank() && !config.downloadPlaylist) {
                repo.updateProgress(jobId, statusText = "Reading link details...")
                val xInfo = DirectMediaFetcher.fetchXMediaInfo(config.url)
                if (xInfo != null) {
                    resolvedTitle = xInfo.title
                    resolvedThumb = xInfo.thumbnailUrl ?: resolvedThumb
                    repo.updateProgress(jobId, title = resolvedTitle, thumbnailUrl = resolvedThumb)
                } else {
                    val info = runCatching { YoutubeDL.getInstance().getInfo(normalizedUrl) }.getOrNull()
                    if (info != null) {
                        resolvedTitle = info.title?.takeIf { it.isNotBlank() } ?: resolvedTitle
                        resolvedThumb = info.thumbnail?.takeIf { it.isNotBlank() } ?: resolvedThumb
                        repo.updateProgress(jobId, title = resolvedTitle, thumbnailUrl = resolvedThumb)
                    }
                }
            }

            if (repo.isCancelled(jobId)) throw InterruptedException("Cancelled")

            var directUsed = false
            if (config.mode == DownloadMode.GIF && DirectMediaFetcher.isLikelyDirectOrGifHost(config.url)) {
                repo.updateProgress(jobId, statusText = "Fetching GIF source...", progress = 25f)
                updateNotification(resolvedTitle, "Fetching GIF source...", 25, indeterminate = true)
                val direct = DirectMediaFetcher.fetchDirectMedia(config.url, jobDir)
                if (direct != null) {
                    directUsed = true
                    if (initialTitle.isNullOrBlank()) resolvedTitle = direct.title
                    if (direct.thumbnailUrl != null) resolvedThumb = direct.thumbnailUrl
                    repo.updateProgress(jobId, title = resolvedTitle, thumbnailUrl = resolvedThumb, progress = 68f)
                }
            }

            if (!directUsed) {
                val request = YoutubeDLRequest(normalizedUrl)
                val templateName = if (config.downloadPlaylist) {
                    "%(playlist_index|0)02d_%(title).100B.%(ext)s"
                } else {
                    "%(title).120B.%(ext)s"
                }
                val outputTemplate = File(jobDir, templateName).absolutePath
                DownloadOptions.applyToRequest(request, config, outputTemplate)

                repo.updateProgress(jobId, statusText = "Downloading...", progress = 0f)
                updateNotification(resolvedTitle, "Downloading...", 0, indeterminate = false)

                try {
                    YoutubeDL.getInstance().execute(request, jobId) { progress, etaInSeconds, line ->
                        if (repo.isCancelled(jobId)) return@execute
                        val rawClamped = progress.coerceIn(0f, 100f)
                        val uiProgress = if (config.mode == DownloadMode.GIF) rawClamped * 0.7f else rawClamped
                        val speed = parseSpeed(line)
                        val statusText = when {
                            line.contains("[ExtractAudio]", ignoreCase = true) ||
                                line.contains("[Merger]", ignoreCase = true) ||
                                line.contains("[ffmpeg]", ignoreCase = true) -> "Finalizing file..."
                            rawClamped >= 99.5f -> "Processing..."
                            speed != null && etaInSeconds > 0 -> "$speed · ${etaInSeconds}s left"
                            speed != null -> speed
                            etaInSeconds > 0 -> "Downloading · ${etaInSeconds}s left"
                            else -> "Downloading..."
                        }
                        repo.updateProgress(
                            jobId = jobId,
                            progress = uiProgress,
                            statusText = statusText,
                            etaSeconds = etaInSeconds
                        )
                        val now = System.currentTimeMillis()
                        if (now - lastNotifyTime >= 600L) {
                            lastNotifyTime = now
                            updateNotification(
                                title = resolvedTitle,
                                detail = "$statusText ${uiProgress.roundToInt()}%",
                                progress = uiProgress.roundToInt(),
                                indeterminate = progress < 0f
                            )
                        }
                    }
                } catch (ytdlErr: Exception) {
                    if (repo.isCancelled(jobId) || ytdlErr is InterruptedException || ytdlErr is YoutubeDL.CanceledException) {
                        throw ytdlErr
                    }
                    val canFallbackDirect = config.mode == DownloadMode.GIF ||
                        DirectMediaFetcher.parseXStatusId(config.url) != null
                    val direct = if (canFallbackDirect) {
                        DirectMediaFetcher.fetchDirectMedia(config.url, jobDir)
                    } else null
                    if (direct == null) {
                        throw ytdlErr
                    }
                    if (initialTitle.isNullOrBlank()) resolvedTitle = direct.title
                    if (direct.thumbnailUrl != null) resolvedThumb = direct.thumbnailUrl
                }
            }

            if (repo.isCancelled(jobId)) throw InterruptedException("Cancelled")

            if (config.mode == DownloadMode.GIF) {
                val sourceFile = MediaExporter.findPrimaryMediaFile(jobDir)
                    ?: throw IllegalStateException("Could not download a video or GIF from this link.")

                val finalGifFile: File
                if (sourceFile.extension.equals("gif", ignoreCase = true)) {
                    finalGifFile = sourceFile
                } else {
                    repo.updateProgress(jobId, progress = 72f, statusText = "Creating animated GIF...")
                    updateNotification(resolvedTitle, "Creating animated GIF...", 75, indeterminate = false)

                    val convertedGif = File(jobDir, "dropdl_converted.gif")
                    val gifArgs = FfmpegCommandBuilder.buildVideoToGifArgs(
                        inputPath = sourceFile.absolutePath,
                        outputPath = convertedGif.absolutePath,
                        fps = config.gifFps,
                        width = config.gifWidth
                    )
                    var gifResult = FfmpegRunner.run(applicationContext, jobId, gifArgs) { pct, _ ->
                        if (!repo.isCancelled(jobId) && pct >= 0f) {
                            val totalPct = 70f + (pct * 0.28f)
                            repo.updateProgress(jobId, progress = totalPct, statusText = "Creating GIF (${pct.roundToInt()}%)...")
                        }
                    }
                    if (repo.isCancelled(jobId)) throw InterruptedException("Cancelled")
                    if (gifResult.exitCode != 0 || !convertedGif.isFile || convertedGif.length() == 0L) {
                        convertedGif.delete()
                        val simpleArgs = FfmpegCommandBuilder.buildSimpleVideoToGifArgs(
                            inputPath = sourceFile.absolutePath,
                            outputPath = convertedGif.absolutePath,
                            fps = config.gifFps,
                            width = config.gifWidth
                        )
                        gifResult = FfmpegRunner.run(applicationContext, jobId, simpleArgs)
                    }
                    if (repo.isCancelled(jobId)) throw InterruptedException("Cancelled")
                    if (gifResult.exitCode != 0 || !convertedGif.isFile || convertedGif.length() == 0L) {
                        val detail = gifResult.errorTail.lineSequence().lastOrNull { it.isNotBlank() }.orEmpty()
                        throw IllegalStateException("GIF conversion failed: $detail")
                    }
                    sourceFile.delete()
                    val cleanName = resolvedTitle
                        .replace(Regex("""[^\w\- ]+"""), "")
                        .trim()
                        .ifBlank { "dropdl_gif" }
                        .take(70) + ".gif"
                    val renamedGif = File(jobDir, cleanName)
                    finalGifFile = if (convertedGif.renameTo(renamedGif)) renamedGif else convertedGif
                }

                val exported = MediaExporter.exportMedia(applicationContext, finalGifFile, MediaCategory.GIF)
                val record = DownloadRecord(
                    id = jobId,
                    url = config.url,
                    title = resolvedTitle,
                    thumbnailUrl = exported.uri.toString(),
                    mode = DownloadMode.GIF,
                    category = MediaCategory.GIF,
                    fileName = exported.fileName,
                    contentUri = exported.uri.toString(),
                    mimeType = exported.mimeType,
                    fileSizeBytes = exported.sizeBytes,
                    sourceLabel = "GIF Download",
                    status = RecordStatus.COMPLETE
                )
                repo.finishJob(listOf(record), "Saved GIF: ${exported.fileName}")
                postCompletionNotification(resolvedTitle, "Saved GIF to Pictures/DropDL")
                return
            }

            repo.updateProgress(jobId, progress = 100f, statusText = "Saving to device...")
            updateNotification(resolvedTitle, "Saving to device...", 100, indeterminate = true)

            val mediaFiles = if (config.downloadPlaylist) {
                MediaExporter.findAllMediaFiles(jobDir)
            } else {
                listOfNotNull(MediaExporter.findPrimaryMediaFile(jobDir))
            }
            if (mediaFiles.isEmpty()) {
                throw IllegalStateException("Download finished, but no media file was produced.")
            }

            val savedRecords = mediaFiles.mapIndexed { index, file ->
                val category = if (config.mode == DownloadMode.AUDIO) MediaCategory.AUDIO else MediaExporter.inferCategory(file)
                val exported = MediaExporter.exportMedia(applicationContext, file, category)
                val itemTitle = if (mediaFiles.size == 1) {
                    resolvedTitle
                } else {
                    file.nameWithoutExtension.replace('_', ' ')
                }
                DownloadRecord(
                    id = if (index == 0) jobId else "${jobId}_$index",
                    url = config.url,
                    title = itemTitle,
                    thumbnailUrl = resolvedThumb,
                    mode = config.mode,
                    category = category,
                    fileName = exported.fileName,
                    contentUri = exported.uri.toString(),
                    mimeType = exported.mimeType,
                    fileSizeBytes = exported.sizeBytes,
                    sourceLabel = if (config.downloadPlaylist) "Playlist" else "Download",
                    status = RecordStatus.COMPLETE
                )
            }

            for (subFile in MediaExporter.findSubtitleFiles(jobDir)) {
                runCatching { MediaExporter.exportSubtitle(applicationContext, subFile) }
            }

            val banner = if (savedRecords.size == 1) {
                "Saved: ${savedRecords.first().fileName}"
            } else {
                "Saved ${savedRecords.size} items from playlist!"
            }
            repo.finishJob(savedRecords.reversed(), banner)
            val destFolder = if (config.mode == DownloadMode.AUDIO) "Music/DropDL" else "Movies/DropDL"
            postCompletionNotification(
                title = resolvedTitle,
                detail = if (savedRecords.size == 1) "Saved to $destFolder" else "Saved ${savedRecords.size} files to $destFolder"
            )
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
                records = listOf(record),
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

    private fun parseSpeed(line: String): String? {
        return speedRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private val speedRegex = Regex("""at\s+([0-9.]+\s*[KMG]i?B/s)""", RegexOption.IGNORE_CASE)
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
