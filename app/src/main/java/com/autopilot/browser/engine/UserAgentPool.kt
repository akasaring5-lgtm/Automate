package com.autopilot.browser.engine

import com.autopilot.browser.data.BrowserEnv
import kotlin.random.Random

object UserAgentPool {

    private val mobileAgents = listOf(
        "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; CPH2449) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; 23117RA68G) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.81 Mobile Safari/537.36",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 17_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Mobile/15E148 Safari/604.1",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/131.0.6778.73 Mobile/15E148 Safari/604.1"
    )

    private val desktopAgents = listOf(
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Windows NT 11.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    )

    fun pickUserAgent(env: BrowserEnv, tabIndex: Int): Pair<String, Boolean> {
        val isDesktop = when (env) {
            BrowserEnv.MOBILE -> false
            BrowserEnv.DESKTOP -> true
            BrowserEnv.MIXED_AUTO -> (tabIndex % 2 == 1) || Random.nextBoolean()
        }
        val ua = if (isDesktop) {
            desktopAgents[(tabIndex + Random.nextInt(desktopAgents.size)) % desktopAgents.size]
        } else {
            mobileAgents[(tabIndex + Random.nextInt(mobileAgents.size)) % mobileAgents.size]
        }
        return Pair(ua, isDesktop)
    }

    fun getStealthScript(isDesktop: Boolean): String {
        val width = if (isDesktop) listOf(1366, 1440, 1920).random() else listOf(360, 390, 412).random()
        val height = if (isDesktop) listOf(768, 900, 1080).random() else listOf(800, 844, 915).random()
        return """
            (function() {
                try {
                    Object.defineProperty(navigator, 'webdriver', { get: () => false });
                    Object.defineProperty(navigator, 'languages', { get: () => ['en-US', 'en'] });
                    Object.defineProperty(screen, 'width', { get: () => $width });
                    Object.defineProperty(screen, 'height', { get: () => $height });
                } catch(e) {}
            })();
        """.trimIndent()
    }
}
