package com.example

import com.example.ui.screens.HirayaYouTubeEmbedProxy
import com.example.ui.screens.buildYouTubeEmbedHtml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeWatchTogetherTest {

    @Test
    fun hideYouTubeChromeCss_doesNotIncludeBroadSelectorsThatCollapseVideoContainer() {
        val css = HirayaYouTubeEmbedProxy.HIDE_YOUTUBE_CHROME_CSS
        val lines = css.lines().map { it.trim() }

        assertFalse(
            "Must not hide direct children of .html5-video-player with wildcard selector",
            lines.any { it.startsWith(".html5-video-player > *:not(.html5-video-container)") }
        )
        assertFalse(
            "Must not match #movie_player aria-label='YouTube Video Player'",
            lines.any { it == """[aria-label*="YouTube" i],""" || it == """[aria-label*="YouTube" i]""" }
        )
        assertFalse(
            "Must not use bare element/wildcard selectors",
            lines.any { it in setOf("button,", "a,", "[role=\"button\"],", "svg,", "[class*=\"caption\"],") }
        )
    }

    @Test
    fun hideYouTubeChromeCss_enforcesVisibleNonZeroVideoSurfaceAndHidesChrome() {
        val css = HirayaYouTubeEmbedProxy.HIDE_YOUTUBE_CHROME_CSS

        assertTrue(css.contains("#movie_player"))
        assertTrue(css.contains(".html5-video-player"))
        assertTrue(css.contains(".html5-video-container"))
        assertTrue(css.contains("video.html5-main-video"))
        assertTrue(css.contains("display: block !important;"))
        assertTrue(css.contains("opacity: 1 !important;"))
        assertTrue(css.contains("visibility: visible !important;"))
        assertTrue(css.contains("width: 100% !important;"))
        assertTrue(css.contains("height: 100% !important;"))
        assertTrue(css.contains("object-fit: contain !important;"))

        // Chrome and subtitles remain hidden
        assertTrue(css.contains(".ytp-chrome-top"))
        assertTrue(css.contains(".ytp-chrome-bottom"))
        assertTrue(css.contains(".ytp-watermark"))
        assertTrue(css.contains(".ytp-youtube-button"))
        assertTrue(css.contains(".ytp-caption-window-container"))
        assertTrue(css.contains("video::cue"))
    }

    @Test
    fun injectCleanCssIntoHtml_appliesCspStyleNonceBeforeClosingHead() {
        val sampleHtml = "<html><head><title>YouTube</title></head><body><div id=\"movie_player\"></div></body></html>"
        val csp = "default-src 'self'; style-src 'nonce-AbCdEf12345' https://www.youtube.com"

        val result = HirayaYouTubeEmbedProxy.injectCleanCssIntoHtml(sampleHtml, csp)

        assertEquals("AbCdEf12345", result.chosenNonce)
        assertTrue(result.html.contains("""<style id="hiraya-clean-yt-css" nonce="AbCdEf12345">"""))
        assertTrue(result.html.indexOf("hiraya-clean-yt-css") < result.html.indexOf("</head>"))
    }

    @Test
    fun buildYouTubeEmbedHtml_registersApiCallbackBeforeIframeApiScriptAndDisablesCaptions() {
        val html = buildYouTubeEmbedHtml(
            videoId = "dQw4w9WgXcQ",
            startSec = 12,
            shouldPlay = true,
            appOrigin = "https://com.aistudio.hirayalive.kmxqzp"
        )

        val callbackIdx = html.indexOf("window.onYouTubeIframeAPIReady = initHirayaYtPlayer;")
        val apiScriptIdx = html.indexOf("""src="https://www.youtube.com/iframe_api"""")
        assertTrue("Callback must be registered before iframe_api loads", callbackIdx in 0 until apiScriptIdx)
        assertTrue(html.contains("if (window.YT && typeof window.YT.Player === 'function')"))
        assertTrue(html.contains("cc_load_policy=0"))
        assertTrue(html.contains("controls=0"))
        assertTrue(html.contains("playsinline=1"))
        assertTrue(html.contains("enablejsapi=1"))
        assertTrue(html.contains("iv_load_policy=3"))
        assertTrue(html.contains("fs=0"))
        assertTrue(html.contains("disableCaptions"))
        assertTrue(html.contains("AndroidYtBridge"))
        assertTrue(html.contains("window.addEventListener('pagehide', stopPoll);"))
        assertTrue(html.contains("window.addEventListener('beforeunload', stopPoll);"))
    }
}
