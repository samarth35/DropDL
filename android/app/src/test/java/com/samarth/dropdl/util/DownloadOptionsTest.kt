package com.samarth.dropdl.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadOptionsTest {

    @Test
    fun parsesSecondsMinutesAndHours() {
        assertEquals(90.0, DownloadOptions.parseTimestampSeconds("90")!!, 0.001)
        assertEquals(90.0, DownloadOptions.parseTimestampSeconds("01:30")!!, 0.001)
        assertEquals(3750.0, DownloadOptions.parseTimestampSeconds("1:02:30")!!, 0.001)
        assertNull(DownloadOptions.parseTimestampSeconds(""))
        assertNull(DownloadOptions.parseTimestampSeconds("01:75"))
        assertNull(DownloadOptions.parseTimestampSeconds("abc"))
    }

    @Test
    fun validatesTrimRanges() {
        val valid = DownloadConfig(
            url = "https://youtu.be/abc",
            trimEnabled = true,
            startTimeInput = "00:10",
            endTimeInput = "00:45"
        )
        assertNull(DownloadOptions.validateTrimRange(valid))

        val inverted = valid.copy(startTimeInput = "01:00", endTimeInput = "00:30")
        assertNotNull(DownloadOptions.validateTrimRange(inverted))

        val missingEnd = valid.copy(endTimeInput = "")
        assertNotNull(DownloadOptions.validateTrimRange(missingEnd))
    }

    @Test
    fun buildsFormatSelectorsForVideoAudioAndGif() {
        assertEquals("bestaudio/best", DownloadOptions.buildFormatString(DownloadMode.AUDIO, VideoQuality.BEST))
        val hd = DownloadOptions.buildFormatString(DownloadMode.VIDEO, VideoQuality.P720)
        assertTrue(hd.contains("height<=720"))
        val gif = DownloadOptions.buildFormatString(DownloadMode.GIF, VideoQuality.P2160)
        assertTrue(gif.contains("height<=720"))
        val muted = DownloadOptions.buildFormatString(DownloadMode.VIDEO, VideoQuality.P1080, muteVideo = true)
        assertTrue(muted.startsWith("bestvideo[height<=1080]"))
    }

    @Test
    fun tokenizesCustomArgsRespectingQuotes() {
        val tokens = DownloadOptions.tokenizeCustomArgs("--geo-bypass --cookies-from-browser \"chrome:Profile 1\" --retries 5")
        assertEquals(
            listOf("--geo-bypass", "--cookies-from-browser", "chrome:Profile 1", "--retries", "5"),
            tokens
        )
        assertTrue(DownloadOptions.tokenizeCustomArgs("   ").isEmpty())
    }

    @Test
    fun formatsDurationCleanly() {
        assertEquals("", DownloadOptions.formatDuration(0))
        assertEquals("3:05", DownloadOptions.formatDuration(185))
        assertEquals("1:02:03", DownloadOptions.formatDuration(3723))
    }
}
