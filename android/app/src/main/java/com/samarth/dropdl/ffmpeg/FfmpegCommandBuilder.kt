package com.samarth.dropdl.ffmpeg

import com.samarth.dropdl.data.MediaCategory
import com.samarth.dropdl.util.AudioFormat
import com.samarth.dropdl.util.DownloadOptions
import java.util.Locale
import kotlin.math.roundToInt

enum class StudioCategory(val label: String) {
    VIDEO("Video"),
    IMAGE("Image"),
    AUDIO("Audio")
}

enum class StudioTool(
    val label: String,
    val description: String,
    val category: StudioCategory
) {
    // Video tools
    COMPRESS_VIDEO("Compress", "Shrink video size for sharing", StudioCategory.VIDEO),
    WHATSAPP_VIDEO("WhatsApp", "Compact 720p MP4 ready for chats", StudioCategory.VIDEO),
    RESIZE_VIDEO("Resize", "Scale video to preset or custom size", StudioCategory.VIDEO),
    CROP_VIDEO("Crop Ratio", "1:1, 9:16 Reels, 16:9, or custom", StudioCategory.VIDEO),
    VIDEO_TO_GIF("To GIF", "Turn a video clip into a GIF", StudioCategory.VIDEO),
    VIDEO_TO_WEBP("To WebP", "Animated WebP sticker or loop", StudioCategory.VIDEO),
    EXTRACT_AUDIO("Extract Audio", "Pull audio track from video", StudioCategory.VIDEO),
    TRIM_VIDEO("Trim", "Keep only a selected clip", StudioCategory.VIDEO),
    MUTE_VIDEO("Mute", "Remove audio without re-encoding", StudioCategory.VIDEO),
    CHANGE_VIDEO_SPEED("Speed", "Speed up or slow down video", StudioCategory.VIDEO),
    ROTATE_VIDEO("Rotate / Flip", "Fix sideways or mirrored video", StudioCategory.VIDEO),
    CONVERT_VIDEO("Convert", "Switch MP4, MKV, WEBM, or MOV", StudioCategory.VIDEO),
    EXTRACT_FRAME("Grab Frame", "Save a crisp still photo", StudioCategory.VIDEO),
    REVERSE_VIDEO("Reverse", "Play video backwards", StudioCategory.VIDEO),

    // Image tools
    CONVERT_IMAGE("Convert", "Convert JPG, PNG, WEBP, BMP", StudioCategory.IMAGE),
    RESIZE_IMAGE("Resize", "Scale to custom pixels or percentage", StudioCategory.IMAGE),
    CROP_IMAGE("Crop Ratio", "1:1, 4:5, 16:9, 9:16, or custom", StudioCategory.IMAGE),
    COMPRESS_IMAGE("Compress", "Reduce photo file size", StudioCategory.IMAGE),
    ROTATE_IMAGE("Rotate / Flip", "Rotate or mirror image", StudioCategory.IMAGE),
    IMAGE_FILTER("Filter", "Auto enhance, grayscale, blur, sepia", StudioCategory.IMAGE),

    // Audio tools
    CONVERT_AUDIO("Convert", "MP3, M4A, WAV, OPUS, FLAC", StudioCategory.AUDIO),
    TRIM_AUDIO("Trim", "Cut a clip from audio", StudioCategory.AUDIO),
    RINGTONE_MAKER("Ringtone", "Up to 30s clip with smooth fade", StudioCategory.AUDIO),
    ADJUST_VOLUME("Volume", "Boost, lower, normalize, or custom %", StudioCategory.AUDIO),
    BASS_BOOST("Bass Boost", "Rich low-end boost for speakers", StudioCategory.AUDIO),
    CHANGE_AUDIO_SPEED("Speed", "Change playback tempo", StudioCategory.AUDIO);

    companion object {
        fun forCategory(category: StudioCategory): List<StudioTool> =
            entries.filter { it.category == category }
    }
}

enum class VideoCompressPreset(val label: String, val crf: Int, val maxWidth: Int?) {
    LIGHT("Light", 23, null),
    MEDIUM("Balanced (720p)", 28, 1280),
    SMALL("Small (480p)", 32, 854),
    CUSTOM("Custom", 26, null)
}

