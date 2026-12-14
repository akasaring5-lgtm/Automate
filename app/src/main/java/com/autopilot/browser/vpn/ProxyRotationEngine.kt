package com.autopilot.browser.vpn

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.autopilot.browser.data.ProxyNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import java.util.concurrent.Executor

object ProxyRotationEngine {

    private val _proxyList = MutableStateFlow<List<ProxyNode>>(emptyList())
    val proxyList: StateFlow<List<ProxyNode>> = _proxyList

    private val _activeProxy = MutableStateFlow<ProxyNode?>(null)
    val activeProxy: StateFlow<ProxyNode?> = _activeProxy

    private val _selectedCountry = MutableStateFlow("AUTO")
    val selectedCountry: StateFlow<String> = _selectedCountry

    private var roundRobinIndex = 0
    private val directExecutor = Executor { command -> command.run() }

    fun setCountryFilter(country: String) {
        _selectedCountry.value = country.uppercase()
    }

    fun importBulkProxies(rawText: String, defaultCountry: String = "KR", defaultProtocol: String = "SOCKS5"): Int {
        val parsed = mutableListOf<ProxyNode>()
        rawText.lines().forEach { line ->
            val clean = line.trim()
            if (clean.isEmpty() || clean.startsWith("#")) return@forEach

            var proto = defaultProtocol
            var body = clean
            if (body.contains("://")) {
                proto = body.substringBefore("://").uppercase()
                body = body.substringAfter("://")
            }

            var country = defaultCountry.uppercase()
            if (body.contains("#")) {
                country = body.substringAfter("#").trim().uppercase()
                body = body.substringBefore("#")
            }

            val parts = body.split(":")
            if (parts.size >= 2) {
                val host = parts[0].trim()
                val port = parts[1].trim().toIntOrNull()
                if (parts.size >= 3 && parts[2].length in 2..4) {
                    country = parts[2].trim().uppercase()
                }
                if (host.isNotEmpty() && port != null && port in 1..65535) {
                    parsed.add(
                        ProxyNode(
                            id = UUID.randomUUID().toString(),
                            host = host,
                            port = port,
                            country = country,
                            protocol = proto
                        )
                    )
                }
            }
        }
        if (parsed.isNotEmpty()) {
            _proxyList.value = _proxyList.value + parsed
        }
        return parsed.size
    }

    suspend fun healthCheckAll(maxLatencyMs: Long = 3500L) = withContext(Dispatchers.IO) {
        val updated = _proxyList.value.map { node ->
            val start = System.currentTimeMillis()
            val alive = try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(node.host, node.port), maxLatencyMs.toInt())
                    true
                }
            } catch (e: Exception) {
                false
            }
            val elapsed = if (alive) System.currentTimeMillis() - start else -1L
            node.copy(latencyMs = elapsed, isAlive = alive)
        }
        _proxyList.value = updated
    }

    fun rotateNextIp(onRotated: ((ProxyNode?) -> Unit)? = null): ProxyNode? {
        val filter = _selectedCountry.value
        val candidates = _proxyList.value.filter {
            it.isAlive && (filter == "AUTO" || it.country.equals(filter, ignoreCase = true))
        }

        if (candidates.isEmpty()) {
            clearProxyOverride()
            _activeProxy.value = null
            onRotated?.invoke(null)
            return null
        }

        val next = candidates[roundRobinIndex % candidates.size]
        roundRobinIndex++
        applyProxyToWebViews(next)
        _activeProxy.value = next
        onRotated?.invoke(next)
        return next
    }

    fun applyProxyToWebViews(node: ProxyNode) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return
        val scheme = if (node.protocol.equals("SOCKS5", true)) "socks5" else "http"
        val proxyUrl = "$scheme://${node.host}:${node.port}"

        val config = ProxyConfig.Builder()
            .addProxyRule(proxyUrl)
            .addBypassRule("<-loopback>")
            .build()

        ProxyController.getInstance().setProxyOverride(config, directExecutor) {}
    }

    fun clearProxyOverride() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return
        ProxyController.getInstance().clearProxyOverride(directExecutor) {}
        _activeProxy.value = null
    }
}
