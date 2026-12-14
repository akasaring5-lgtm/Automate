package com.autopilot.browser.ui

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.autopilot.browser.data.*
import com.autopilot.browser.engine.MultiTabEngine
import com.autopilot.browser.vpn.ProxyRotationEngine
import com.autopilot.browser.vpn.ProxyVpnService
import kotlinx.coroutines.launch

val BgDark = Color(0xFF0E1216)
val CardDark = Color(0xFF171C22)
val CardSubtle = Color(0xFF1E252D)
val AccentBlue = Color(0xFFA8C7FA)
val AccentTeal = Color(0xFF0F5247)
val TextPrimary = Color(0xFFE3E8EF)
val TextSecondary = Color(0xFF9AA4B2)

@Composable
fun WelcomeScreen(onLoginSuccess: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(40.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.SmartToy, null, tint = AccentBlue, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Welcome to AutoPilot", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Local Browser Automation", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(32.dp))
            FeatureRow(Icons.Default.Tab, "Multi-Tab Chrome Engine")
            FeatureRow(Icons.Default.VpnKey, "Built-in Auto-Rotating Proxy/VPN")
            FeatureRow(Icons.Default.Fingerprint, "Device & User-Agent Spoofing")
            FeatureRow(Icons.Default.Storage, "Local Database & Live Counters")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = onLoginSuccess,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardDark)
            ) {
                Text("G  Continue Local Session", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text("Saved locally on device • No cloud tracking", fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(CardDark),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = AccentBlue, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = TextPrimary, fontSize = 15.sp)
    }
}

