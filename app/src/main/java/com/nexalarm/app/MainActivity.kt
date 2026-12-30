package com.nexalarm.app

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.ui.theme.NexAlarmTheme
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.DeepLinkHandler
import com.nexalarm.app.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_TAB = "com.nexalarm.app.extra.OPEN_TAB"
    }

    private var requestedTab by mutableStateOf<String?>(null)
    private var openAddAlarmRequestId by mutableIntStateOf(0)
    private var hasPromptedNotificationThisSession = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        requestedTab = intent.getStringExtra(EXTRA_OPEN_TAB)
        handleDeepLink(intent)

        // AppSettingsProvider 已在 NexAlarmApp.onCreate() 初始化
        // 無需再次載入設定，直接使用已同步的全域狀態

        setContent {
            NexAlarmTheme {
                NexAlarmMainContent(
                    onFirstAlarmCreated = ::guideAlarmAccessAfterFirstAlarm,
                    onAlarmActivated = ::ensureAlarmNotificationAccess,
                    requestedTab = requestedTab,
                    openAddAlarmRequestId = openAddAlarmRequestId,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(applicationContext)
        com.nexalarm.app.util.FolderScheduleController.syncAndScheduleAsync(applicationContext)
        com.nexalarm.app.data.AiDeviceRepository.refreshPushToken(applicationContext)
        com.nexalarm.app.data.AiDeviceRepository.enqueue(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                com.nexalarm.app.util.AlarmScheduler.upgradeFallbackAlarmsIfPermitted(applicationContext)
            }
        }
        if (!hasPromptedNotificationThisSession && !NotificationHelper.hasNotificationPermission(this)) {
            lifecycleScope.launch(Dispatchers.IO) {
                val hasActiveAlarm = NexAlarmDatabase.getDatabase(this@MainActivity)
                    .alarmDao()
                    .getAllAlarmsList()
                    .any { it.isEnabled && !it.isDeleted }
                if (hasActiveAlarm) {
                    withContext(Dispatchers.Main) {
                        ensureAlarmNotificationAccess()
                    }
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                hasPromptedNotificationThisSession = true
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    fun ensureAlarmNotificationAccess() {
        if (!hasPromptedNotificationThisSession && !NotificationHelper.hasNotificationPermission(this)) {
            requestNotificationPermission()
        }
    }

    fun guideAlarmAccessAfterFirstAlarm() {
        requestNotificationPermission()

        val settings = SettingsManager(this)

        // 精確鬧鐘權限改為首個鬧鐘建立後才導引，避免首頁直接打斷流程。
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S ||
            Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2
        ) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms() && !settings.hasRequestedExactAlarmPerm) {
                settings.hasRequestedExactAlarmPerm = true
                try {
                    startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {}
            }
        }

        // 不將電池白名單設為預設流程，僅在第一次建立鬧鐘後提示使用者自行評估是否需要。
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!powerManager.isIgnoringBatteryOptimizations(packageName) &&
            !settings.hasShownBatteryOptDialog
        ) {
            settings.hasShownBatteryOptDialog = true
            Toast.makeText(
                this,
                "若裝置省電機制造成漏響，再到設定將 NexAlarm 設為不受限制。",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab = intent.getStringExtra(EXTRA_OPEN_TAB)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (DeepLinkHandler.isOpenAddAlarmEditor(uri)) {
            openAddAlarmRequestId++
            intent.data = null
            return
        }
        val deepLinkHandler = DeepLinkHandler(this)

        lifecycleScope.launch {
            deepLinkHandler.handleDeepLink(uri)
        }
    }
}
