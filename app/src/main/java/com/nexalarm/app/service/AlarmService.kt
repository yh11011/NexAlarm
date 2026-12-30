package com.nexalarm.app.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.nexalarm.app.MainActivity
import com.nexalarm.app.NexAlarmApp
import com.nexalarm.app.R
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.receiver.AlarmReceiver
import com.nexalarm.app.ui.screens.AlarmRingingActivity
import com.nexalarm.app.ui.theme.S
import com.nexalarm.app.util.AlarmAudioHapticPlan
import com.nexalarm.app.util.AlarmCoalescingPolicy
import com.nexalarm.app.util.AlarmNotificationAction
import com.nexalarm.app.util.AlarmPresentationPolicy
import com.nexalarm.app.util.AppSettingsProvider
import com.nexalarm.app.util.LiveUpdateNotificationBridge
import com.nexalarm.app.util.LiveUpdateSpec
import com.nexalarm.app.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

/**
 * 當前正在響鈴的鬧鐘狀態（供全螢幕介面與應用內保底橫幅響應式訂閱）
 */
data class RingingAlarmState(
    val alarmId: Long,
    val displayLabel: String,
    val customLabel: String?,
    val snoozeEnabled: Boolean,
)

/**
 * 鬧鐘前景服務
 * 負責音訊焦點管理、播放鈴聲、觸發系統級鬧鐘震動，並顯示極簡高優先級響鈴通知
 */
class AlarmService : Service() {