enum class AspectRatioPreset(val label: String, val w: Int, val h: Int) {
    SQUARE_1_1("1:1", 1, 1),
    REELS_9_16("9:16", 9, 16),
    WIDE_16_9("16:9", 16, 9),
    PORTRAIT_4_5("4:5", 4, 5),
    CUSTOM("Custom", 4, 3)
}

enum class RotateOption(val label: String, val vf: String) {
    CW_90("90° CW", "transpose=1"),
    CCW_90("90° CCW", "transpose=2"),
    ROT_180("180°", "transpose=2,transpose=2"),
    FLIP_H("Flip H", "hflip")
}

enum class VideoOutputFormat(val label: String, val ext: String) {
    MP4("MP4", "mp4"),
    MKV("MKV", "mkv"),
    WEBM("WEBM", "webm"),
    MOV("MOV", "mov")
}

enum class ImageOutputFormat(val label: String, val ext: String) {
    JPG("JPG", "jpg"),
    PNG("PNG", "png"),
    WEBP("WEBP", "webp"),
    BMP("BMP", "bmp")
}

enum class ImageResizePreset(val label: String, val scaleExpr: String) {
    W1920("1920px", "scale=min(1920\\,iw):-1"),
    W1280("1280px", "scale=min(1280\\,iw):-1"),
    W800("800px", "scale=min(800\\,iw):-1"),
    W512("512px", "scale=min(512\\,iw):-1"),
    HALF("50%", "scale=trunc(iw/2)*2:trunc(ih/2)*2"),
    CUSTOM("Custom", "")
}

enum class ImageCompressPreset(val label: String, val jpgQ: Int, val webpQ: Int) {
    HIGH("High (85%)", 4, 85),
    MEDIUM("Balanced (65%)", 8, 65),
    LOW("Small (45%)", 14, 45),
    CUSTOM("Custom", 6, 75)
}

enum class ImageFilterPreset(val label: String, val vf: String) {
    ENHANCE("Auto Enhance", "eq=brightness=0.05:contrast=1.12:saturation=1.18"),
    GRAYSCALE("Grayscale", "format=gray"),
    BLUR("Soft Blur", "gblur=sigma=3"),
    SHARPEN("Sharpen", "unsharp=5:5:1.0:5:5:0.0"),
    SEPIA("Sepia", "colorchannelmixer=.393:.769:.189:0:.349:.686:.168:0:.272:.534:.131")
}

enum class VolumePreset(val label: String, val filter: String) {
    HALF("50%", "volume=0.5"),
    BOOST_150("150%", "volume=1.5"),
    BOOST_200("200%", "volume=2.0"),
    NORMALIZE("Normalize", "loudnorm=I=-16:TP=-1.5:LRA=11"),
    CUSTOM("Custom", "volume=1.3")
}

data class StudioRequest(
    val tool: StudioTool,
    val compressPreset: VideoCompressPreset = VideoCompressPreset.MEDIUM,
    val customCrf: Int = 26,
    val customCompressMaxWidth: String = "",
    val aspectRatioPreset: AspectRatioPreset = AspectRatioPreset.SQUARE_1_1,
    val customCropW: String = "4",
    val customCropH: String = "3",
    val gifFps: Int = 12,
    val gifWidth: Int = 480,
    val startTime: String = "",
    val endTime: String = "",
    val speedFactor: Float = 1.5f,
    val rotateOption: RotateOption = RotateOption.CW_90,
    val videoFormat: VideoOutputFormat = VideoOutputFormat.MP4,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val frameAsPng: Boolean = true,
    val imageFormat: ImageOutputFormat = ImageOutputFormat.JPG,
    val imageResize: ImageResizePreset = ImageResizePreset.W1280,
    val customResizeByPercent: Boolean = false,
    val customWidthPx: String = "",
    val customHeightPx: String = "",
    val customScalePercent: Int = 75,
    val imageCompress: ImageCompressPreset = ImageCompressPreset.MEDIUM,
    val customImageQualityPct: Int = 75,
    val imageFilter: ImageFilterPreset = ImageFilterPreset.ENHANCE,
    val volumePreset: VolumePreset = VolumePreset.NORMALIZE,
    val customVolumePct: Int = 130
)

