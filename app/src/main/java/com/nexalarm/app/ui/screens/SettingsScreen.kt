package com.nexalarm.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.ui.components.AlarmReliabilityCard
import com.nexalarm.app.ui.components.settings.*
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.AlarmReliabilityChecker
import com.nexalarm.app.util.TestAlarmScheduler
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val openMenu = LocalMenuAction.current
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    var showTimezoneDialog by remember { mutableStateOf(false) }
    var selectedTimezoneId by remember { mutableStateOf(settingsManager.timeZoneId) }
    val billing = remember { (context.applicationContext as com.nexalarm.app.NexAlarmApp).billingManager }
    val premium by billing.isPremium.collectAsState()
    var showAiDialog by remember { mutableStateOf(false) }
    val reliabilityState = AlarmReliabilityChecker.evaluate(context)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Header
        SettingsHeader(openMenu = openMenu)

        Spacer(modifier = Modifier.height(16.dp))

        AlarmReliabilityCard(
            state = reliabilityState,
            showDetails = true,
            onTestAlarm = {
                TestAlarmScheduler.schedule(context)
                Toast.makeText(context, S.testAlarmScheduled, Toast.LENGTH_LONG).show()
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Language setting
        SettingCard(
            title = S.language,
            options = listOf("中文", "English"),
            selectedIndex = if (isAppEnglish) 1 else 0,
            onSelect = { index ->
                isAppEnglish = index == 1
                settingsManager.isEnglish = index == 1
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Theme style picker
        ThemeStyleCard(settingsManager = settingsManager)

        Spacer(modifier = Modifier.height(12.dp))

        // Timezone setting
        TimezoneCard(
            currentTimezoneId = selectedTimezoneId,
            onClick = { showTimezoneDialog = true }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Meeting Mode
        MeetingModeCard(settingsManager = settingsManager)

        Spacer(modifier = Modifier.height(12.dp))
        SyncStatusCard()
        Spacer(modifier = Modifier.height(12.dp))
        AppUpdateCard()
        Spacer(modifier = Modifier.height(12.dp))

        // AI Integration
        if (premium) AiIntegrationCard(onClick = { showAiDialog = true })
    }

    if (showAiDialog && premium) {
        AiConnectionDialog(
            authToken = settingsManager.authToken,
            onDismiss = { showAiDialog = false },
            onOpenUrl = { url ->
                showAiDialog = false
                CustomTabsIntent.Builder()
                    .setShowTitle(false)
                    .build()
                    .launchUrl(context, Uri.parse(url))
            }
        )
    }

    if (showTimezoneDialog) {
        TimezonePickerDialog(
            currentTimezoneId = selectedTimezoneId,
            onSelect = { tzId ->
                selectedTimezoneId = tzId
                settingsManager.timeZoneId = tzId
                showTimezoneDialog = false
            },
            onReset = {
                selectedTimezoneId = null
                settingsManager.timeZoneId = null
                showTimezoneDialog = false
            },
            onDismiss = { showTimezoneDialog = false }
        )
    }
}

@Composable
private fun AiConnectionDialog(authToken: String?, onDismiss: () -> Unit, onOpenUrl: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    LaunchedEffect(authToken, refresh) {
        if (authToken == null) return@LaunchedEffect
        busy = true
        error = false
        val result = runCatching {
            val response = com.nexalarm.app.data.ApiClient.get("${com.nexalarm.app.data.AiDeviceRepository.BASE}/ai/connections", authToken)
            check(response.code in 200..299)
            org.json.JSONObject(response.body)
        }
        data = result.getOrNull()
        error = result.isFailure
        busy = false
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(S.aiIntegration) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(S.aiLocalTimeHint, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Text("https://login.nex11.me/mcp", fontSize = 12.sp)
                if (authToken == null) Text(S.aiLoginRequired, color = DangerRed)
                if (busy) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                if (error) Text(S.aiSetupFailed, color = DangerRed)
                TextButton(onClick = { onOpenUrl("https://login.nex11.me/mcp-connect") }) {
                    Text(S.aiConnectionGuide)
                }
                Text(S.aiDeviceStatus, fontWeight = FontWeight.SemiBold)
                val devices = data?.optJSONArray("devices")
                if (devices == null || devices.length() == 0) Text(S.aiNoDevices, fontSize = 12.sp)
                else for (i in 0 until devices.length()) {
                    val device = devices.getJSONObject(i)
                    Text("${device.getString("name")} · ${device.getString("timezone")}", fontSize = 12.sp)
                }
                val grants = data?.optJSONArray("connections")
                if (grants == null || grants.length() == 0) Text(S.aiNoConnections, fontSize = 12.sp)
                else for (i in 0 until grants.length()) {
                    val grant = grants.getJSONObject(i)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(grant.getString("client_name"), modifier = Modifier.weight(1f), fontSize = 12.sp)
                        TextButton(enabled = !busy, onClick = {
                            scope.launch {
                                busy = true
                                val result = runCatching {
                                    val response = com.nexalarm.app.data.ApiClient.post(
                                        "${com.nexalarm.app.data.AiDeviceRepository.BASE}/ai/connections/revoke",
                                        org.json.JSONObject().put("client_id", grant.getString("client_id")), authToken
                                    )
                                    check(response.code in 200..299)
                                }
                                error = result.isFailure
                                busy = false
                                if (result.isSuccess) refresh++
                            }
                        }) { Text(S.aiRevoke) }
                    }
                }
                TextButton(enabled = !busy, onClick = {
                    com.nexalarm.app.data.AiDeviceRepository.enqueue(context)
                    refresh++
                }) { Text(S.aiRefreshStatus) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(S.confirm) } }
    )
}