@Composable
fun HomeScreen(
    onNewAutomation: () -> Unit,
    onStopAutomation: () -> Unit,
    onOpenVpn: () -> Unit
) {
    val stats by MultiTabEngine.stats.collectAsState()
    val isRunning by MultiTabEngine.isRunning.collectAsState()
    val activeProxy by ProxyRotationEngine.activeProxy.collectAsState()
    val webViews by MultiTabEngine.activeWebViews.collectAsState()
    var previewTabIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SmartToy, null, tint = AccentBlue, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text("AutoPilot", color = AccentBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (activeProxy != null) AccentTeal else CardDark,
                modifier = Modifier.clickable { onOpenVpn() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shield, null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (activeProxy != null) "${activeProxy!!.country} • ${activeProxy!!.host}" else "Proxy Off",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Hi, Operator", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(if (isRunning) "Engine Running • Auto IP Rotate" else "Ready", color = TextSecondary, fontSize = 13.sp)
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = if (isRunning) AccentTeal else CardSubtle) {
                        Text(
                            if (isRunning) "Active" else "Idle",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardSubtle)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem("${stats.activeTabs}", "Tabs")
                    StatItem("${stats.totalRefreshes}", "Refreshes")
                    StatItem("${stats.totalClicks}", "Clicks")
                    StatItem("${stats.ipRotations}", "IP Rotated")
                }

                Spacer(Modifier.height(16.dp))

                if (!isRunning) {
                    Button(
                        onClick = onNewAutomation,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Icon(Icons.Default.Add, null, tint = BgDark)
                        Spacer(Modifier.width(6.dp))
                        Text("New Automation", color = BgDark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                } else {
                    Button(
                        onClick = onStopAutomation,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCF6679))
                    ) {
                        Icon(Icons.Default.Stop, null, tint = BgDark)
                        Spacer(Modifier.width(6.dp))
                        Text("Stop All Tabs (${stats.activeTabs})", color = BgDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (isRunning && webViews.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Live Chrome Tabs Preview", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                webViews.indices.forEach { idx ->
                    FilterChip(
                        selected = previewTabIndex == idx,
                        onClick = { previewTabIndex = idx },
                        label = { Text("Tab ${idx + 1}") },
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            val safeIdx = previewTabIndex.coerceIn(0, webViews.lastIndex)
            Card(
                modifier = Modifier.fillMaxWidth().height(380.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                AndroidView(
                    factory = {
                        val wv = webViews[safeIdx]
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv
                    },
                    update = {
                        val wv = webViews[safeIdx]
                        (wv.parent as? ViewGroup)?.removeView(wv)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = AccentBlue, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
fun NewAutomationScreen(onStartTask: (AutomationConfig) -> Unit) {
    var urlsText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(AutomationMode.SCROLL_REFRESH) }
    var tabCount by remember { mutableFloatStateOf(5f) }
    var refreshSec by remember { mutableStateOf("25") }
    var scrollSec by remember { mutableStateOf("8") }
    var browserEnv by remember { mutableStateOf(BrowserEnv.MIXED_AUTO) }
    var ipRotateMode by remember { mutableStateOf(IpRotateMode.PER_REFRESH) }
    var smartClick by remember { mutableStateOf(true) }
    var humanTiming by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var customJs by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("New Automation", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = urlsText,
            onValueChange = { urlsText = it },
            label = { Text("URLs (comma-separated)") },
            placeholder = { Text("https://example.com, https://site2.com") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = AccentBlue
            )
        )

        Spacer(Modifier.height(16.dp))
        Text("Mode", color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            AutomationMode.entries.forEach { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode.label) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        if (selectedMode == AutomationMode.CUSTOM_JS) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customJs,
                onValueChange = { customJs = it },
                label = { Text("Custom JavaScript") },
                modifier = Modifier.fillMaxWidth().height(100.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tabs (1 - 50)", color = TextPrimary)
            Text("${tabCount.toInt()}", color = AccentBlue, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = tabCount,
            onValueChange = { tabCount = it },
            valueRange = 1f..50f
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = refreshSec,
                onValueChange = { refreshSec = it },
                label = { Text("Refresh (s)") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = scrollSec,
                onValueChange = { scrollSec = it },
                label = { Text("Scroll (s)") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("Browser Environment (Device Spoofing)", color = TextSecondary, fontSize = 13.sp)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrowserEnv.entries.forEach { env ->
                FilterChip(
                    selected = browserEnv == env,
                    onClick = { browserEnv = env },
                    label = { Text(env.label) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Anti-Detect IP Rotation", color = TextSecondary, fontSize = 13.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp)) {
            IpRotateMode.entries.forEach { rot ->
                FilterChip(
                    selected = ipRotateMode == rot,
                    onClick = { ipRotateMode = rot },
                    label = { Text(rot.label) },
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        ToggleRow("Smart Auto-Click", "Context-aware tap on links", smartClick) { smartClick = it }
        ToggleRow("Human Timing", "Randomized scroll & delay jitter", humanTiming) { humanTiming = it }
        ToggleRow("Clean Cookies on IP Change", "Prevent session tracking", clearCookies) { clearCookies = it }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val parsedUrls = urlsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (parsedUrls.isNotEmpty()) {
                    onStartTask(
                        AutomationConfig(
                            id = System.currentTimeMillis().toString(),
                            urls = parsedUrls,
                            mode = selectedMode,
                            tabCount = tabCount.toInt(),
                            refreshSec = refreshSec.toIntOrNull() ?: 25,
                            scrollSec = scrollSec.toIntOrNull() ?: 8,
                            browserEnv = browserEnv,
                            smartAutoClick = smartClick,
                            humanTiming = humanTiming,
                            clearCookiesOnRotate = clearCookies,
                            ipRotateMode = ipRotateMode,
                            customJs = customJs
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
        ) {
            Icon(Icons.Default.PlayArrow, null, tint = BgDark)
            Spacer(Modifier.width(8.dp))
            Text("Start Multi-Tab Engine", color = BgDark, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
fun VpnScreen(onRequestVpnPermission: () -> Unit) {
    val proxies by ProxyRotationEngine.proxyList.collectAsState()
    val activeProxy by ProxyRotationEngine.activeProxy.collectAsState()
    val selectedCountry by ProxyRotationEngine.selectedCountry.collectAsState()
    val isVpnRunning by ProxyVpnService.isRunning.collectAsState()
    val scope = rememberCoroutineScope()

    var showImportDialog by remember { mutableStateOf(false) }
    var bulkInput by remember { mutableStateOf("") }
    var defaultCountry by remember { mutableStateOf("KR") }
    var defaultProto by remember { mutableStateOf("SOCKS5") }
    var isChecking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("VPN & Proxy Pool", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                scope.launch {
                    isChecking = true
                    ProxyRotationEngine.healthCheckAll()
                    isChecking = false
                }
            }) {
                Icon(Icons.Default.Refresh, "Ping Check", tint = AccentBlue)
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (activeProxy != null) "Connected: ${activeProxy!!.country} (${activeProxy!!.formatted()})"
           
