package com.autopilot.browser.engine

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.autopilot.browser.data.*
import com.autopilot.browser.vpn.ProxyRotationEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

object MultiTabEngine {

    private val _stats = MutableStateFlow(LiveStats())
    val stats: StateFlow<LiveStats> = _stats

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _activeWebViews = MutableStateFlow<List<WebView>>(emptyList())
    val activeWebViews: StateFlow<List<WebView>> = _activeWebViews

    private var engineJob: Job? = null
    private var ipTimerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    @SuppressLint("SetJavaScriptEnabled")
    fun startAutomation(context: Context, config: AutomationConfig) {
        stopAutomation()
        if (config.urls.isEmpty()) return

        _isRunning.value = true
        _stats.value = LiveStats(activeTabs = config.tabCount)

        rotateIpAndClean(config.clearCookiesOnRotate)

        val tabs = (0 until config.tabCount).map { index ->
            val (ua, isDesktop) = UserAgentPool.pickUserAgent(config.browserEnv, index)
            WebView(context.applicationContext).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    userAgentString = ua
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.evaluateJavascript(UserAgentPool.getStealthScript(isDesktop), null)
                        if (config.mode == AutomationMode.CUSTOM_JS && config.customJs.isNotBlank()) {
                            view?.evaluateJavascript(config.customJs, null)
                        }
                    }
                }
                val targetUrl = config.urls[index % config.urls.size].let {
                    if (it.startsWith("http")) it else "https://$it"
                }
                loadUrl(targetUrl)
            }
        }
        _activeWebViews.value = tabs

        if (config.ipRotateMode.seconds > 0) {
            ipTimerJob = scope.launch {
                while (isActive && _isRunning.value) {
                    delay(config.ipRotateMode.seconds * 1000L)
                    rotateIpAndClean(config.clearCookiesOnRotate)
                }
            }
        }

        engineJob = scope.launch {
            var elapsedSinceRefresh = 0
            while (isActive && _isRunning.value) {
                val jitter = if (config.humanTiming) Random.nextLong(-800L, 1200L) else 0L
                val stepDelayMs = (config.scrollSec * 1000L + jitter).coerceAtLeast(2000L)
                delay(stepDelayMs)
                elapsedSinceRefresh += (stepDelayMs / 1000L).toInt()

                _activeWebViews.value.forEachIndexed { idx, webView ->
                    runTabAction(webView, config, idx)
                }

                if (elapsedSinceRefresh >= config.refreshSec) {
                    elapsedSinceRefresh = 0
                    if (config.ipRotateMode == IpRotateMode.PER_REFRESH) {
                        rotateIpAndClean(config.clearCookiesOnRotate)
                    }
                    _activeWebViews.value.forEachIndexed { idx, webView ->
                        val (newUa, _) = UserAgentPool.pickUserAgent(config.browserEnv, idx + Random.nextInt(10))
                        webView.settings.userAgentString = newUa
                        webView.reload()
                    }
                    _stats.value = _stats.value.copy(
                        totalRefreshes = _stats.value.totalRefreshes + _activeWebViews.value.size
                    )
                }
            }
        }
    }

    private fun runTabAction(webView: WebView, config: AutomationConfig, tabIdx: Int) {
        when (config.mode) {
            AutomationMode.WORKFLOW -> {
                config.workflowSteps.forEach { step ->
                    when (step.type) {
                        StepType.DISMISS_BANNERS -> webView.evaluateJavascript(
                            "document.querySelectorAll('[class*=close],[class*=dismiss],[id*=accept]').forEach(e=>e.click());",
                            null
                        )
                        StepType.SCROLL_PERCENT -> {
                            val pct = step.value.toIntOrNull() ?: 50
                            webView.evaluateJavascript(
                                "window.scrollTo({top: document.body.scrollHeight * ($pct/100), behavior: 'smooth'});",
                                null
                            )
                            incrementScroll()
                        }
                        StepType.SMART_AUTO_CLICK -> triggerSmartClick(webView)
                        StepType.TYPE_SEARCH -> {
                            val q = step.value.replace("'", "\\'")
                            webView.evaluateJavascript(
                                "var inp=document.querySelector('input[type=search],input[name=q]'); if(inp){inp.value='$q';}",
                                null
                            )
                        }
                        StepType.PRESS_ENTER -> webView.evaluateJavascript(
                            "var f=document.querySelector('form'); if(f) f.submit();",
                            null
                        )
                        else -> {}
                    }
                }
            }
            else -> {
                val randomScroll = Random.nextInt(250, 900)
                webView.evaluateJavascript("window.scrollBy({top: $randomScroll, behavior: 'smooth'});", null)
                incrementScroll()
                if (config.smartAutoClick && Random.nextInt(100) < 35) {
                    triggerSmartClick(webView)
                }
            }
        }
    }

    private fun triggerSmartClick(webView: WebView) {
        val js = """
            (function(){
                var links = Array.from(document.querySelectorAll('a[href], button')).filter(el => {
                    var r = el.getBoundingClientRect();
                    return r.width > 20 && r.height > 15 && r.top >= 0 && r.top <= window.innerHeight;
                });
                if(links.length > 0) {
                    var pick = links[Math.floor(Math.random() * links.length)];
                    pick.click();
                    return true;
                }
                return false;
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { res ->
            if (res == "true") {
                _stats.value = _stats.value.copy(totalClicks = _stats.value.totalClicks + 1)
            }
        }
    }

    private fun rotateIpAndClean(clearCookies: Boolean) {
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        val proxy = ProxyRotationEngine.rotateNextIp()
        _stats.value = _stats.value.copy(
            ipRotations = _stats.value.ipRotations + 1,
            currentIp = proxy?.formatted() ?: "Direct (No Proxy)",
            currentCountry = proxy?.country ?: "IN",
            currentLatencyMs = proxy?.latencyMs ?: 0L
        )
    }

    private fun incrementScroll() {
        _stats.value = _stats.value.copy(totalScrolls = _stats.value.totalScrolls + 1)
    }

    fun stopAutomation() {
        _isRunning.value = false
        engineJob?.cancel()
        ipTimerJob?.cancel()
        _activeWebViews.value.forEach { it.destroy() }
        _activeWebViews.value = emptyList()
        _stats.value = _stats.value.copy(activeTabs = 0)
    }
}