/**
 * Pure FFmpeg CLI argument builder and progress parser with support for custom scales & selections.
 */
object FfmpegCommandBuilder {

    fun outputExtension(request: StudioRequest, inputExt: String): String {
        val cleanInput = inputExt.lowercase().ifBlank { "mp4" }
        return when (request.tool) {
            StudioTool.WHATSAPP_VIDEO -> "mp4"
            StudioTool.COMPRESS_VIDEO,
            StudioTool.RESIZE_VIDEO,
            StudioTool.CROP_VIDEO,
            StudioTool.TRIM_VIDEO,
            StudioTool.CHANGE_VIDEO_SPEED,
            StudioTool.ROTATE_VIDEO,
            StudioTool.REVERSE_VIDEO -> if (cleanInput in setOf("mp4", "mkv", "mov")) cleanInput else "mp4"
            StudioTool.MUTE_VIDEO -> if (cleanInput in setOf("mp4", "mkv", "mov", "webm")) cleanInput else "mp4"
            StudioTool.VIDEO_TO_GIF -> "gif"
            StudioTool.VIDEO_TO_WEBP -> "webp"
            StudioTool.EXTRACT_AUDIO,
            StudioTool.CONVERT_AUDIO -> request.audioFormat.cliValue
            StudioTool.RINGTONE_MAKER -> if (request.audioFormat == AudioFormat.M4A) "m4a" else "mp3"
            StudioTool.CONVERT_VIDEO -> request.videoFormat.ext
            StudioTool.EXTRACT_FRAME -> if (request.frameAsPng) "png" else "jpg"
            StudioTool.CONVERT_IMAGE -> request.imageFormat.ext
            StudioTool.COMPRESS_IMAGE -> if (cleanInput == "webp") "webp" else "jpg"
            StudioTool.RESIZE_IMAGE,
            StudioTool.CROP_IMAGE,
            StudioTool.ROTATE_IMAGE,
            StudioTool.IMAGE_FILTER -> if (cleanInput in setOf("jpg", "jpeg", "png", "webp")) cleanInput else "jpg"
            StudioTool.TRIM_AUDIO,
            StudioTool.ADJUST_VOLUME,
            StudioTool.BASS_BOOST,
            StudioTool.CHANGE_AUDIO_SPEED -> if (cleanInput in setOf("mp3", "m4a", "wav", "opus", "flac")) cleanInput else "mp3"
        }
    }

    fun outputCategory(request: StudioRequest): MediaCategory {
        return when (request.tool) {
            StudioTool.VIDEO_TO_GIF -> MediaCategory.GIF
            StudioTool.VIDEO_TO_WEBP,
            StudioTool.EXTRACT_FRAME,
            StudioTool.CONVERT_IMAGE,
            StudioTool.RESIZE_IMAGE,
            StudioTool.CROP_IMAGE,
            StudioTool.COMPRESS_IMAGE,
            StudioTool.ROTATE_IMAGE,
            StudioTool.IMAGE_FILTER -> MediaCategory.IMAGE
            StudioTool.EXTRACT_AUDIO,
            StudioTool.CONVERT_AUDIO,
            StudioTool.TRIM_AUDIO,
            StudioTool.RINGTONE_MAKER,
            StudioTool.ADJUST_VOLUME,
            StudioTool.BASS_BOOST,
            StudioTool.CHANGE_AUDIO_SPEED -> MediaCategory.AUDIO
            else -> MediaCategory.VIDEO
        }
    }

