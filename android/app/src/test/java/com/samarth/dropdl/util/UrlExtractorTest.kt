package com.samarth.dropdl.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlExtractorTest {

    @Test
    fun extractsUrlFromSharedMessageText() {
        val shared = "Check out this recipe video! https://youtu.be/dQw4w9WgXcQ?si=abc123."
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ?si=abc123",
            UrlExtractor.extractFirstUrl(shared)
        )
    }

    @Test
    fun extractsBalancedParenthesesInUrl() {
        val raw = "https://en.wikipedia.org/wiki/Python_(programming_language)"
        assertEquals(raw, UrlExtractor.extractFirstUrl(raw))
    }

    @Test
    fun returnsNullForBlankOrNonHttpText() {
        assertNull(UrlExtractor.extractFirstUrl(""))
        assertNull(UrlExtractor.extractFirstUrl("hello world"))
        assertNull(UrlExtractor.extractFirstUrl("file:///sdcard/video.mp4"))
    }

    @Test
    fun validatesHttpUrls() {
        assertTrue(UrlExtractor.isValidHttpUrl("https://www.youtube.com/watch?v=abc"))
        assertFalse(UrlExtractor.isValidHttpUrl("not a url"))
        assertFalse(UrlExtractor.isValidHttpUrl("ftp://example.com/file.mp4"))
    }
}
