package com.samarth.dropdl.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectMediaFetcherTest {

    @Test
    fun normalizesXStatusPhotoAndVideoUrls() {
        val raw = "https://x.com/miensha00/status/2119869530327732250/photo/1"
        assertEquals(
            "https://x.com/miensha00/status/2119869530327732250",
            DirectMediaFetcher.normalizeSocialUrl(raw)
        )
        assertEquals(
            "miensha00" to "2119869530327732250",
            DirectMediaFetcher.parseXStatusId(raw)
        )
        assertTrue(DirectMediaFetcher.isLikelyDirectOrGifHost(raw))
    }

    @Test
    fun parsesFxTwitterGifPayload() {
        val sampleJson = """
            {
              "code": 200,
              "tweet": {
                "text": "Sticker GIF test",
                "author": { "screen_name": "miensha00" },
                "media": {
                  "videos": [
                    {
                      "url": "https://video.twimg.com/tweet_video/HWtKGOmWcAASIza.mp4",
                      "thumbnail_url": "https://pbs.twimg.com/tweet_video_thumb/HWtKGOmWcAASIza.jpg",
                      "type": "gif"
                    }
                  ]
                }
              }
            }
        """.trimIndent()
        val info = DirectMediaFetcher.extractFxTwitterMedia(sampleJson)
        assertNotNull(info)
        assertEquals("https://video.twimg.com/tweet_video/HWtKGOmWcAASIza.mp4", info!!.mediaUrl)
        assertEquals("@miensha00", info.uploader)
        assertTrue(info.isGif)
    }

    @Test
    fun extractsOpenGraphMediaFromTenorAndGiphyHtml() {
        val tenorHtml = """
            <html><head>
              <meta property="og:video:secure_url" content="https://media.tenor.com/abc123/funny.mp4" />
            </head></html>
        """.trimIndent()
        assertEquals(
            "https://media.tenor.com/abc123/funny.mp4",
            DirectMediaFetcher.extractMediaUrlFromHtml(tenorHtml)
        )

        val gifHtml = """
            <html><head>
              <meta property="og:image" content="https://media.giphy.com/media/xyz/giphy.gif" />
            </head></html>
        """.trimIndent()
        assertEquals(
            "https://media.giphy.com/media/xyz/giphy.gif",
            DirectMediaFetcher.extractMediaUrlFromHtml(gifHtml)
        )

        assertNull(DirectMediaFetcher.extractMediaUrlFromHtml("<html><body>no media</body></html>"))
    }
}