    fun validate(request: StudioRequest): String? {
        when (request.tool) {
            StudioTool.TRIM_VIDEO, StudioTool.TRIM_AUDIO -> {
                val start = if (request.startTime.isBlank()) 0.0 else DownloadOptions.parseTimestampSeconds(request.startTime)
                    ?: return "Enter a valid start time (e.g. 00:05 or 5)."
                val end = DownloadOptions.parseTimestampSeconds(request.endTime)
                    ?: return "Enter a valid end time (e.g. 00:30 or 30)."
                if (end <= start) return "End time must be after start time."
            }
            StudioTool.RINGTONE_MAKER -> {
                val start = if (request.startTime.isBlank()) 0.0 else DownloadOptions.parseTimestampSeconds(request.startTime)
                    ?: return "Invalid ringtone start time."
                if (request.endTime.isNotBlank()) {
                    val end = DownloadOptions.parseTimestampSeconds(request.endTime)
                        ?: return "Invalid ringtone end time."
                    if (end <= start) return "End time must be after start time."
                }
            }
            StudioTool.VIDEO_TO_GIF, StudioTool.VIDEO_TO_WEBP -> {
                if (request.startTime.isNotBlank() && DownloadOptions.parseTimestampSeconds(request.startTime) == null) {
                    return "Invalid clip start time."
                }
                if (request.endTime.isNotBlank() && DownloadOptions.parseTimestampSeconds(request.endTime) == null) {
                    return "Invalid clip end time."
                }
                val s = DownloadOptions.parseTimestampSeconds(request.startTime)
                val e = DownloadOptions.parseTimestampSeconds(request.endTime)
                if (s != null && e != null && e <= s) return "End time must be after start time."
            }
            StudioTool.EXTRACT_FRAME -> {
                if (request.startTime.isNotBlank() && DownloadOptions.parseTimestampSeconds(request.startTime) == null) {
                    return "Enter a valid frame timestamp (e.g. 00:10 or 10)."
                }
            }
            StudioTool.RESIZE_IMAGE, StudioTool.RESIZE_VIDEO -> {
                if (request.imageResize == ImageResizePreset.CUSTOM && !request.customResizeByPercent) {
                    val w = request.customWidthPx.trim().toIntOrNull()
                    val h = request.customHeightPx.trim().toIntOrNull()
                    if ((w == null || w <= 0) && (h == null || h <= 0)) {
                        return "Enter a custom width or height in pixels."
                    }
                    if ((w != null && w > 8192) || (h != null && h > 8192)) {
                        return "Custom dimensions must be 8192px or smaller."
                    }
                }
            }
            StudioTool.CROP_VIDEO, StudioTool.CROP_IMAGE -> {
                if (request.aspectRatioPreset == AspectRatioPreset.CUSTOM) {
                    val w = request.customCropW.trim().toIntOrNull()
                    val h = request.customCropH.trim().toIntOrNull()
                    if (w == null || h == null || w <= 0 || h <= 0) {
                        return "Enter positive numbers for custom crop ratio (e.g. 4 : 3)."
                    }
                }
            }
            StudioTool.COMPRESS_VIDEO -> {
                if (request.compressPreset == VideoCompressPreset.CUSTOM && request.customCompressMaxWidth.isNotBlank()) {
                    val w = request.customCompressMaxWidth.trim().toIntOrNull()
                    if (w == null || w < 120 || w > 4096) {
                        return "Custom max width must be between 120 and 4096."
                    }
                }
            }
            else -> Unit
        }
        return null
    }

    fun buildScaleFilter(request: StudioRequest, ensureEven: Boolean): String {
        val autoDim = if (ensureEven) "-2" else "-1"
        if (request.imageResize != ImageResizePreset.CUSTOM) {
            return when (request.imageResize) {
                ImageResizePreset.HALF -> "scale=trunc(iw/2)*2:trunc(ih/2)*2"
                else -> request.imageResize.scaleExpr.replace(":-1", ":$autoDim")
            }
        }
        if (request.customResizeByPercent) {
            val factor = request.customScalePercent.coerceIn(10, 200) / 100.0
            return if (ensureEven) {
                String.format(Locale.US, "scale=trunc(iw*%.2f/2)*2:trunc(ih*%.2f/2)*2", factor, factor)
            } else {
                String.format(Locale.US, "scale=round(iw*%.2f):round(ih*%.2f)", factor, factor)
            }
        }
        val rawW = request.customWidthPx.trim().toIntOrNull()?.takeIf { it > 0 }
        val rawH = request.customHeightPx.trim().toIntOrNull()?.takeIf { it > 0 }
        val w = if (rawW != null && ensureEven) (rawW / 2) * 2 else rawW
        val h = if (rawH != null && ensureEven) (rawH / 2) * 2 else rawH
        return when {
            w != null && h != null -> "scale=$w:$h"
            w != null -> "scale=$w:$autoDim"
            h != null -> "scale=$autoDim:$h"
            else -> "scale=min(1280\\,iw):$autoDim"
        }
    }

