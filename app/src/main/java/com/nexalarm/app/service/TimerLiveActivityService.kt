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
        private const val NOTIFICATION_ID = 2101

        fun sync(context: Context) {
            context.startForegroundService(Intent(context, TimerLiveActivityService::class.java).setAction(ACTION_SYNC))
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
                resetAndStop()
                return START_NOT_STICKY
            }
            ACTION_NOTIFICATION_DISMISSED -> {
                handleNotificationDismissed()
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
        refresh()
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
            .putLong("startedAt", if (running) System.currentTimeMillis() else 0L)
            .apply()
        broadcastState()
    }

    private fun handleNotificationDismissed() {
        notificationDismissedByUser = true
        progressTickerJob?.cancel()
        progressTickerJob = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
    }

    private fun refresh() {
        finishJob?.cancel()
        progressTickerJob?.cancel()
        val remaining = currentRemaining()
        val total = currentTotalSeconds().coerceAtLeast(remaining)
        val running = prefs.getBoolean("isRunning", false) && remaining > 0
        lastObservedStartedAt = prefs.getLong("startedAt", 0L)

        if (!running && remaining <= 0) {
            finish()
            return
        }

        if (!notificationDismissedByUser) {
            val showChipWhenRunning = LiveUpdateNotificationBridge.requiresExplicitRunningChipText()
            val progress = LiveUpdateSpec.computeTimerProgress(total, remaining)
            val chipText = LiveUpdateSpec.resolveTimerChipText(
                remainingSeconds = remaining,
                running = running,
                showChipWhenRunning = showChipWhenRunning,
            )
            val notif = notification(remaining = remaining, total = total, running = running, progress = progress, chipText = chipText)
            lastPostedProgress = progress
            lastPostedChipText = chipText
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notif,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else 0,
            )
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

        if (running) {
            finishJob = scope.launch {
                delay(remaining * 1000L + 250L)
                finish()
            }
            if (!notificationDismissedByUser) {
                startProgressTicker(total)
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

    private fun finish() {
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
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            val notif = notification(
                remaining = 0,
                total = currentTotalSeconds(),
                running = false,
                progress = null,
                chipText = null,
            )
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notif)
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
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun resetAndStop() {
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
        broadcastState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(
        remaining: Int,
        total: Int,
        running: Boolean,
        progress: Int?,
        chipText: String?,
    ): Notification {
        val open = PendingIntent.getActivity(
            this,
            2100,
            Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TAB, TimeActivityContract.KIND_TIMER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val toggle = PendingIntent.getService(
            this,
            2101,
            Intent(this, TimerLiveActivityService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val add = PendingIntent.getService(
            this,
            2102,
            Intent(this, TimerLiveActivityService::class.java).setAction(ACTION_ADD_MINUTE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val reset = PendingIntent.getService(
            this,
            2103,
            Intent(this, TimerLiveActivityService::class.java).setAction(ACTION_RESET),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissed = PendingIntent.getService(
            this,
            2104,
            Intent(this, TimerLiveActivityService::class.java).setAction(ACTION_NOTIFICATION_DISMISSED),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID_TIMER)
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

    private fun broadcastState() {
        sendBroadcast(
            Intent(TimeActivityContract.ACTION_STATE_CHANGED)
                .setPackage(packageName)
                .putExtra(TimeActivityContract.EXTRA_KIND, TimeActivityContract.KIND_TIMER),
        )
        com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(applicationContext)
    }

    override fun onDestroy() {
        finishJob?.cancel()
        progressTickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
