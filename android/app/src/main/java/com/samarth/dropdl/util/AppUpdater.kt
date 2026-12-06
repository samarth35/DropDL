package com.samarth.dropdl.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class AppUpdateInfo(
    val versionTag: String,
    val releaseNotes: String,
    val asset: ReleaseAsset
)

/**
 * Checks GitHub Releases for newer DropDL Android APKs and downloads/installs them in-app.
 */
object AppUpdater {
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/samarth35/DropDL/releases/latest"

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latestParts = parseVersionParts(latestTag)
        val currentParts = parseVersionParts(currentVersion)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }

    fun selectBestApkAsset(assets: List<ReleaseAsset>, supportedAbis: List<String>): ReleaseAsset? {
        val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apkAssets.isEmpty()) return null
        return when {
            "arm64-v8a" in supportedAbis ->
                apkAssets.firstOrNull { it.name.contains("arm64", ignoreCase = true) }
                    ?: apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
            "armeabi-v7a" in supportedAbis ->
                apkAssets.firstOrNull { it.name.contains("armeabi-v7a", ignoreCase = true) }
                    ?: apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
            else ->
                apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
        } ?: apkAssets.first()
    }

    fun checkLatestRelease(currentVersion: String, supportedAbis: List<String>): AppUpdateInfo? {
        val connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DropDL-Android/$currentVersion")
        }
        try {
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isBlank() || !isNewerVersion(tagName, currentVersion)) return null

            val assetsJson = json.optJSONArray("assets") ?: return null
            val assets = buildList {
                for (i in 0 until assetsJson.length()) {
                    val obj = assetsJson.optJSONObject(i) ?: continue
                    val name = obj.optString("name")
                    val url = obj.optString("browser_download_url")
                    if (name.isNotBlank() && url.isNotBlank()) {
                        add(ReleaseAsset(name = name, downloadUrl = url, sizeBytes = obj.optLong("size", 0L)))
                    }
                }
            }
            val chosen = selectBestApkAsset(assets, supportedAbis) ?: return null
            val notes = json.optString("body").trim()
            return AppUpdateInfo(versionTag = tagName, releaseNotes = notes, asset = chosen)
        } finally {
            connection.disconnect()
        }
    }

    fun downloadApk(
        context: Context,
        asset: ReleaseAsset,
        onProgress: (Float) -> Unit
    ): File {
        val updatesDir = File(context.cacheDir, "updates").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
        val safeName = asset.name.replace(Regex("""[^\w.\-]+"""), "_")
        val targetFile = File(updatesDir, safeName)

        val connection = (URL(asset.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "DropDL-Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Download failed (HTTP ${connection.responseCode})")
            }
            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: asset.sizeBytes
            var downloaded = 0L
            connection.inputStream.use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress(((downloaded.toDouble() / totalBytes) * 100.0).toFloat().coerceIn(0f, 100f))
                        }
                    }
                }
            }
            onProgress(100f)
            return targetFile
        } finally {
            connection.disconnect()
        }
    }

    fun createInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