    fun buildCenterCropFilter(wRatio: Int, hRatio: Int, ensureEven: Boolean): String {
        val wR = wRatio.coerceAtLeast(1)
        val hR = hRatio.coerceAtLeast(1)
        val targetW = if (ensureEven) {
            "trunc(min(iw\\,ih*$wR/$hR)/2)*2"
        } else {
            "min(iw\\,ih*$wR/$hR)"
        }
        val targetH = if (ensureEven) {
            "trunc(min(ih\\,iw*$hR/$wR)/2)*2"
        } else {
            "min(ih\\,iw*$hR/$wR)"
        }
        return "crop=$targetW:$targetH"
    }

    fun buildVideoToGifArgs(
        inputPath: String,
        outputPath: String,
        fps: Int = 12,
        width: Int = 480,
        startSeconds: Double? = null,
        endSeconds: Double? = null
    ): List<String> {
        val safeFps = fps.coerceIn(5, 30)
        val safeWidth = width.coerceIn(160, 1080)
        val args = mutableListOf("-y", "-nostdin")
        if (startSeconds != null && startSeconds > 0.0) {
            args += listOf("-ss", String.format(Locale.US, "%.2f", startSeconds))
        }
        if (endSeconds != null && endSeconds > (startSeconds ?: 0.0)) {
            args += listOf("-to", String.format(Locale.US, "%.2f", endSeconds))
        }
        args += listOf("-i", inputPath)
        val filter = "[0:v]fps=$safeFps,scale=min($safeWidth\\,iw):-1:flags=lanczos,split[s0][s1];" +
            "[s0]palettegen=stats_mode=diff[p];[s1][p]paletteuse=dither=bayer:bayer_scale=3[out]"
        args += listOf("-filter_complex", filter, "-map", "[out]", "-an", "-loop", "0", outputPath)
        return args
    }

    fun buildSimpleVideoToGifArgs(
        inputPath: String,
        outputPath: String,
        fps: Int = 12,
        width: Int = 480,
        startSeconds: Double? = null,
        endSeconds: Double? = null
    ): List<String> {
        val safeFps = fps.coerceIn(5, 30)
        val safeWidth = width.coerceIn(160, 1080)
        val args = mutableListOf("-y", "-nostdin")
        if (startSeconds != null && startSeconds > 0.0) {
            args += listOf("-ss", String.format(Locale.US, "%.2f", startSeconds))
        }
        if (endSeconds != null && endSeconds > (startSeconds ?: 0.0)) {
            args += listOf("-to", String.format(Locale.US, "%.2f", endSeconds))
        }
        args += listOf(
            "-i", inputPath,
            "-vf", "fps=$safeFps,scale=min($safeWidth\\,iw):-1:flags=lanczos",
            "-an", "-loop", "0",
            outputPath
        )
        return args
    }

