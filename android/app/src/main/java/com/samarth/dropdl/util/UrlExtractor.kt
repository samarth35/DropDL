package com.samarth.dropdl.util

import java.net.URI

/**
 * Extracts and validates HTTP/HTTPS URLs from raw text or Android Share intents.
 */
object UrlExtractor {
    private val urlRegex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
    private val trailingPunctuation = charArrayOf('.', ',', ';', ':', '!', '?', ']', '>', '"', '\'')

    /**
     * Returns the first normalized http/https URL found in [rawText], or null if none is valid.
     */
    fun extractFirstUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = urlRegex.find(rawText.trim()) ?: return null
        var candidate = match.value
        while (candidate.isNotEmpty()) {
            val trimmed = candidate.trimEnd(*trailingPunctuation)
            if (trimmed != candidate) {
                candidate = trimmed
                continue
            }
            if (candidate.endsWith(")") && candidate.count { it == '(' } < candidate.count { it == ')' }) {
                candidate = candidate.dropLast(1)
                continue
            }
            break
        }
        return if (isValidHttpUrl(candidate)) candidate else null
    }

    /**
     * Checks whether [url] is a syntactically valid http or https URL with a host.
     */
    fun isValidHttpUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val uri = URI(url.trim())
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
