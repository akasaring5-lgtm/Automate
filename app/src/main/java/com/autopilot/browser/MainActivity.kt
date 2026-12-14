package com.autopilot.browser

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.autopilot.browser.engine.AutomationService
import com.autopilot.browser.engine.MultiTabEngine
import com.autopilot.browser.ui.*
import com.autopilot.browser.vpn.ProxyVpnService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AutoPilotApp()
            }
        }
    }
}

@Composable
fun AutoPilotApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var loggedIn by remember { mutableStateOf(false) }
    var currentTab by remember { mutableIntStateOf(0) }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = Intent(context, ProxyVpnService::class.java).apply {
                action = ProxyVpnService.ACTION_START
            }
            context.startService(intent)
        }
    }

    fun requestVpnAndStart() {
        val prepIntent = VpnService.prepare(context)
        if (prepIntent != null) {
            vpnLauncher.launch(prepIntent)
        } else {
            val intent = Intent(context, ProxyVpnService::class.java).apply {
                action = ProxyVpnService.ACTION_START
            }
            context.startService(intent)
        }
    }

    if (!loggedIn) {
        WelcomeScreen(onLoginSuccess = { loggedIn = true })
        return
    }

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.PlayCircle, null) },
                    label = { Text("Automations") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.Public, null) },
                    label = { Text("VPN") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text("Profile") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                0 -> HomeScreen(
                    onNewAutomation = { currentTab = 1 },
                    onStopAutomation = {
                        val stopIntent = Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_STOP
                        }
                        context.startService(stopIntent)
                    },
                    onOpenVpn = { currentTab = 2 }
                )
                1 -> NewAutomationScreen(
                    onStartTask = { config ->
                        requestVpnAndStart()
                        val serviceIntent = Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_START
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                        MultiTabEngine.startAutomation(context, config)
                        currentTab = 0
                    }
                )
                2 -> VpnScreen(onRequestVpnPermission = { requestVpnAndStart() })
                3 -> ProfileScreen(
                    onOpenBatterySettings = {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    },
                    onOpenAppInfo = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }
                )
            }
        }
    }
}