    fun buildArgs(
        inputPath: String,
        outputPath: String,
        request: StudioRequest,
        hasAudio: Boolean = true
    ): List<String> {
        val args = mutableListOf("-y", "-nostdin")
        val startSec = DownloadOptions.parseTimestampSeconds(request.startTime)
        val endSec = DownloadOptions.parseTimestampSeconds(request.endTime)

        when (request.tool) {
            StudioTool.VIDEO_TO_GIF -> {
                return buildVideoToGifArgs(
                    inputPath = inputPath,
                    outputPath = outputPath,
                    fps = request.gifFps,
                    width = request.gifWidth,
                    startSeconds = startSec,
                    endSeconds = endSec
                )
            }

            StudioTool.VIDEO_TO_WEBP -> {
                val safeFps = request.gifFps.coerceIn(5, 30)
                val safeWidth = request.gifWidth.coerceIn(160, 1080)
                if (startSec != null && startSec > 0.0) {
                    args += listOf("-ss", String.format(Locale.US, "%.2f", startSec))
                }
                if (endSec != null && endSec > (startSec ?: 0.0)) {
                    args += listOf("-to", String.format(Locale.US, "%.2f", endSec))
                }
                args += listOf(
                    "-i", inputPath,
                    "-vf", "fps=$safeFps,scale=min($safeWidth\\,iw):-1:flags=lanczos",
                    "-vcodec", "libwebp",
                    "-lossless", "0",
                    "-compression_level", "4",
                    "-q:v", "75",
                    "-loop", "0",
                    "-an",
                    outputPath
                )
            }

            StudioTool.COMPRESS_VIDEO -> {
                args += listOf("-i", inputPath)
                val crf = if (request.compressPreset == VideoCompressPreset.CUSTOM) {
                    request.customCrf.coerceIn(16, 40)
                } else {
                    request.compressPreset.crf
                }
                val maxWidth = if (request.compressPreset == VideoCompressPreset.CUSTOM) {
                    request.customCompressMaxWidth.trim().toIntOrNull()?.takeIf { it >= 120 }
                } else {
                    request.compressPreset.maxWidth
                }
                maxWidth?.let { maxW ->
                    args += listOf("-vf", "scale=min($maxW\\,iw):-2")
                }
                args += listOf(
                    "-c:v", "libx264",
                    "-preset", "veryfast",
                    "-crf", crf.toString(),
                    "-c:a", "aac",
                    "-b:a", "128k",
                    "-movflags", "+faststart",
                    outputPath
                )
            }

            StudioTool.WHATSAPP_VIDEO -> {
                args += listOf(
                    "-i", inputPath,
                    "-vf", "scale=min(1280\\,iw):-2",
                    "-c:v", "libx264",
                    "-preset", "veryfast",
                    "-crf", "28",
                    "-c:a", "aac",
                    "-b:a", "96k",
                    "-movflags", "+faststart",
                    outputPath
                )
            }

            StudioTool.RESIZE_VIDEO -> {
                args += listOf(
                    "-i", inputPath,
                    "-vf", buildScaleFilter(request, ensureEven = true),
                    "-c:v", "libx264",
                    "-preset", "veryfast",
                    "-crf", "21",
                    "-c:a", "copy",
                    "-movflags", "+faststart",
                    outputPath
                )
            }

            StudioTool.CROP_VIDEO -> {
                val (wR, hR) = resolveAspectRatio(request)
                args += listOf(
                    "-i", inputPath,
                    "-vf", buildCenterCropFilter(wR, hR, ensureEven = true),
                    "-c:v", "libx264",
                    "-preset", "veryfast",
                    "-crf", "21",
                    "-c:a", "copy",
                    "-movflags", "+faststart",
                    outputPath
                )
            }

            StudioTool.EXTRACT_AUDIO, StudioTool.CONVERT_AUDIO -> {
                args += listOf("-i", inputPath, "-vn")
                args += audioCodecArgs(request.audioFormat)
                args += outputPath
            }

            StudioTool.TRIM_VIDEO -> {
                if (startSec != null && startSec > 0.0) {
                    args += listOf("-ss", String.format(Locale.US, "%.2f", startSec))
                }
                if (endSec != null && endSec > (startSec ?: 0.0)) {
                    args += listOf("-to", String.format(Locale.US, "%.2f", endSec))
                }
                args += listOf(
                    "-i", inputPath,
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "20",
                    "-c:a", "aac", "-b:a", "192k",
                    "-movflags", "+faststart",
                    outputPath
                )
            }

            StudioTool.MUTE_VIDEO -> {
                args += listOf("-i", inputPath, "-c:v", "copy", "-an", outputPath)
            }

            StudioTool.CHANGE_VIDEO_SPEED -> {
                val speed = request.speedFactor.coerceIn(0.25f, 4.0f)
                val ptsFactor = 1.0f / speed
                args += listOf("-i", inputPath)
                args += listOf("-vf", String.format(Locale.US, "setpts=%.4f*PTS", ptsFactor))
                if (hasAudio) {
                    args += listOf("-af", buildAtempoChain(speed))
                    args += listOf("-c:a", "aac")
                } else {
                    args += "-an"
                }
                args += listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", "22", outputPath)
            }

            StudioTool.ROTATE_VIDEO -> {
                args += listOf(
                    "-i", inputPath,
                    "-vf", request.rotateOption.vf,
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "21",
                    "-c:a", "copy",
                    outputPath
                )
            }

            StudioTool.CONVERT_VIDEO -> {
                args += listOf("-i", inputPath)
                if (request.videoFormat == VideoOutputFormat.WEBM) {
                    args += listOf("-c:v", "libvpx-vp9", "-crf", "32", "-b:v", "0", "-c:a", "libopus", outputPath)
                } else {
                    args += listOf(
                        "-c:v", "libx264", "-preset", "veryfast", "-crf", "21",
                        "-c:a", "aac", "-b:a", "192k",
                        outputPath
                    )
                }
            }

            StudioTool.EXTRACT_FRAME -> {
                val seek = startSec ?: 1.0
                args += listOf(
                    "-ss", String.format(Locale.US, "%.2f", seek),
                    "-i", inputPath,
                    "-frames:v", "1"
                )
                if (!request.frameAsPng) {
                    args += listOf("-q:v", "2")
                }
                args += outputPath
            }

            StudioTool.REVERSE_VIDEO -> {
                args += listOf("-i", inputPath, "-vf", "reverse")
                if (hasAudio) {
                    args += listOf("-af", "areverse", "-c:a", "aac")
                } else {
                    args += "-an"
                }
                args += listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", "22", outputPath)
            }

            StudioTool.CONVERT_IMAGE -> {
                args += listOf("-i", inputPath)
                if (request.imageFormat == ImageOutputFormat.JPG) {
                    args += listOf("-q:v", "3")
                } else if (request.imageFormat == ImageOutputFormat.WEBP) {
                    args += listOf("-quality", "88")
                }
                args += outputPath
            }

            StudioTool.RESIZE_IMAGE -> {
                args += listOf("-i", inputPath, "-vf", buildScaleFilter(request, ensureEven = false), outputPath)
            }

            StudioTool.CROP_IMAGE -> {
                val (wR, hR) = resolveAspectRatio(request)
                args += listOf("-i", inputPath, "-vf", buildCenterCropFilter(wR, hR, ensureEven = false), outputPath)
            }

            StudioTool.COMPRESS_IMAGE -> {
                args += listOf("-i", inputPath)
                val (jpgQ, webpQ) = if (request.imageCompress == ImageCompressPreset.CUSTOM) {
                    val pct = request.customImageQualityPct.coerceIn(10, 100)
                    val mappedJpg = (31 - ((pct / 100.0) * 29)).roundToInt().coerceIn(2, 31)
                    mappedJpg to pct
                } else {
                    request.imageCompress.jpgQ to request.imageCompress.webpQ
                }
                if (outputPath.endsWith(".webp", ignoreCase = true)) {
                    args += listOf("-quality", webpQ.toString())
                } else {
                    args += listOf("-q:v", jpgQ.toString())
                }
                args += outputPath
            }

            StudioTool.ROTATE_IMAGE -> {
                args += listOf("-i", inputPath, "-vf", request.rotateOption.vf, outputPath)
            }

            StudioTool.IMAGE_FILTER -> {
                args += listOf("-i", inputPath, "-vf", request.imageFilter.vf, outputPath)
            }

            StudioTool.TRIM_AUDIO -> {
                if (startSec != null && startSec > 0.0) {
                    args += listOf("-ss", String.format(Locale.US, "%.2f", startSec))
                }
                if (endSec != null && endSec > (startSec ?: 0.0)) {
                    args += listOf("-to", String.format(Locale.US, "%.2f", endSec))
                }
                args += listOf("-i", inputPath, "-c", "copy", outputPath)
            }

            StudioTool.RINGTONE_MAKER -> {
                val s = startSec ?: 0.0
                val rawDuration = if (endSec != null && endSec > s) (endSec - s) else 30.0
                val duration = rawDuration.coerceIn(2.0, 30.0)
                val fadeOutStart = (duration - 1.2).coerceAtLeast(0.5)
                if (s > 0.0) {
                    args += listOf("-ss", String.format(Locale.US, "%.2f", s))
                }
                args += listOf(
                    "-t", String.format(Locale.US, "%.2f", duration),
                    "-i", inputPath,
                    "-vn",
                    "-af", String.format(Locale.US, "afade=t=in:st=0:d=0.6,afade=t=out:st=%.2f:d=1.2", fadeOutStart)
                )
                args += audioCodecArgs(if (request.audioFormat == AudioFormat.M4A) AudioFormat.M4A else AudioFormat.MP3)
                args += outputPath
            }

            StudioTool.ADJUST_VOLUME -> {
                val filter = if (request.volumePreset == VolumePreset.CUSTOM) {
                    val mult = request.customVolumePct.coerceIn(10, 300) / 100.0
                    String.format(Locale.US, "volume=%.2f", mult)
                } else {
                    request.volumePreset.filter
                }
                args += listOf("-i", inputPath, "-af", filter, outputPath)
            }

            StudioTool.BASS_BOOST -> {
                args += listOf("-i", inputPath, "-af", "bass=g=8:f=110:w=0.6", outputPath)
            }

            StudioTool.CHANGE_AUDIO_SPEED -> {
                val speed = request.speedFactor.coerceIn(0.25f, 4.0f)
                args += listOf("-i", inputPath, "-af", buildAtempoChain(speed), outputPath)
            }
        }
        return args
    }

