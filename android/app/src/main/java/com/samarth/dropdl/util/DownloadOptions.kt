package com.samarth.dropdl.util

import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.Serializable
import java.util.Locale

enum class DownloadMode(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio")
}

enum class VideoQuality(val label: String, val maxHeight: Int?) {
    BEST("Best", null),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480),
    P360("360p", 360)
}

enum class AudioFormat(val label: String, val cliValue: String, val mimeType: String) {
    MP3("MP3", "mp3", "audio/mpeg"),
    M4A("M4A", "m4a", "audio/mp4")
}

data class DownloadConfig(
    val url: String,
    val mode: DownloadMode = DownloadMode.VIDEO,
    val quality: VideoQuality = VideoQuality.BEST,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val includeSubtitles: Boolean = false,
    val trimEnabled: Boolean = false,
    val startTimeInput: String = "",
    val endTimeInput: String = ""
) : Serializable

/**
 * Pure option builder and timestamp parser for yt-dlp requests.
 */
object DownloadOptions {

    /**
     * Parses seconds ("90"), MM:SS ("01:30"), or HH:MM:SS ("01:02:03") into total seconds.
     * Returns null if blank or invalid.
     */
    fun parseTimestampSeconds(raw: String?): Double? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(":")
        if (parts.size > 3) return null
        return try {
            when (parts.size) {
                1 -> {
                    val value = parts[0].toDouble()
                    if (value.isFinite() && value >= 0.0) value else null
                }
                2 -> {
                    val mins = parts[0].toInt()
                    val secs = parts[1].toDouble()
                    if (mins >= 0 && secs.isFinite() && secs >= 0.0 && secs < 60.0) {
                        mins * 60.0 + secs
                    } else null
                }
                3 -> {
                    val hours = parts[0].toInt()
                    val mins = parts[1].toInt()
                    val secs = parts[2].toDouble()
                    if (hours >= 0 && mins in 0..59 && secs.isFinite() && secs >= 0.0 && secs < 60.0) {
                        hours * 3600.0 + mins * 60.0 + secs
                    } else null
                }
                else -> null
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Validates trim range inputs when [config.trimEnabled] is true.
     * Returns null if valid, or a user-friendly error message.
     */
    fun validateTrimRange(config: DownloadConfig): String? {
        if (!config.trimEnabled) return null
        val start = if (config.startTimeInput.isBlank()) 0.0 else parseTimestampSeconds(config.startTimeInput)
            ?: return "Enter a valid start time (e.g. 00:15 or 15)."
        val end = parseTimestampSeconds(config.endTimeInput)
            ?: return "Enter a valid end time (e.g. 01:00 or 60)."
        if (end <= start) {
            return "End time must be after start time."
        }
        return null
    }

    /**
     * Formats seconds as HH:MM:SS or MM:SS for display.
     */
    fun formatDuration(totalSeconds: Int): String {
        if (totalSeconds <= 0) return ""
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    /**
     * Builds the yt-dlp `-f` format selector matching DropDL's desktop behavior.
     */
    fun buildFormatString(mode: DownloadMode, quality: VideoQuality): String {
        if (mode == DownloadMode.AUDIO) {
            return "bestaudio/best"
        }
        val height = quality.maxHeight
        return if (height == null) {
            "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best"
        } else {
            "bestvideo[height<=${height}][ext=mp4]+bestaudio[ext=m4a]/" +
                "bestvideo[height<=${height}]+bestaudio/" +
                "best[height<=${height}][ext=mp4]/" +
                "best[height<=${height}]"
        }
    }

    /**
     * Applies [config] flags onto a [YoutubeDLRequest] writing to [outputTemplate].
     */
    fun applyToRequest(
        request: YoutubeDLRequest,
        config: DownloadConfig,
        outputTemplate: String
    ): YoutubeDLRequest {
        request.addOption("-o", outputTemplate)
        request.addOption("--no-playlist")
        request.addOption("--no-mtime")
        request.addOption("--restrict-filenames")
        request.addOption("-f", buildFormatString(config.mode, config.quality))

        if (config.mode == DownloadMode.AUDIO) {
            request.addOption("-x")
            request.addOption("--audio-format", config.audioFormat.cliValue)
            request.addOption("--audio-quality", "0")
        } else {
            request.addOption("--merge-output-format", "mp4")
        }

        if (config.includeSubtitles) {
            request.addOption("--write-subs")
            request.addOption("--write-auto-subs")
            request.addOption("--sub-langs", "en,en.*")
        }

        if (config.trimEnabled) {
            val start = if (config.startTimeInput.isBlank()) 0.0 else parseTimestampSeconds(config.startTimeInput) ?: 0.0
            val end = parseTimestampSeconds(config.endTimeInput)
            if (end != null && end > start) {
                request.addOption("--download-sections", String.format(Locale.US, "*%.2f-%.2f", start, end))
                request.addOption("--force-keyframes-at-cuts")
            }
        }

        return request
    }
}
