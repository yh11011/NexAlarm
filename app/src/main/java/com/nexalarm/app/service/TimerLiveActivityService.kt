package com.nexalarm.app.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.nexalarm.app.MainActivity
import com.nexalarm.app.R
import com.nexalarm.app.util.LiveUpdateNotificationBridge
import com.nexalarm.app.util.LiveUpdateSpec
import com.nexalarm.app.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerLiveActivityService : Service() {

    companion object {
        const val ACTION_SYNC = "com.nexalarm.app.timer.SYNC"
        const val ACTION_TOGGLE = "com.nexalarm.app.timer.TOGGLE"
        const val ACTION_ADD_MINUTE = "com.nexalarm.app.timer.ADD_MINUTE"
        const val ACTION_RESET = "com.nexalarm.app.timer.RESET"
        const val ACTION_NOTIFICATION_DISMISSED = "com.nexalarm.app.timer.NOTIFICATION_DISMISSED"
        const val EXTRA_STARTED_AS_FOREGROUND = "com.nexalarm.app.timer.STARTED_AS_FOREGROUND"
        private const val NOTIFICATION_ID = 2101

        fun createForegroundIntent(context: Context, action: String): Intent =
            Intent(context, TimerLiveActivityService::class.java)
                .setAction(action)
                .putExtra(EXTRA_STARTED_AS_FOREGROUND, true)

        fun sync(context: Context) {
            dispatchAction(context, ACTION_SYNC)
        }

        fun dispatchAction(context: Context, serviceAction: String) {
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences("timer_state", Context.MODE_PRIVATE)
            val total = prefs.getInt("totalSec", 300).coerceAtLeast(1)
            val savedRemaining = prefs.getInt("remainingSec", total)
            val isRunning = prefs.getBoolean("isRunning", false)
            val isFinished = prefs.getBoolean("isFinished", false)
            val startedAt = prefs.getLong("startedAt", 0L)
            val remaining = if (isRunning && startedAt > 0L) {
                TimeActivityMath.remainingSeconds(savedRemaining, startedAt, System.currentTimeMillis())
            } else {
                savedRemaining
            }

            when (
                LiveActivityForegroundPolicy.decideTimerLaunch(
                    action = serviceAction,
                    remainingSeconds = remaining,
                    isRunning = isRunning,
                    isFinished = isFinished,
                )
            ) {
                LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE -> {
                    appContext.startForegroundService(createForegroundIntent(appContext, serviceAction))
                }
                LiveActivityForegroundPolicy.LaunchMode.FINISH_WITHOUT_FGS -> {
                    finishWithoutForeground(appContext)
                }
                LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS -> {
                    if (serviceAction == ACTION_RESET) {
                        prefs.edit()
                            .putBoolean("isRunning", false)
                            .putBoolean("isFinished", false)
                            .putInt("remainingSec", total)
                            .putLong("startedAt", 0L)
                            .apply()
                        stopWithoutForeground(appContext, removeNotification = true)
                        broadcastTimerState(appContext)
                    } else {
                        if (isRunning) {
                            prefs.edit()
                                .putBoolean("isRunning", false)
                                .putLong("startedAt", 0L)
                                .apply()
                        }
                        stopWithoutForeground(appContext, removeNotification = !isFinished)
                    }
                }
            }
        }

        private fun finishWithoutForeground(context: Context) {
            val appContext = context.applicationContext
            NotificationHelper.createNotificationChannels(appContext)
            val prefs = appContext.getSharedPreferences("timer_state", Context.MODE_PRIVATE)
            val total = prefs.getInt("totalSec", 300).coerceAtLeast(1)
            prefs.edit()
                .putBoolean("isRunning", false)
                .putBoolean("isFinished", true)
                .putInt("remainingSec", 0)
                .putLong("startedAt", 0L)
                .apply()
            appContext.stopService(Intent(appContext, TimerLiveActivityService::class.java))
            if (canPostNotification(appContext)) {
                val notif = buildNotification(
                    context = appContext,
                    remaining = 0,
                    total = total,
                    running = false,
                    progress = null,
                    chipText = null,
                )
                try {
                    NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notif)
                } catch (_: SecurityException) {
                    // Permission may be revoked concurrently on Android 13+
                }
            }
            broadcastTimerState(appContext)
        }

        private fun stopWithoutForeground(context: Context, removeNotification: Boolean) {
            val appContext = context.applicationContext
            if (removeNotification) {
                NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
            }
            appContext.stopService(Intent(appContext, TimerLiveActivityService::class.java))
        }

        private fun canPostNotification(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED

        private fun broadcastTimerState(context: Context) {
            context.sendBroadcast(
                Intent(TimeActivityContract.ACTION_STATE_CHANGED)
                    .setPackage(context.packageName)
                    .putExtra(TimeActivityContract.EXTRA_KIND, TimeActivityContract.KIND_TIMER),
            )
            com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(context.applicationContext)
        }

        private fun buildNotification(
            context: Context,
            remaining: Int,
            total: Int,
            running: Boolean,
            progress: Int?,
            chipText: String?,
        ): Notification {
            val open = PendingIntent.getActivity(
                context,
                2100,
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TAB, TimeActivityContract.KIND_TIMER),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val toggle = PendingIntent.getService(
                context,
                2101,
                Intent(context, TimerLiveActivityService::class.java).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val add = PendingIntent.getService(
                context,
                2102,
                Intent(context, TimerLiveActivityService::class.java).setAction(ACTION_ADD_MINUTE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val reset = PendingIntent.getService(
                context,
                2103,
                Intent(context, TimerLiveActivityService::class.java).setAction(ACTION_RESET),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val dismissed = PendingIntent.getService(
                context,
                2104,
                Intent(context, TimerLiveActivityService::class.java).setAction(ACTION_NOTIFICATION_DISMISSED),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val builder = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID_TIMER)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(if (remaining == 0) "計時完成" else "計時器")
                .setContentText(if (running) "剩餘時間" else if (remaining == 0) "時間到" else "已暫停")
                .setContentIntent(open)
                .setOngoing(remaining > 0)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setWhen(if (running) System.currentTimeMillis() + remaining * 1000L else System.currentTimeMillis())
                .setUsesChronometer(running)
                .setChronometerCountDown(running)
                .setShowWhen(running)
                .apply {
                    if (remaining > 0) {
                        setDeleteIntent(dismissed)
                        addAction(0, if (running) "暫停" else "繼續", toggle)
                        addAction(0, "+1 分鐘", add)
                        addAction(0, "停止", reset)
                    }
                }

            LiveUpdateNotificationBridge.applyLiveUpdateSafely(
                builder = builder,
                request = LiveUpdateNotificationBridge.LiveUpdateRequest(
                    kind = LiveUpdateNotificationBridge.Kind.TIMER,
                    isOngoing = remaining > 0,
                    requestPromoted = remaining > 0,
                    shortCriticalText = chipText,
                    progressPercent = if (remaining > 0) progress ?: LiveUpdateSpec.computeTimerProgress(total, remaining) else null,
                ),
            )
            return builder.build()
        }
    }

    private val prefs by lazy { getSharedPreferences("timer_state", Context.MODE_PRIVATE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var finishJob: Job? = null
    private var progressTickerJob: Job? = null
    private var lastPostedProgress: Int? = null
    private var lastPostedChipText: String? = null
    private var notificationDismissedByUser: Boolean = false
    private var lastObservedStartedAt: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val startedAsForeground = intent?.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false) ?: false
        when (intent?.action) {
            ACTION_TOGGLE -> {
                notificationDismissedByUser = false
                lastPostedProgress = null
                lastPostedChipText = null
                toggle()
            }
            ACTION_ADD_MINUTE -> {
                notificationDismissedByUser = false
                lastPostedProgress = null
                lastPostedChipText = null
                addMinute()
            }
            ACTION_RESET -> {
                val handling = LiveActivityForegroundPolicy.decideTimerServiceHandling(
                    action = ACTION_RESET,
                    remainingSeconds = 0,
                    isRunning = false,
                    isFinished = false,
                    notificationDismissedByUser = notificationDismissedByUser,
                    startedAsForeground = startedAsForeground,
                ) as LiveActivityForegroundPolicy.TimerServiceHandling.ResetAndStop
                resetAndStop(handling.foregroundContract)
                return START_NOT_STICKY
            }
            ACTION_NOTIFICATION_DISMISSED -> {
                val handling = LiveActivityForegroundPolicy.decideTimerServiceHandling(
                    action = ACTION_NOTIFICATION_DISMISSED,
                    remainingSeconds = currentRemaining(),
                    isRunning = prefs.getBoolean("isRunning", false),
                    isFinished = prefs.getBoolean("isFinished", false),
                    notificationDismissedByUser = notificationDismissedByUser,
                    startedAsForeground = startedAsForeground,
                ) as LiveActivityForegroundPolicy.TimerServiceHandling.DismissNotificationOnly
                handleNotificationDismissed(handling.mustFulfillForegroundContractFirst)
                return START_STICKY
            }
            ACTION_SYNC -> {
                // ACTION_SYNC 僅於使用者在 App 內主動操作計時器時透過 startForegroundService 呼叫；
                // 重置滑掉旗標可確保恢復通知並滿足 startForegroundService 必呼叫 startForeground 的系統契約。
                notificationDismissedByUser = false
                lastPostedProgress = null
                lastPostedChipText = null
            }
            else -> {
                val startedAt = prefs.getLong("startedAt", 0L)
                if (startedAt > 0L && startedAt != lastObservedStartedAt) {
                    notificationDismissedByUser = false
                    lastPostedProgress = null
                    lastPostedChipText = null
                }
            }
        }
        refresh(startedAsForeground = startedAsForeground)
        return START_STICKY
    }

    private fun currentTotalSeconds(): Int = prefs.getInt("totalSec", 300).coerceAtLeast(1)

    private fun currentRemaining(): Int {
        val saved = prefs.getInt("remainingSec", currentTotalSeconds())
        if (!prefs.getBoolean("isRunning", false)) return saved
        val startedAt = prefs.getLong("startedAt", 0L)
        return TimeActivityMath.remainingSeconds(saved, startedAt, System.currentTimeMillis())
    }

    private fun toggle() {
        val remaining = currentRemaining()
        val running = prefs.getBoolean("isRunning", false)
        val newStartedAt = if (!running && remaining > 0) System.currentTimeMillis() else 0L
        prefs.edit()
            .putBoolean("isRunning", !running && remaining > 0)
            .putBoolean("isFinished", false)
            .putInt("remainingSec", remaining)
            .putLong("startedAt", newStartedAt)
            .apply()
        broadcastState()
    }

    private fun addMinute() {
        val remaining = currentRemaining() + 60
        val running = prefs.getBoolean("isRunning", false)
        prefs.edit()
            .putInt("totalSec", prefs.getInt("totalSec", 0) + 60)
            .putInt("remainingSec", remaining)
            .putBoolean("isFinished", false)
            .putLong("startedAt", if (running) System.currentTimeMillis() else 0L)
            .apply()
        broadcastState()
    }

    private fun startForegroundWithNotification(notif: Notification) {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notif,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            },
        )
    }

    private fun handleNotificationDismissed(mustFulfillForegroundContractFirst: Boolean) {
        if (mustFulfillForegroundContractFirst) {
            val remaining = currentRemaining()
            val total = currentTotalSeconds().coerceAtLeast(remaining)
            val running = prefs.getBoolean("isRunning", false) && remaining > 0
            startForegroundWithNotification(
                notification(
                    remaining = remaining,
                    total = total,
                    running = running,
                    progress = null,
                    chipText = null,
                )
            )
        }
        notificationDismissedByUser = true
        progressTickerJob?.cancel()
        progressTickerJob = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
    }

    private fun refresh(startedAsForeground: Boolean = false) {
        finishJob?.cancel()
        progressTickerJob?.cancel()
        val remaining = currentRemaining()
        val total = currentTotalSeconds().coerceAtLeast(remaining)
        val isFinished = prefs.getBoolean("isFinished", false)
        val running = prefs.getBoolean("isRunning", false) && remaining > 0 && !isFinished
        lastObservedStartedAt = prefs.getLong("startedAt", 0L)

        when (
            val handling = LiveActivityForegroundPolicy.decideTimerServiceHandling(
                action = null,
                remainingSeconds = remaining,
                isRunning = running,
                isFinished = isFinished,
                notificationDismissedByUser = notificationDismissedByUser,
                startedAsForeground = startedAsForeground,
            )
        ) {
            is LiveActivityForegroundPolicy.TimerServiceHandling.FinishAndStop -> {
                finish(handling.foregroundContract)
                return
            }
            is LiveActivityForegroundPolicy.TimerServiceHandling.ResetAndStop -> {
                resetAndStop(handling.foregroundContract)
                return
            }
            is LiveActivityForegroundPolicy.TimerServiceHandling.DismissNotificationOnly -> {
                handleNotificationDismissed(handling.mustFulfillForegroundContractFirst)
                return
            }
            is LiveActivityForegroundPolicy.TimerServiceHandling.RunForeground -> {
                if (handling.postForegroundNotification) {
                    notificationDismissedByUser = false
                    val showChipWhenRunning = LiveUpdateNotificationBridge.requiresExplicitRunningChipText()
                    val progress = LiveUpdateSpec.computeTimerProgress(total, remaining)
                    val chipText = LiveUpdateSpec.resolveTimerChipText(
                        remainingSeconds = remaining,
                        running = running,
                        showChipWhenRunning = showChipWhenRunning,
                    )
                    val notif = notification(
                        remaining = remaining,
                        total = total,
                        running = running,
                        progress = progress,
                        chipText = chipText,
                    )
                    lastPostedProgress = progress
                    lastPostedChipText = chipText
                    startForegroundWithNotification(notif)
                    LiveUpdateNotificationBridge.scheduleDiagnostics(
                        scope = scope,
                        context = this,
                        kind = LiveUpdateNotificationBridge.Kind.TIMER,
                        notificationId = NOTIFICATION_ID,
                        notification = notif,
                        channelId = NotificationHelper.CHANNEL_ID_TIMER,
                        shortCriticalText = chipText,
                    )
                }

                if (handling.scheduleCompletionAndTicker) {
                    finishJob = scope.launch {
                        delay(remaining * 1000L + 250L)
                        finish(LiveActivityForegroundPolicy.ForegroundExitAction.NONE)
                    }
                    if (!notificationDismissedByUser) {
                        startProgressTicker(total)
                    }
                }
            }
        }
    }

    private fun isDeviceInteractive(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true

    private fun startProgressTicker(totalSeconds: Int) {
        val showChipWhenRunning = LiveUpdateNotificationBridge.requiresExplicitRunningChipText()
        val fallbackIntervalMs = LiveUpdateSpec.computeTimerProgressTickIntervalMs(totalSeconds)
        progressTickerJob = scope.launch {
            while (isActive) {
                val intervalMs = if (showChipWhenRunning) {
                    LiveUpdateSpec.computeRunningChipTickIntervalMs(isDeviceInteractive())
                } else {
                    fallbackIntervalMs
                }
                delay(intervalMs)
                if (notificationDismissedByUser) break
                val remaining = currentRemaining()
                val running = prefs.getBoolean("isRunning", false) && remaining > 0
                if (!running) break

                val total = currentTotalSeconds().coerceAtLeast(remaining)
                val progress = LiveUpdateSpec.computeTimerProgress(total, remaining)
                val chipText = LiveUpdateSpec.resolveTimerChipText(
                    remainingSeconds = remaining,
                    running = true,
                    showChipWhenRunning = showChipWhenRunning,
                )
                if (
                    LiveUpdateSpec.shouldPostLiveUpdate(
                        lastPostedProgress = lastPostedProgress,
                        currentProgress = progress,
                        lastPostedChipText = lastPostedChipText,
                        currentChipText = chipText,
                    )
                ) {
                    lastPostedProgress = progress
                    lastPostedChipText = chipText
                    if (
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            this@TimerLiveActivityService,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        NotificationManagerCompat.from(this@TimerLiveActivityService).notify(
                            NOTIFICATION_ID,
                            notification(
                                remaining = remaining,
                                total = total,
                                running = true,
                                progress = progress,
                                chipText = chipText,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun finish(
        foregroundContract: LiveActivityForegroundPolicy.ForegroundExitAction =
            LiveActivityForegroundPolicy.ForegroundExitAction.NONE,
    ) {
        finishJob?.cancel()
        progressTickerJob?.cancel()
        lastPostedProgress = null
        lastPostedChipText = null
        notificationDismissedByUser = false
        prefs.edit()
            .putBoolean("isRunning", false)
            .putBoolean("isFinished", true)
            .putInt("remainingSec", 0)
            .putLong("startedAt", 0L)
            .apply()
        val notif = notification(
            remaining = 0,
            total = currentTotalSeconds(),
            running = false,
            progress = null,
            chipText = null,
        )
        if (foregroundContract == LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_DETACH) {
            startForegroundWithNotification(notif)
            if (canPostNotification(this)) {
                LiveUpdateNotificationBridge.scheduleDiagnostics(
                    scope = scope,
                    context = this,
                    kind = LiveUpdateNotificationBridge.Kind.TIMER,
                    notificationId = NOTIFICATION_ID,
                    notification = notif,
                    channelId = NotificationHelper.CHANNEL_ID_TIMER,
                    shortCriticalText = null,
                )
            }
        } else if (canPostNotification(this)) {
            try {
                NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notif)
            } catch (_: SecurityException) {
                // Permission may be revoked concurrently on Android 13+
            }
            LiveUpdateNotificationBridge.scheduleDiagnostics(
                scope = scope,
                context = this,
                kind = LiveUpdateNotificationBridge.Kind.TIMER,
                notificationId = NOTIFICATION_ID,
                notification = notif,
                channelId = NotificationHelper.CHANNEL_ID_TIMER,
                shortCriticalText = null,
            )
        }
        broadcastState()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun resetAndStop(
        foregroundContract: LiveActivityForegroundPolicy.ForegroundExitAction =
            LiveActivityForegroundPolicy.ForegroundExitAction.NONE,
    ) {
        finishJob?.cancel()
        progressTickerJob?.cancel()
        lastPostedProgress = null
        lastPostedChipText = null
        notificationDismissedByUser = false
        lastObservedStartedAt = 0L
        val total = prefs.getInt("totalSec", 300)
        prefs.edit()
            .putBoolean("isRunning", false)
            .putBoolean("isFinished", false)
            .putInt("remainingSec", total)
            .putLong("startedAt", 0L)
            .apply()
        if (foregroundContract == LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_REMOVE) {
            startForegroundWithNotification(
                notification(
                    remaining = 0,
                    total = total.coerceAtLeast(1),
                    running = false,
                    progress = null,
                    chipText = null,
                )
            )
        }
        broadcastState()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(
        remaining: Int,
        total: Int,
        running: Boolean,
        progress: Int?,
        chipText: String?,
    ): Notification = buildNotification(
        context = this,
        remaining = remaining,
        total = total,
        running = running,
        progress = progress,
        chipText = chipText,
    )

    private fun broadcastState() {
        broadcastTimerState(this)
    }

    override fun onDestroy() {
        finishJob?.cancel()
        progressTickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