    private fun resolveAspectRatio(request: StudioRequest): Pair<Int, Int> {
        return if (request.aspectRatioPreset == AspectRatioPreset.CUSTOM) {
            val w = request.customCropW.trim().toIntOrNull()?.coerceAtLeast(1) ?: 4
            val h = request.customCropH.trim().toIntOrNull()?.coerceAtLeast(1) ?: 3
            w to h
        } else {
            request.aspectRatioPreset.w to request.aspectRatioPreset.h
        }
    }

    private fun audioCodecArgs(format: AudioFormat): List<String> {
        return when (format) {
            AudioFormat.MP3 -> listOf("-c:a", "libmp3lame", "-q:a", "2")
            AudioFormat.M4A -> listOf("-c:a", "aac", "-b:a", "192k")
            AudioFormat.OPUS -> listOf("-c:a", "libopus", "-b:a", "160k")
            AudioFormat.WAV -> listOf("-c:a", "pcm_s16le")
            AudioFormat.FLAC -> listOf("-c:a", "flac")
        }
    }

    fun buildAtempoChain(speed: Float): String {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        val filters = mutableListOf<String>()
        var remaining = clamped.toDouble()
        while (remaining > 2.0) {
            filters += "atempo=2.0"
            remaining /= 2.0
        }
        while (remaining < 0.5) {
            filters += "atempo=0.5"
            remaining /= 0.5
        }
        filters += String.format(Locale.US, "atempo=%.3f", remaining)
        return filters.joinToString(",")
    }

    private val durationRegex = Regex("""Duration:\s*(\d{2}):(\d{2}):(\d{2}(?:\.\d+)?)""")
    private val progressRegex = Regex("""time=(\d{2}):(\d{2}):(\d{2}(?:\.\d+)?)""")

    fun parseDurationSeconds(line: String): Double? {
        val match = durationRegex.find(line) ?: return null
        return hmsToSeconds(match)
    }

    fun parseProgressSeconds(line: String): Double? {
        val match = progressRegex.find(line) ?: return null
        return hmsToSeconds(match)
    }

    private fun hmsToSeconds(match: MatchResult): Double? {
        return try {
            val h = match.groupValues[1].toDouble()
            val m = match.groupValues[2].toDouble()
            val s = match.groupValues[3].toDouble()
            h * 3600.0 + m * 60.0 + s
        } catch (_: NumberFormatException) {
            null
        }
    }
}
