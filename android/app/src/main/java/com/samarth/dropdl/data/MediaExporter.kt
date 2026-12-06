package com.samarth.dropdl.data

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ExportedMedia(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)

sealed class DeleteFileResult {
    data object Deleted : DeleteFileResult()
    data object NotFound : DeleteFileResult()
    data class NeedsPermission(val intentSender: IntentSender) : DeleteFileResult()
    data class Failed(val message: String) : DeleteFileResult()
}

/**
 * Exports downloaded or FFmpeg-processed media files into Android's public MediaStore
 * and supports real deletion from device storage.
 */
object MediaExporter {

    private val videoExtensions = setOf("mp4", "mkv", "webm", "mov", "avi", "m4v")
    private val audioExtensions = setOf("mp3", "m4a", "opus", "wav", "ogg", "aac", "flac")
    private val imageExtensions = setOf("gif", "jpg", "jpeg", "png", "webp", "bmp")
    private val mediaExtensions = videoExtensions + audioExtensions + imageExtensions

    private val subtitleExtensions = setOf("vtt", "srt", "ass", "lrc", "ttml")

    fun findPrimaryMediaFile(jobDir: File): File? {
        return findAllMediaFiles(jobDir).maxByOrNull { it.length() }
    }

    fun findAllMediaFiles(jobDir: File): List<File> {
        return jobDir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in mediaExtensions && !it.name.endsWith(".part") }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
    }

    fun findSubtitleFiles(jobDir: File): List<File> {
        return jobDir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in subtitleExtensions }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    fun inferCategory(file: File): MediaCategory {
        val ext = file.extension.lowercase()
        return when {
            ext == "gif" -> MediaCategory.GIF
            ext in imageExtensions -> MediaCategory.IMAGE
            ext in audioExtensions -> MediaCategory.AUDIO
            else -> MediaCategory.VIDEO
        }
    }

    fun exportMedia(context: Context, sourceFile: File, category: MediaCategory = inferCategory(sourceFile)): ExportedMedia {
        val mimeType = resolveMimeType(sourceFile, category)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportWithMediaStore(context, sourceFile, category, mimeType)
        } else {
            exportLegacy(context, sourceFile, category, mimeType)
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

    fun saveThumbnailFromUrl(context: Context, thumbnailUrl: String, title: String): ExportedMedia {
        val cleanTitle = title
            .replace(Regex("""[^\w\- ]+"""), "")
            .trim()
            .ifBlank { "thumbnail" }
            .take(60)
        val tmpFile = File(context.cacheDir, "thumb_${System.currentTimeMillis()}.jpg")
        try {
            val connection = (URL(thumbnailUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
            }
            connection.inputStream.use { input ->
                tmpFile.outputStream().use { output -> input.copyTo(output) }
            }
            val ext = when {
                connection.contentType?.contains("webp", ignoreCase = true) == true -> "webp"
                connection.contentType?.contains("png", ignoreCase = true) == true -> "png"
                else -> "jpg"
            }
            val namedFile = File(context.cacheDir, "$cleanTitle.$ext")
            tmpFile.renameTo(namedFile)
            return try {
                exportMedia(context, namedFile, MediaCategory.IMAGE)
            } finally {
                namedFile.delete()
            }
        } finally {
            tmpFile.delete()
        }
    }

    /**
     * Actually deletes the exported media file from Android storage (MediaStore or File).
     */
    fun deleteExportedFile(context: Context, uriString: String?): DeleteFileResult {
        if (uriString.isNullOrBlank()) return DeleteFileResult.NotFound
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return DeleteFileResult.NotFound
        return when (uri.scheme) {
            "content" -> {
                try {
                    val deletedRows = context.contentResolver.delete(uri, null, null)
                    if (deletedRows > 0) DeleteFileResult.Deleted else DeleteFileResult.NotFound
                } catch (sec: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                        DeleteFileResult.NeedsPermission(sec.userAction.actionIntent.intentSender)
                    } else {
                        DeleteFileResult.Failed(sec.message ?: "Permission denied when deleting file.")
                    }
                } catch (exc: Exception) {
                    DeleteFileResult.Failed(exc.message ?: "Could not delete file.")
                }
            }
            "file" -> {
                val path = uri.path ?: return DeleteFileResult.NotFound
                val file = File(path)
                if (!file.exists()) {
                    DeleteFileResult.NotFound
                } else if (file.delete()) {
                    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
                    DeleteFileResult.Deleted
                } else {
                    DeleteFileResult.Failed("Could not delete file from storage.")
                }
            }
            else -> DeleteFileResult.NotFound
        }
    }

    private fun exportWithMediaStore(
        context: Context,
        sourceFile: File,
        category: MediaCategory,
        mimeType: String
    ): ExportedMedia {
        val resolver = context.contentResolver
        val collection = when (category) {
            MediaCategory.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            MediaCategory.GIF, MediaCategory.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            MediaCategory.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relativeDir = when (category) {
            MediaCategory.AUDIO -> "${Environment.DIRECTORY_MUSIC}/DropDL"
            MediaCategory.GIF, MediaCategory.IMAGE -> "${Environment.DIRECTORY_PICTURES}/DropDL"
            MediaCategory.VIDEO -> "${Environment.DIRECTORY_MOVIES}/DropDL"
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
            return ExportedMedia(
                uri = itemUri,
                fileName = sourceFile.name,
                mimeType = mimeType,
                sizeBytes = sourceFile.length()
            )
        } catch (exc: Exception) {
            resolver.delete(itemUri, null, null)
            throw exc
        }
    }

    @Suppress("DEPRECATION")
    private fun exportLegacy(
        context: Context,
        sourceFile: File,
        category: MediaCategory,
        mimeType: String
    ): ExportedMedia {
        val baseDir = when (category) {
            MediaCategory.AUDIO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            MediaCategory.GIF, MediaCategory.IMAGE -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            MediaCategory.VIDEO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        }
        val targetDir = File(baseDir, "DropDL")
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw IllegalStateException("Storage permission is needed to save to ${targetDir.name}.")
        }
        val destFile = uniqueTargetFile(targetDir, sourceFile.name)
        sourceFile.copyTo(destFile, overwrite = false)
        MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), arrayOf(mimeType), null)
        return ExportedMedia(
            uri = Uri.fromFile(destFile),
            fileName = destFile.name,
            mimeType = mimeType,
            sizeBytes = destFile.length()
        )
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

    private fun resolveMimeType(file: File, category: MediaCategory): String {
        val ext = file.extension.lowercase()
        if (ext == "gif") return "image/gif"
        val fromMap = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!fromMap.isNullOrBlank()) return fromMap
        return when (category) {
            MediaCategory.AUDIO -> "audio/mpeg"
            MediaCategory.GIF -> "image/gif"
            MediaCategory.IMAGE -> "image/jpeg"
            MediaCategory.VIDEO -> "video/mp4"
        }
    }
}