    companion object {
        const val ACTION_START_ALARM = "com.nexalarm.app.START_ALARM"
        const val ACTION_STOP_ALARM = "com.nexalarm.app.STOP_ALARM"

        const val NOTIFICATION_ID = 1001

        private const val REQUEST_CODE_FULL_SCREEN = 1000
        private const val REQUEST_CODE_SNOOZE = 1001
        private const val REQUEST_CODE_DISMISS = 1002
        private const val REQUEST_CODE_SWIPE_DISMISS = 1003

        private val _ringingState = MutableStateFlow<RingingAlarmState?>(null)
        val ringingState: StateFlow<RingingAlarmState?> = _ringingState.asStateFlow()

        @Volatile
        private var activeInstance: AlarmService? = null

        /**
         * 目前是否正在響鈴。
         */
        val isRinging: Boolean
            get() = _ringingState.value != null

        /**
         * 即時同步會議模式狀態：若鬧鐘正在響鈴且使用者開啟會議模式，立即停止鈴聲與震動並保留視覺提醒。
         */
        fun syncMeetingMode(context: Context) {
            activeInstance?.applyCurrentMeetingMode()
        }

        /**
         * 安全停止鬧鐘服務並立即清除通知與響鈴狀態，避免背景呼叫 startService 受限。
         */
        fun stop(context: Context) {
            _ringingState.value = null
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            context.stopService(Intent(context, AlarmService::class.java))
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var serviceScope: CoroutineScope? = null
    private var surfaceWatchdogJob: Job? = null

    private var alarmId: Long = -1
    private var rawAlarmTitle: String = ""
    private var displayLabel: String = ""
    private var customLabel: String? = null
    private var timeText: String = ""
    private var vibrateOnly: Boolean = false
    private var snoozeEnabled: Boolean = true
    private var alarmVolume: Int = 80
    private var ringtoneUri: String = ""
    private var lastChipText: String? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        NotificationHelper.createNotificationChannels(this)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        audioManager = getSystemService(AudioManager::class.java)
        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        AppSettingsProvider.syncFromSharedPreferences()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                val newAlarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1)
                val previousParams = if (isRinging && alarmId != -1L) {
                    AlarmCoalescingPolicy.AlarmAudioParams(
                        alarmId = alarmId,
                        vibrateOnly = vibrateOnly,
                        volume = alarmVolume,
                        ringtoneUri = ringtoneUri,
                    )
                } else {
                    null
                }

                val incomingVibrateOnly = intent.getBooleanExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE_ONLY, false)
                val incomingVolume = intent.getIntExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, 80)
                val incomingRingtoneUri = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI).orEmpty()
                val focusModeActive = com.nexalarm.app.util.FocusModeScheduler.syncIfNeeded(this)

                val coalesceDecision = AlarmCoalescingPolicy.decideIncomingAlarm(
                    isCurrentlyRinging = isRinging,
                    previousAlarm = previousParams,
                    incomingAlarm = AlarmCoalescingPolicy.AlarmAudioParams(
                        alarmId = newAlarmId,
                        vibrateOnly = incomingVibrateOnly,
                        volume = incomingVolume,
                        ringtoneUri = incomingRingtoneUri,
                    ),
                    focusModeActive = focusModeActive,
                )

                rawAlarmTitle = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_TITLE).orEmpty()
                timeText = formatCurrentTime()
                customLabel = AlarmPresentationPolicy.resolveCustomTitleOrGroup(
                    alarmTitle = rawAlarmTitle,
                    folderName = null,
                )
                displayLabel = AlarmPresentationPolicy.resolveRingingDisplayLabel(
                    alarmTitle = rawAlarmTitle,
                    folderName = null,
                    timeText = timeText,
                )
                vibrateOnly = incomingVibrateOnly
                snoozeEnabled = intent.getBooleanExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_ENABLED, true)
                alarmVolume = coalesceDecision.effectiveVolume
                ringtoneUri = coalesceDecision.effectiveRingtoneUri

                // [NexAlarmTest] 事件 4/4：ForegroundService 已啟動，鈴聲即將播放
                android.util.Log.i(
                    "NexAlarmTest",
                    "SERVICE_START|id=$newAlarmId|title=$displayLabel|ts=${System.currentTimeMillis()}"
                )

                if (coalesceDecision.shouldStopPreviousAudio) {
                    stopAlarm()
                }
                alarmId = newAlarmId
                publishRingingState()
                postForegroundNotification(
                    reAlert = coalesceDecision.isCoalescing,
                    meetingModeActive = focusModeActive,
                )
                refreshLabelFromDatabase(newAlarmId)
                if (coalesceDecision.shouldRestartAudio) {
                    startAlarm(coalesceDecision.nextAudioPlan)
                }
                if (AlarmPresentationPolicy.shouldAutoLaunchFullScreen(this) && !NexAlarmApp.isRingingActivityVisible) {
                    launchFullScreenUi()
                }
                ensureDismissSurfaceAvailable(newAlarmId)

                coalesceDecision.displacedAlarmId?.let { displacedId ->
                    android.util.Log.d(
                        "AlarmService",
                        "Alarm $newAlarmId arrived while ringing; coalescing. Processing displaced alarm $displacedId."
                    )
                    rescheduleDisplacedAlarm(displacedId)
                }
            }
            ACTION_STOP_ALARM -> {
                surfaceWatchdogJob?.cancel()
                surfaceWatchdogJob = null
                _ringingState.value = null
                stopAlarm()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun formatCurrentTime(): String {
        val now = Calendar.getInstance()
        return String.format(
            Locale.getDefault(),
            "%02d:%02d",
            now.get(Calendar.HOUR_OF_DAY),
            now.get(Calendar.MINUTE),
        )
    }

    private fun publishRingingState() {
        _ringingState.value = RingingAlarmState(
            alarmId = alarmId,
            displayLabel = displayLabel,
            customLabel = customLabel,
            snoozeEnabled = snoozeEnabled,
        )
    }

    /**
     * 從資料庫補齊行程群組名稱（若該鬧鐘隸屬於使用者行程群組），並即時刷新通知與橫幅標題。
     */
    private fun refreshLabelFromDatabase(targetAlarmId: Long) {
        if (targetAlarmId <= 0L) return
        serviceScope?.launch {
            try {
                val (dbTitle, folderName) = withContext(Dispatchers.IO) {
                    val db = NexAlarmDatabase.getDatabase(this@AlarmService)
                    val alarm = db.alarmDao().getAlarmById(targetAlarmId) ?: return@withContext null to null
                    val folder = alarm.folderId?.let { id ->
                        db.folderDao().getFolderById(id)?.takeIf { !it.isSystem }
                    }
                    alarm.title to folder?.name
                }
                if (!isRinging || alarmId != targetAlarmId) return@launch

                val effectiveTitle = dbTitle ?: rawAlarmTitle
                val updatedCustom = AlarmPresentationPolicy.resolveCustomTitleOrGroup(
                    alarmTitle = effectiveTitle,
                    folderName = folderName,
                )
                val updatedDisplay = AlarmPresentationPolicy.resolveRingingDisplayLabel(
                    alarmTitle = effectiveTitle,
                    folderName = folderName,
                    timeText = timeText,
                )
                if (updatedDisplay != displayLabel || updatedCustom != customLabel) {
                    customLabel = updatedCustom
                    displayLabel = updatedDisplay
                    publishRingingState()
                    if (
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            this@AlarmService,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        val updatedNotification = createNotification(onlyAlertOnce = true)
                        NotificationManagerCompat.from(this@AlarmService)
                            .notify(NOTIFICATION_ID, updatedNotification)
                        scheduleIslandDiagnostics(updatedNotification)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("AlarmService", "Failed to resolve folder label for alarm $targetAlarmId", e)
            }
        }
    }

    private fun postForegroundNotification(
        reAlert: Boolean = false,
        meetingModeActive: Boolean = com.nexalarm.app.util.FocusModeScheduler.syncIfNeeded(this),
    ) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else {
            0
        }
        val notification = createNotification(
            onlyAlertOnce = false,
            meetingModeActive = meetingModeActive,
        )
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        if (reAlert) {
            notifyIfPermitted(notification)
        } else {
            scheduleIslandDiagnostics(notification)
        }
    }

    private fun notifyIfPermitted(notification: Notification) {
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
            scheduleIslandDiagnostics(notification)
        }
    }

    private fun scheduleIslandDiagnostics(notification: Notification) {
        LiveUpdateNotificationBridge.scheduleDiagnostics(
            scope = serviceScope,
            context = this,
            kind = LiveUpdateNotificationBridge.Kind.ALARM_RINGING,
            notificationId = NOTIFICATION_ID,
            notification = notification,
            channelId = NotificationHelper.CHANNEL_ID_ALARM,
            shortCriticalText = lastChipText,
        )
    }

    private fun createFullScreenPendingIntent(): PendingIntent {
        val fullScreenIntent = AlarmRingingActivity.createIntent(
            context = this,
            alarmId = alarmId,
            title = customLabel.orEmpty(),
        )
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_FULL_SCREEN,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            NotificationHelper.creatorBackgroundActivityOptions(),
        )
    }

    private fun launchFullScreenUi() {
        val sentViaPendingIntent = runCatching {
            createFullScreenPendingIntent().send(
                this,
                0,
                null,
                null,
                null,
                null,
                NotificationHelper.senderBackgroundActivityOptions(),
            )
        }.isSuccess

        if (!sentViaPendingIntent) {
            runCatching {
                val activityIntent = AlarmRingingActivity.createIntent(
                    context = this,
                    alarmId = alarmId,
                    title = customLabel.orEmpty(),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                }
                startActivity(activityIntent)
            }.onFailure { e ->
                android.util.Log.w("AlarmService", "Fallback full-screen Activity launch failed: ${e.message}")
            }
        }
    }

    /**
     * 確保任何時候響鈴都至少存在通知或全螢幕／前景關閉介面，避免使用者無處關閉鬧鐘。
     */
    private fun ensureDismissSurfaceAvailable(targetAlarmId: Long) {
        surfaceWatchdogJob?.cancel()
        surfaceWatchdogJob = serviceScope?.launch {
            delay(600L)
            if (!isRinging || alarmId != targetAlarmId) return@launch

            val hasNotif = NotificationHelper.hasActiveAlarmNotification(this@AlarmService, NOTIFICATION_ID)
            if (!hasNotif && !NexAlarmApp.isRingingActivityVisible) {
                if (NotificationHelper.canPostAlarmNotification(this@AlarmService)) {
                    notifyIfPermitted(createNotification(onlyAlertOnce = false))
                }
                launchFullScreenUi()
            }

            delay(900L)
            if (!isRinging || alarmId != targetAlarmId) return@launch

            val surfaceVisible = AlarmPresentationPolicy.hasDismissSurface(
                hasActiveNotification = NotificationHelper.hasActiveAlarmNotification(this@AlarmService, NOTIFICATION_ID),
                isRingingActivityVisible = NexAlarmApp.isRingingActivityVisible,
                isAppVisible = NexAlarmApp.isAppVisible,
            )
            if (!surfaceVisible) {
                android.util.Log.w(
                    "AlarmService",
                    "No notification or full-screen surface detected for ringing alarm $targetAlarmId; retrying UI launch"
                )
                launchFullScreenUi()
                runCatching {
                    startActivity(
                        Intent(this@AlarmService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                    )
                }
            }
        }
    }

    private fun applyCurrentMeetingMode() {
        serviceScope?.launch {
            if (!isRinging) return@launch
            val meetingModeActive = com.nexalarm.app.util.FocusModeScheduler.syncIfNeeded(this@AlarmService)
            if (meetingModeActive) {
                stopAlarm()
                android.util.Log.d("AlarmService", "Silenced active alarm due to Meeting Mode toggle")
            } else {
                stopAlarm()
                startAlarm()
            }
            if (NotificationHelper.canPostAlarmNotification(this@AlarmService)) {
                notifyIfPermitted(createNotification(onlyAlertOnce = true))
            }
        }
    }

    /**
     * 依統一響後狀態機（AlarmCoalescingPolicy / AlarmReceiver）處理被取代的舊鬧鐘：
     * 單次停用或軟刪、多日期推進、停用群組取消、啟用群組／重複重排並保留 folderUpdatedAt 帳本一致化。
     * 使用獨立 IO 協程避免使用者立即關閉新鬧鐘導致 serviceScope 取消而中斷處置。
     */
    private fun rescheduleDisplacedAlarm(displacedAlarmId: Long) {
        val appContext = applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                AlarmReceiver.handleDisplacedAlarm(appContext, displacedAlarmId)
            } catch (e: Exception) {
                android.util.Log.e("AlarmService", "Failed to process displaced alarm $displacedAlarmId", e)
            }
        }
    }

    /**
     * 開始播放鬧鐘：
     * - 會議模式啟用時完全靜音（不播放鈴聲、也不震動），僅保留視覺通知／全螢幕介面
     * - 非會議模式依單一鬧鐘設定播放鈴聲與震動
     */
    private fun startAlarm(precomputedPlan: AlarmAudioHapticPlan? = null) {
        val plan = precomputedPlan ?: AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = vibrateOnly,
            meetingModeActive = com.nexalarm.app.util.FocusModeScheduler.syncIfNeeded(this),
            ringtoneUri = ringtoneUri,
        )

        if (!plan.shouldPlayRingtone && !plan.shouldVibrate) {
            android.util.Log.d("AlarmService", "Alarm silenced completely by Focus Mode")
            return
        }
        if (plan.shouldPlayRingtone) {
            startRingtone()
        }
        if (plan.shouldVibrate) {
            startVibration()
        }
    }

    private fun alarmAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun requestAlarmAudioFocus(attributes: AudioAttributes) {
        val manager = audioManager ?: return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { /* 鬧鐘持續響鈴直到使用者主動關閉或貪睡 */ }
            .build()
        audioFocusRequest = request
        manager.requestAudioFocus(request)
    }

    private fun abandonAlarmAudioFocus() {
        val request = audioFocusRequest ?: return
        audioManager?.abandonAudioFocusRequest(request)
        audioFocusRequest = null
    }

    /**
     * 播放鈴聲
     */
    private fun startRingtone() {
        try {
            if (ringtoneUri == "__silent__") {
                android.util.Log.d("AlarmService", "Ringtone muted by alarm setting")
                return
            }

            val configuredUri = ringtoneUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
            val alarmUri = configuredUri
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val attributes = alarmAudioAttributes()
            requestAlarmAudioFocus(attributes)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, alarmUri)
                setAudioAttributes(attributes)
                isLooping = true
                prepare()
                val vol = (alarmVolume / 100f).coerceIn(0f, 1f)
                setVolume(vol, vol)
                start()
            }

            android.util.Log.d("AlarmService", "Ringtone started with uri=$alarmUri")
        } catch (e: Exception) {
            android.util.Log.e("AlarmService", "Failed to start ringtone", e)
        }
    }

    /**
     * 開始震動（採用 USAGE_ALARM，遵循系統鬧鐘震動強度並穿透勿擾模式）
     */
    private fun startVibration() {
        val pattern = longArrayOf(0, 1000, 1000, 1000, 1000)
        val effect = VibrationEffect.createWaveform(pattern, 0)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator?.vibrate(
                effect,
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(effect, alarmAudioAttributes())
        }

        android.util.Log.d("AlarmService", "Vibration started")
    }

    /**
     * 停止鬧鐘並釋放音訊焦點
     */
    private fun stopAlarm() {
        mediaPlayer?.apply {
            try {
                if (isPlaying) stop()
                reset()
            } catch (e: Exception) {
                android.util.Log.w("AlarmService", "Error stopping media player", e)
            }
            release()
        }
        mediaPlayer = null
        abandonAlarmAudioFocus()
        vibrator?.cancel()
        android.util.Log.d("AlarmService", "Alarm stopped")
    }

    /**
     * 建立高優先級響鈴通知：
     * - 顯示標題／行程群組名稱（無標題時顯示時間 HH:mm）、響鈴狀態副標與「延後／關閉」按鈕
     * - 先完成基礎鬧鐘通知與 FullScreenIntent 建構，再透過例外隔離層嘗試 Android 16 Live Update 上島，
     *   確保上島邏輯出錯或系統不放行時絕不影響 startForeground()、響鈴與全螢幕介面
     * - 單純點擊通知本體由 contentIntent 開啟全螢幕
     * - Android 14+ 左右滑掉通知由 deleteIntent 自動視為關閉鬧鐘
     */
    private fun createNotification(
        onlyAlertOnce: Boolean = false,
        meetingModeActive: Boolean = com.nexalarm.app.util.FocusModeScheduler.syncIfNeeded(this),
    ): Notification {
        val fullScreenPendingIntent = createFullScreenPendingIntent()
        val contentText = if (meetingModeActive) {
            S.meetingModeActive
        } else {
            S.alarmRinging
        }

        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            this,
            REQUEST_CODE_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DISMISS
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            REQUEST_CODE_DISMISS,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val swipeDismissIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_NOTIFICATION_DISMISSED
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val swipeDismissPendingIntent = PendingIntent.getBroadcast(
            this,
            REQUEST_CODE_SWIPE_DISMISS,
            swipeDismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeAction = NotificationCompat.Action.Builder(
            R.drawable.ic_snooze,
            S.snoozeAction,
            snoozePendingIntent,
        ).setShowsUserInterface(false).build()

        val dismissAction = NotificationCompat.Action.Builder(
            R.drawable.ic_dismiss,
            S.dismissAction,
            dismissPendingIntent,
        ).setShowsUserInterface(false).build()

        val builder = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID_ALARM)
            .setContentTitle(displayLabel)
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_alarm)
            .setShowWhen(false)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setDeleteIntent(swipeDismissPendingIntent)
            .apply {
                AlarmPresentationPolicy.notificationActions(snoozeEnabled).forEach { action ->
                    when (action) {
                        AlarmNotificationAction.SNOOZE -> addAction(snoozeAction)
                        AlarmNotificationAction.DISMISS -> addAction(dismissAction)
                    }
                }
            }

        val chipText = LiveUpdateSpec.resolveAlarmChipText(
            timeText = timeText,
            customLabel = customLabel,
            meetingModeActive = meetingModeActive,
        )
        lastChipText = chipText
        LiveUpdateNotificationBridge.applyLiveUpdateSafely(
            builder = builder,
            request = LiveUpdateNotificationBridge.LiveUpdateRequest(
                kind = LiveUpdateNotificationBridge.Kind.ALARM_RINGING,
                isOngoing = true,
                requestPromoted = true,
                shortCriticalText = chipText,
                progressPercent = null,
            ),
        )
        return builder.build()
    }

    override fun onDestroy() {
        surfaceWatchdogJob?.cancel()
        surfaceWatchdogJob = null
        if (activeInstance === this) {
            activeInstance = null
        }
        _ringingState.value = null
        stopAlarm()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }
}
