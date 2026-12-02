package com.samarth.dropdl.data

import android.content.Context
import com.samarth.dropdl.util.DownloadMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class RecordStatus {
    COMPLETE,
    ERROR,
    CANCELLED
}

data class DownloadRecord(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    val mode: DownloadMode,
    val fileName: String?,
    val contentUri: String?,
    val mimeType: String?,
    val status: RecordStatus,
    val error: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Persists download history locally as JSON inside app-private filesDir.
 */
class DownloadHistoryStore(private val context: Context) {
    private val historyFile: File
        get() = File(context.filesDir, "history.json")

    @Synchronized
    fun load(): List<DownloadRecord> {
        val file = historyFile
        if (!file.isFile) return emptyList()
        return try {
            val array = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val url = obj.optString("url")
                    if (id.isBlank() || url.isBlank()) continue
                    val mode = runCatching { DownloadMode.valueOf(obj.optString("mode")) }
                        .getOrDefault(DownloadMode.VIDEO)
                    val status = runCatching { RecordStatus.valueOf(obj.optString("status")) }
                        .getOrDefault(RecordStatus.ERROR)
                    add(
                        DownloadRecord(
                            id = id,
                            url = url,
                            title = obj.optString("title").ifBlank { "Downloaded media" },
                            thumbnailUrl = obj.optString("thumbnailUrl").ifBlank { null },
                            mode = mode,
                            fileName = obj.optString("fileName").ifBlank { null },
                            contentUri = obj.optString("contentUri").ifBlank { null },
                            mimeType = obj.optString("mimeType").ifBlank { null },
                            status = status,
                            error = obj.optString("error").ifBlank { null },
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun save(records: List<DownloadRecord>) {
        val trimmed = records.sortedByDescending { it.createdAt }.take(100)
        val array = JSONArray()
        for (record in trimmed) {
            array.put(
                JSONObject().apply {
                    put("id", record.id)
                    put("url", record.url)
                    put("title", record.title)
                    put("thumbnailUrl", record.thumbnailUrl ?: "")
                    put("mode", record.mode.name)
                    put("fileName", record.fileName ?: "")
                    put("contentUri", record.contentUri ?: "")
                    put("mimeType", record.mimeType ?: "")
                    put("status", record.status.name)
                    put("error", record.error ?: "")
                    put("createdAt", record.createdAt)
                }
            )
        }
        val tmp = File(context.filesDir, "history.json.tmp")
        tmp.writeText(array.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(historyFile)) {
            historyFile.writeText(array.toString(), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
