package com.autopilot.browser.data

enum class AutomationMode(val label: String, val desc: String) {
    SCROLL_REFRESH("Scroll + Refresh", "Scroll & reload"),
    DEEP_READER("Deep Reader", "Walk page -> Expand/Next -> Dwell"),
    TAB_SWITCH("Tab Switch", "Cycle active tabs automatically"),
    SMART_BROWSE("Smart Browse", "Human-like reading & link hopping"),
    WORKFLOW("Workflow", "Click, fill & extract"),
    CUSTOM_JS("Custom JS", "Run custom script per tab")
}

enum class BrowserEnv(val label: String, val desc: String) {
    MOBILE("Mobile", "Android Chrome & iOS Safari UA"),
    DESKTOP("Desktop", "Windows & macOS Chrome UA"),
    MIXED_AUTO("Mixed Auto", "Random Mobile + Desktop per tab")
}

enum class IpRotateMode(val label: String, val seconds: Int) {
    PER_REFRESH("Every Refresh", 0),
    EVERY_1M("1m", 60),
    EVERY_5M("5m", 300),
    EVERY_15M("15m", 900),
    OFF("Off", -1)
}

data class ProxyNode(
    val id: String,
    val host: String,
    val port: Int,
    val country: String = "AUTO",
    val protocol: String = "SOCKS5",
    val username: String? = null,
    val password: String? = null,
    var latencyMs: Long = -1L,
    var isAlive: Boolean = true
) {
    fun formatted(): String = "$host:$port"
}

data class WorkflowStep(
    val id: String,
    val title: String,
    val type: StepType,
    val value: String = "",
    val optional: Boolean = false
)

enum class StepType {
    DISMISS_BANNERS,
    SCROLL_PERCENT,
    WAIT_SECONDS,
    SMART_AUTO_CLICK,
    TYPE_SEARCH,
    PRESS_ENTER,
    EXTRACT_TEXT
}

data class AutomationConfig(
    val id: String,
    val urls: List<String>,
    val mode: AutomationMode = AutomationMode.SCROLL_REFRESH,
    val tabCount: Int = 5,
    val refreshSec: Int = 30,
    val scrollSec: Int = 10,
    val browserEnv: BrowserEnv = BrowserEnv.MIXED_AUTO,
    val smartAutoClick: Boolean = true,
    val humanTiming: Boolean = true,
    val clearCookiesOnRotate: Boolean = true,
    val ipRotateMode: IpRotateMode = IpRotateMode.PER_REFRESH,
    val customJs: String = "",
    val workflowSteps: List<WorkflowStep> = defaultFullAgentSteps()
)

data class LiveStats(
    val activeTabs: Int = 0,
    val totalRefreshes: Int = 0,
    val totalScrolls: Int = 0,
    val totalClicks: Int = 0,
    val ipRotations: Int = 0,
    val currentIp: String = "Direct (No Proxy)",
    val currentCountry: String = "IN",
    val currentLatencyMs: Long = 0L
)

fun defaultFullAgentSteps(): List<WorkflowStep> = listOf(
    WorkflowStep("1", "Dismiss banners", StepType.DISMISS_BANNERS, optional = true),
    WorkflowStep("2", "Scroll 35%", StepType.SCROLL_PERCENT, "35"),
    WorkflowStep("3", "Wait 3s", StepType.WAIT_SECONDS, "3"),
    WorkflowStep("4", "Smart Auto-Click safe CTA/link", StepType.SMART_AUTO_CLICK, optional = true),
    WorkflowStep("5", "Scroll 70%", StepType.SCROLL_PERCENT, "70"),
    WorkflowStep("6", "Wait 4s", StepType.WAIT_SECONDS, "4"),
    WorkflowStep("7", "Extract h1, h2, main, p", StepType.EXTRACT_TEXT, "h1,h2,main,p", optional = true)
)
