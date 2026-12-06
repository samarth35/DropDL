package com.samarth.dropdl.util

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class DirectMediaInfo(
    val mediaUrl: String,
    val title: String,
    val uploader: String?,
    val thumbnailUrl: String?,
    val isGif: Boolean
)

data class DirectDownloadedMedia(
    val file: File,
    val title: String,
    val thumbnailUrl: String?
)

/**
 * Resolves and downloads GIFs and social media clips when yt-dlp rejects /photo/1 X links,
 * Tenor/Giphy pages, or direct .gif URLs.
 */
object DirectMediaFetcher {
    private val xStatusRegex = Regex(
        """^https?://(?:www\.|mobile\.)?(?:x\.com|twitter\.com|fxtwitter\.com|vxtwitter\.com)/([^/]+)/status/(\d+)""",
        RegexOption.IGNORE_CASE
    )
    private val xTrailingMediaRegex = Regex(
        """^(https?://(?:www\.|mobile\.)?(?:x\.com|twitter\.com)/[^/]+/status/\d+)/(?:photo|video)/\d+.*$""",
        RegexOption.IGNORE_CASE
    )
    private val directGifHosts = setOf(
        "tenor.com", "media.tenor.com",
        "giphy.com", "media.giphy.com", "i.giphy.com"
    )

    fun normalizeSocialUrl(url: String): String {
        val trimmed = url.trim()
        val match = xTrailingMediaRegex.find(trimmed)
        return match?.groupValues?.getOrNull(1) ?: trimmed
    }

    fun parseXStatusId(url: String): Pair<String, String>? {
        val match = xStatusRegex.find(url.trim()) ?: return null
        val user = match.groupValues[1]
        val id = match.groupValues[2]
        return user to id
    }

    fun isLikelyDirectOrGifHost(url: String): Boolean {
        return try {
            val uri = URI(url.trim())
            val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
            val path = uri.path?.lowercase().orEmpty()
            path.endsWith(".gif") || host in directGifHosts || parseXStatusId(url) != null
        } catch (_: Exception) {
            false
        }
    }

    fun extractFxTwitterMedia(jsonBody: String): DirectMediaInfo? {
        return try {
            val root = JSONObject(jsonBody)
            val tweet = root.optJSONObject("tweet") ?: return null
            val media = tweet.optJSONObject("media") ?: return null
            val videos = media.optJSONArray("videos") ?: media.optJSONArray("all") ?: return null
            if (videos.length() == 0) return null

            var chosen: JSONObject? = null
            for (i in 0 until videos.length()) {
                val item = videos.optJSONObject(i) ?: continue
                val itemUrl = item.optString("url")
                val itemType = item.optString("type")
                if (itemUrl.isNotBlank() && (itemType == "gif" || itemType == "video" || itemUrl.contains(".mp4"))) {
                    chosen = item
                    break
                }
            }
            if (chosen == null) return null

            val mediaUrl = chosen.optString("url").takeIf { it.isNotBlank() } ?: return null
            val thumb = chosen.optString("thumbnail_url").takeIf { it.isNotBlank() }
            val author = tweet.optJSONObject("author")
            val screenName = author?.optString("screen_name")?.takeIf { it.isNotBlank() }
            val rawText = tweet.optString("text").replace(Regex("""\s+"""), " ").trim()
            val title = rawText.ifBlank {
                if (screenName != null) "@$screenName GIF" else "X Media"
            }.take(100)

            DirectMediaInfo(
                mediaUrl = mediaUrl,
                title = title,
                uploader = screenName?.let { "@$it" },
                thumbnailUrl = thumb,
                isGif = chosen.optString("type").equals("gif", ignoreCase = true)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun extractMediaUrlFromHtml(html: String): String? {
        val patterns = listOf(
            Regex("""<meta[^>]+property=["']og:video:secure_url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:video:secure_url["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+property=["']og:video["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:video["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+\.gif(?:\?[^"']*)?)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+\.gif(?:\?[^"']*)?)["'][^>]+property=["']og:image["']""", RegexOption.IGNORE_CASE),
            Regex(""""contentUrl"\s*:\s*"(https?://[^"]+\.(?:gif|mp4)[^"]*)"""", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            val match = regex.find(html) ?: continue
            val candidate = match.groupValues[1].replace("\\/", "/").replace("&amp;", "&").trim()
            if (UrlExtractor.isValidHttpUrl(candidate)) return candidate
        }
        return null
    }

    fun fetchXMediaInfo(url: String): DirectMediaInfo? {
        val (user, statusId) = parseXStatusId(url) ?: return null
        val apiUrl = "https://api.fxtwitter.com/$user/status/$statusId"
        val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "DropDL-Android/1.4")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) null
            else {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                extractFxTwitterMedia(body)
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    fun fetchDirectMedia(url: String, jobDir: File): DirectDownloadedMedia? {
        val xInfo = fetchXMediaInfo(url)
        if (xInfo != null) {
            val downloaded = downloadUrlToDir(xInfo.mediaUrl, jobDir, "x_media") ?: return null
            return DirectDownloadedMedia(
                file = downloaded,
                title = xInfo.title,
                thumbnailUrl = xInfo.thumbnailUrl
            )
        }

        val normalized = normalizeSocialUrl(url)
        val connection = (URL(normalized).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
        }
        try {
            if (connection.responseCode !in 200..299) return null
            val contentType = connection.contentType.orEmpty().lowercase()
            val finalUrl = connection.url?.toString() ?: normalized

            if (contentType.contains("image/gif") || contentType.startsWith("video/") || finalUrl.lowercase().substringBefore('?').endsWith(".gif")) {
                val ext = when {
                    contentType.contains("image/gif") || finalUrl.lowercase().substringBefore('?').endsWith(".gif") -> "gif"
                    contentType.contains("webm") -> "webm"
                    else -> "mp4"
                }
                val outFile = File(jobDir, "direct_media.$ext")
                connection.inputStream.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (outFile.length() == 0L) {
                    outFile.delete()
                    return null
                }
                val fallbackTitle = URI(finalUrl).path?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "GIF" } ?: "GIF"
                return DirectDownloadedMedia(file = outFile, title = fallbackTitle, thumbnailUrl = null)
            }

            if (contentType.contains("text/html") || contentType.isBlank()) {
                val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val buf = CharArray(256 * 1024)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) else ""
                }
                val extractedUrl = extractMediaUrlFromHtml(html) ?: return null
                val downloaded = downloadUrlToDir(extractedUrl, jobDir, "extracted_media") ?: return null
                return DirectDownloadedMedia(file = downloaded, title = "Animated GIF", thumbnailUrl = null)
            }
            return null
        } catch (_: Exception) {
            return null
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadUrlToDir(mediaUrl: String, jobDir: File, baseName: String): File? {
        val connection = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val contentType = connection.contentType.orEmpty().lowercase()
            val cleanPath = mediaUrl.substringBefore('?').lowercase()
            val ext = when {
                contentType.contains("image/gif") || cleanPath.endsWith(".gif") -> "gif"
                contentType.contains("webm") || cleanPath.endsWith(".webm") -> "webm"
                else -> "mp4"
            }
            val outFile = File(jobDir, "$baseName.$ext")
            connection.inputStream.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (outFile.length() > 0L) outFile else {
                outFile.delete()
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
