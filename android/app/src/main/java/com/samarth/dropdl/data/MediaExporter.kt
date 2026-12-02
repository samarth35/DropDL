package com.samarth.dropdl.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.samarth.dropdl.util.DownloadMode
import java.io.File

data class ExportedMedia(
    val uri: Uri,
    val fileName: String,
    val mimeType: String
)

/**
 * Exports downloaded media files from app cache into Android's public MediaStore
 * so they appear immediately in Gallery, Music, and Files apps.
 */
object MediaExporter {

    private val mediaExtensions = setOf(
        "mp4", "mkv", "webm", "mov", "avi", "m4v",
        "mp3", "m4a", "opus", "wav", "ogg", "aac", "flac"
    )

    private val subtitleExtensions = setOf(
        "vtt", "srt", "ass", "lrc", "ttml"
    )

    fun findPrimaryMediaFile(jobDir: File): File? {
        return jobDir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in mediaExtensions && !it.name.endsWith(".part") }
            ?.maxByOrNull { it.length() }
    }

    fun findSubtitleFiles(jobDir: File): List<File> {
        return jobDir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in subtitleExtensions }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    fun exportMedia(context: Context, sourceFile: File, mode: DownloadMode): ExportedMedia {
        val mimeType = resolveMimeType(sourceFile, mode)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportWithMediaStore(context, sourceFile, mode, mimeType)
        } else {
            exportLegacy(context, sourceFile, mode, mimeType)
        }
    }

    fun exportSubtitle(context: Context, sourceFile: File) {
        val mimeType = if (sourceFile.extension.equals("vtt", ignoreCase = true)) {
            "text/vtt"
        } else {
            "text/plain"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/DropDL")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                }
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DropDL")
            if (dir.exists() || dir.mkdirs()) {
                val dest = uniqueTargetFile(dir, sourceFile.name)
                sourceFile.copyTo(dest, overwrite = false)
            }
        }
    }

    private fun exportWithMediaStore(
        context: Context,
        sourceFile: File,
        mode: DownloadMode,
        mimeType: String
    ): ExportedMedia {
        val resolver = context.contentResolver
        val isAudio = mode == DownloadMode.AUDIO
        val collection = if (isAudio) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relativeDir = if (isAudio) {
            "${Environment.DIRECTORY_MUSIC}/DropDL"
        } else {
            "${Environment.DIRECTORY_MOVIES}/DropDL"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, sourceFile.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Could not create media file in device storage.")

        try {
            resolver.openOutputStream(itemUri)?.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not open output stream for device storage.")

            val finishedValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, finishedValues, null, null)
            return ExportedMedia(uri = itemUri, fileName = sourceFile.name, mimeType = mimeType)
        } catch (exc: Exception) {
            resolver.delete(itemUri, null, null)
            throw exc
        }
    }

    @Suppress("DEPRECATION")
    private fun exportLegacy(
        context: Context,
        sourceFile: File,
        mode: DownloadMode,
        mimeType: String
    ): ExportedMedia {
        val baseDir = if (mode == DownloadMode.AUDIO) {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        } else {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        }
        val targetDir = File(baseDir, "DropDL")
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw IllegalStateException("Storage permission is needed to save to ${targetDir.name}.")
        }
        val destFile = uniqueTargetFile(targetDir, sourceFile.name)
        sourceFile.copyTo(destFile, overwrite = false)
        MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), arrayOf(mimeType), null)
        return ExportedMedia(uri = Uri.fromFile(destFile), fileName = destFile.name, mimeType = mimeType)
    }

    private fun uniqueTargetFile(dir: File, desiredName: String): File {
        val candidate = File(dir, desiredName)
        if (!candidate.exists()) return candidate
        val dot = desiredName.lastIndexOf('.')
        val stem = if (dot > 0) desiredName.substring(0, dot) else desiredName
        val ext = if (dot > 0) desiredName.substring(dot) else ""
        var index = 1
        while (true) {
            val next = File(dir, "$stem ($index)$ext")
            if (!next.exists()) return next
            index++
        }
    }

    private fun resolveMimeType(file: File, mode: DownloadMode): String {
        val ext = file.extension.lowercase()
        val fromMap = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!fromMap.isNullOrBlank()) return fromMap
        return if (mode == DownloadMode.AUDIO) "audio/mpeg" else "video/mp4"
    }
}
