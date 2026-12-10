package com.nexalarm.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.ui.components.AlarmReliabilityCard
import com.nexalarm.app.ui.components.NexSectionHeader
import com.nexalarm.app.ui.components.rememberNotificationPermissionAction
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
    val lifecycleOwner = LocalLifecycleOwner.current
    var reliabilityState by remember { mutableStateOf(AlarmReliabilityChecker.evaluate(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reliabilityState = AlarmReliabilityChecker.evaluate(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val scheduleTestAlarmWithPermission = rememberNotificationPermissionAction {
        TestAlarmScheduler.schedule(context)
        Toast.makeText(context, S.testAlarmScheduled, Toast.LENGTH_LONG).show()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsHeader(openMenu = openMenu)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // ── Section 1: Safeguards & Behavior ──
            NexSectionHeader(title = S.settingsReliabilitySection)
            AlarmReliabilityCard(
                state = reliabilityState,
                showDetails = true,
                onTestAlarm = scheduleTestAlarmWithPermission,
                onFixItem = { key -> AlarmReliabilityChecker.openFixSettings(context, key) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            MeetingModeCard(settingsManager = settingsManager)

            Spacer(modifier = Modifier.height(6.dp))

            // ── Section 2: Appearance & Region ──
            NexSectionHeader(title = S.settingsAppearanceSection)
            ThemeStyleCard(settingsManager = settingsManager)
            SettingCard(
                title = S.language,
                options = listOf("中文", "English"),
                selectedIndex = if (isAppEnglish) 1 else 0,
                onSelect = { index ->
                    isAppEnglish = index == 1
                    settingsManager.isEnglish = index == 1
                }
            )
            TimezoneCard(
                currentTimezoneId = selectedTimezoneId,
                onClick = { showTimezoneDialog = true }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // ── Section 3: Sync & Maintenance ──
            NexSectionHeader(title = S.settingsCloudSection)
            SyncStatusCard()
            if (premium) {
                AiIntegrationCard(onClick = { showAiDialog = true })
            }
            AppUpdateCard()

            Spacer(modifier = Modifier.height(88.dp))
        }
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
                com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(context)
                showTimezoneDialog = false
            },
            onReset = {
                selectedTimezoneId = null
                settingsManager.timeZoneId = null
                com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(context)
                showTimezoneDialog = false
            },
            onDismiss = { showTimezoneDialog = false }
        )
    }
}

@Composable
private fun AiConnectionDialog(
    authToken: String?,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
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
            val response = com.nexalarm.app.data.ApiClient.get(
                "${com.nexalarm.app.data.AiDeviceRepository.BASE}/ai/connections",
                authToken
            )
            check(response.code in 200..299)
            org.json.JSONObject(response.body)
        }
        data = result.getOrNull()
        error = result.isFailure
        busy = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(NexCornerRadius.card),
        title = {
            Text(
                text = S.aiIntegration,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(S.aiLocalTimeHint, fontSize = 13.sp, color = TextSecondary, lineHeight = 18.sp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkCard, RoundedCornerShape(NexCornerRadius.compact))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("https://login.nex11.me/mcp", fontSize = 12.sp, color = TextPrimary)
                }

                if (authToken == null) {
                    Text(S.aiLoginRequired, color = DangerRed, fontSize = 13.sp)
                }
                if (busy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = PrimaryBlue,
                        trackColor = DarkCard
                    )
                }
                if (error) {
                    Text(S.aiSetupFailed, color = DangerRed, fontSize = 13.sp)
                }

                Button(
                    onClick = { onOpenUrl("https://login.nex11.me/mcp-connect") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexCornerRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = TextOnPrimary
                    )
                ) {
                    Text(S.aiConnectionGuide, fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(S.aiDeviceStatus, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    val devices = data?.optJSONArray("devices")
                    if (devices == null || devices.length() == 0) {
                        Text(S.aiNoDevices, fontSize = 12.sp, color = TextTertiary)
                    } else {
                        for (i in 0 until devices.length()) {
                            val device = devices.getJSONObject(i)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(device.getString("name"), fontSize = 12.sp, color = TextSecondary)
                                Text(device.getString("timezone"), fontSize = 12.sp, color = TextTertiary)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(S.aiAuthorizedClients, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    val grants = data?.optJSONArray("connections")
                    if (grants == null || grants.length() == 0) {
                        Text(S.aiNoConnections, fontSize = 12.sp, color = TextTertiary)
                    } else {
                        for (i in 0 until grants.length()) {
                            val grant = grants.getJSONObject(i)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(grant.getString("client_name"), fontSize = 13.sp, color = TextPrimary)
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val result = runCatching {
                                                val response = com.nexalarm.app.data.ApiClient.post(
                                                    "${com.nexalarm.app.data.AiDeviceRepository.BASE}/ai/connections/revoke",
                                                    org.json.JSONObject().put("client_id", grant.getString("client_id")),
                                                    authToken
                                                )
                                                check(response.code in 200..299)
                                            }
                                            error = result.isFailure
                                            busy = false
                                            if (result.isSuccess) refresh++
                                        }
                                    }
                                ) {
                                    Text(S.aiRevoke, color = DangerRed, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (authToken != null) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        com.nexalarm.app.data.AiDeviceRepository.enqueue(context)
                        refresh++
                    }
                ) {
                    Text(S.aiRefreshStatus, color = TextSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(S.confirm, color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
