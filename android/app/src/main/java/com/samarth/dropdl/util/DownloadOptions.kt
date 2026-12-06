package com.samarth.dropdl.util

import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.Serializable
import java.util.Locale

enum class DownloadMode(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    GIF("GIF")
}

enum class VideoQuality(val label: String, val maxHeight: Int?) {
    BEST("Best", null),
    P2160("4K", 2160),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480),
    P360("360p", 360)
}

enum class VideoContainer(val label: String, val cliValue: String) {
    MP4("MP4", "mp4"),
    MKV("MKV", "mkv"),
    WEBM("WEBM", "webm")
}

enum class AudioFormat(val label: String, val cliValue: String, val mimeType: String) {
    MP3("MP3", "mp3", "audio/mpeg"),
    M4A("M4A", "m4a", "audio/mp4"),
    OPUS("OPUS", "opus", "audio/opus"),
    WAV("WAV", "wav", "audio/wav"),
    FLAC("FLAC", "flac", "audio/flac")
}

enum class AudioBitrate(val label: String, val cliValue: String) {
    BEST("Best", "0"),
    K320("320k", "320K"),
    K192("192k", "192K"),
    K128("128k", "128K")
}

enum class SubtitleLanguage(val label: String, val cliValue: String) {
    ENGLISH("English", "en,en.*"),
    HINDI("Hindi", "hi,hi.*"),
    ALL("All available", "all")
}

data class DownloadConfig(
    val url: String,
    val mode: DownloadMode = DownloadMode.VIDEO,
    val quality: VideoQuality = VideoQuality.BEST,
    val videoContainer: VideoContainer = VideoContainer.MP4,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val audioBitrate: AudioBitrate = AudioBitrate.BEST,
    val gifFps: Int = 12,
    val gifWidth: Int = 480,
    val downloadPlaylist: Boolean = false,
    val playlistLimit: Int = 10,
    val includeSubtitles: Boolean = false,
    val subtitleLanguage: SubtitleLanguage = SubtitleLanguage.ENGLISH,
    val embedSubtitles: Boolean = false,
    val embedMetadata: Boolean = true,
    val embedThumbnail: Boolean = true,
    val sponsorBlock: Boolean = false,
    val muteVideo: Boolean = false,
    val trimEnabled: Boolean = false,
    val startTimeInput: String = "",
    val endTimeInput: String = "",
    val customArgs: String = ""
) : Serializable

/**
 * Pure option builder, argument tokenizer, and timestamp parser for yt-dlp requests.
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
     * Splits a user-provided custom yt-dlp argument string into tokens, respecting quotes.
     */
    fun tokenizeCustomArgs(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var quoteChar: Char? = null
        for (ch in trimmed) {
            when {
                quoteChar != null && ch == quoteChar -> quoteChar = null
                quoteChar == null && (ch == '"' || ch == '\'') -> quoteChar = ch
                quoteChar == null && ch.isWhitespace() -> {
                    if (current.isNotEmpty()) {
                        tokens += current.toString()
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) {
            tokens += current.toString()
        }
        return tokens
    }

    /**
     * Builds the yt-dlp `-f` format selector for Video, Audio, or GIF modes.
     */
    fun buildFormatString(
        mode: DownloadMode,
        quality: VideoQuality,
        container: VideoContainer = VideoContainer.MP4,
        muteVideo: Boolean = false
    ): String {
        if (mode == DownloadMode.AUDIO) {
            return "bestaudio/best"
        }
        if (mode == DownloadMode.GIF) {
            return "bestvideo[height<=720][ext=mp4]/best[height<=720]/best"
        }
        val height = quality.maxHeight
        if (muteVideo) {
            return if (height == null) {
                "bestvideo[ext=${container.cliValue}]/bestvideo/best[ext=${container.cliValue}]/best"
            } else {
                "bestvideo[height<=${height}][ext=${container.cliValue}]/bestvideo[height<=${height}]/best[height<=${height}]"
            }
        }
        val audioExt = if (container == VideoContainer.WEBM) "webm" else "m4a"
        val videoExt = if (container == VideoContainer.MKV) "mp4" else container.cliValue
        return if (height == null) {
            "bestvideo[ext=$videoExt]+bestaudio[ext=$audioExt]/bestvideo+bestaudio/best[ext=$videoExt]/best"
        } else {
            "bestvideo[height<=${height}][ext=$videoExt]+bestaudio[ext=$audioExt]/" +
                "bestvideo[height<=${height}]+bestaudio/" +
                "best[height<=${height}][ext=$videoExt]/" +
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
        request.addOption("--no-mtime")
        request.addOption("--restrict-filenames")
        request.addOption("--concurrent-fragments", "4")

        if (config.downloadPlaylist && config.mode != DownloadMode.GIF) {
            request.addOption("--yes-playlist")
            request.addOption("--playlist-end", config.playlistLimit.coerceIn(1, 50).toString())
            request.addOption("--ignore-errors")
        } else {
            request.addOption("--no-playlist")
        }

        request.addOption(
            "-f",
            buildFormatString(
                mode = config.mode,
                quality = config.quality,
                container = config.videoContainer,
                muteVideo = config.muteVideo
            )
        )

        when (config.mode) {
            DownloadMode.AUDIO -> {
                request.addOption("-x")
                request.addOption("--audio-format", config.audioFormat.cliValue)
                request.addOption("--audio-quality", config.audioBitrate.cliValue)
            }
            DownloadMode.VIDEO -> {
                request.addOption("--merge-output-format", config.videoContainer.cliValue)
            }
            DownloadMode.GIF -> {
                request.addOption("--merge-output-format", "mp4")
            }
        }

        if (config.mode != DownloadMode.GIF) {
            if (config.embedMetadata) {
                request.addOption("--add-metadata")
            }
            val thumbnailSupported = when (config.mode) {
                DownloadMode.VIDEO -> config.videoContainer == VideoContainer.MP4 || config.videoContainer == VideoContainer.MKV
                DownloadMode.AUDIO -> config.audioFormat != AudioFormat.WAV
                DownloadMode.GIF -> false
            }
            if (config.embedThumbnail && thumbnailSupported) {
                request.addOption("--embed-thumbnail")
            }
        }

        if (config.includeSubtitles && config.mode == DownloadMode.VIDEO) {
            request.addOption("--write-subs")
            request.addOption("--write-auto-subs")
            request.addOption("--sub-langs", config.subtitleLanguage.cliValue)
            if (config.embedSubtitles) {
                request.addOption("--embed-subs")
            }
        }

        if (config.sponsorBlock && config.mode != DownloadMode.GIF) {
            request.addOption("--sponsorblock-remove", "sponsor,intro,outro,selfpromo")
        }

        if (config.trimEnabled) {
            val start = if (config.startTimeInput.isBlank()) 0.0 else parseTimestampSeconds(config.startTimeInput) ?: 0.0
            val end = parseTimestampSeconds(config.endTimeInput)
            if (end != null && end > start) {
                request.addOption("--download-sections", String.format(Locale.US, "*%.2f-%.2f", start, end))
                request.addOption("--force-keyframes-at-cuts")
            }
        }

        for (token in tokenizeCustomArgs(config.customArgs)) {
            request.addOption(token)
        }

        return request
    }
}
