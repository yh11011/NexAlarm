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

class StopwatchLiveActivityService : Service() {

    companion object {
        const val ACTION_SYNC = "com.nexalarm.app.stopwatch.SYNC"
        const val ACTION_TOGGLE = "com.nexalarm.app.stopwatch.TOGGLE"
        const val ACTION_LAP = "com.nexalarm.app.stopwatch.LAP"
        const val ACTION_RESET = "com.nexalarm.app.stopwatch.RESET"
        const val ACTION_NOTIFICATION_DISMISSED = "com.nexalarm.app.stopwatch.NOTIFICATION_DISMISSED"
        private const val NOTIFICATION_ID = 2201

        fun sync(context: Context) {
            context.startForegroundService(Intent(context, StopwatchLiveActivityService::class.java).setAction(ACTION_SYNC))
        }
    }

    private val prefs by lazy { getSharedPreferences("stopwatch_state", Context.MODE_PRIVATE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var chipTickerJob: Job? = null
    private var lastPostedChipText: String? = null
    private var notificationDismissedByUser: Boolean = false
    private var lastObservedStartedAt: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> {
                notificationDismissedByUser = false
                toggle()
            }
            ACTION_LAP -> {
                notificationDismissedByUser = false
                lap()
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
                notificationDismissedByUser = false
            }
            else -> {
                val startedAt = prefs.getLong("startedAt", 0L)
                if (startedAt > 0L && startedAt != lastObservedStartedAt) {
                    notificationDismissedByUser = false
                }
            }
        }
        refresh()
        return START_STICKY
    }

    private fun elapsed(): Long {
        val accumulated = prefs.getLong("accumulatedTime", 0L)
        val startedAt = prefs.getLong("startedAt", 0L)
        return if (prefs.getBoolean("isRunning", false) && startedAt > 0L) {
            TimeActivityMath.elapsedMillis(accumulated, startedAt, System.currentTimeMillis())
        } else accumulated
    }

    private fun toggle() {
        val value = elapsed()
        val running = prefs.getBoolean("isRunning", false)
        prefs.edit()
            .putBoolean("isRunning", !running)
            .putLong("accumulatedTime", value)
            .putLong("startedAt", if (running) 0L else System.currentTimeMillis())
            .apply()
        broadcastState()
    }

    private fun lap() {
        if (!prefs.getBoolean("isRunning", false)) return
        val laps = prefs.getString("laps", "").orEmpty()
            .split(',')
            .mapNotNull(String::toLongOrNull)
        val lap = TimeActivityMath.currentLapMillis(elapsed(), laps)
        prefs.edit().putString("laps", (listOf(lap) + laps).joinToString(",")).apply()
        broadcastState()
    }

    private fun handleNotificationDismissed() {
        notificationDismissedByUser = true
        chipTickerJob?.cancel()
        chipTickerJob = null
        lastPostedChipText = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
    }

    private fun resetAndStop() {
        chipTickerJob?.cancel()
        chipTickerJob = null
        lastPostedChipText = null
        notificationDismissedByUser = false
        lastObservedStartedAt = 0L
        prefs.edit().clear().apply()
        broadcastState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun isDeviceInteractive(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true

    private fun refresh() {
        chipTickerJob?.cancel()
        val value = elapsed()
        val running = prefs.getBoolean("isRunning", false)
        lastObservedStartedAt = prefs.getLong("startedAt", 0L)
        if (!running && value == 0L) {
            notificationDismissedByUser = false
            lastPostedChipText = null
            stopSelf()
            return
        }
        if (notificationDismissedByUser) return

        val showChipWhenRunning = LiveUpdateNotificationBridge.requiresExplicitRunningChipText()
        val chipText = LiveUpdateSpec.resolveStopwatchChipText(
            elapsedMillis = value,
            running = running,
            showChipWhenRunning = showChipWhenRunning,
        )
        lastPostedChipText = chipText
        val notif = notification(value, running, chipText)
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
            kind = LiveUpdateNotificationBridge.Kind.STOPWATCH,
            notificationId = NOTIFICATION_ID,
            notification = notif,
            channelId = NotificationHelper.CHANNEL_ID_STOPWATCH,
            shortCriticalText = chipText,
        )

        if (running && showChipWhenRunning) {
            startChipTicker()
        }
    }

    private fun startChipTicker() {
        chipTickerJob = scope.launch {
            while (isActive) {
                delay(LiveUpdateSpec.computeRunningChipTickIntervalMs(isDeviceInteractive()))
                if (notificationDismissedByUser) break
                if (!prefs.getBoolean("isRunning", false)) break

                val value = elapsed()
                val chipText = LiveUpdateSpec.resolveStopwatchChipText(
                    elapsedMillis = value,
                    running = true,
                    showChipWhenRunning = true,
                )
                if (
                    LiveUpdateSpec.shouldPostLiveUpdate(
                        lastPostedProgress = null,
                        currentProgress = null,
                        lastPostedChipText = lastPostedChipText,
                        currentChipText = chipText,
                    )
                ) {
                    lastPostedChipText = chipText
                    if (
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            this@StopwatchLiveActivityService,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        NotificationManagerCompat.from(this@StopwatchLiveActivityService).notify(
                            NOTIFICATION_ID,
                            notification(value, running = true, chipText = chipText),
                        )
                    }
                }
            }
        }
    }

    private fun notification(elapsed: Long, running: Boolean, chipText: String?): Notification {
        val open = PendingIntent.getActivity(
            this,
            2200,
            Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TAB, TimeActivityContract.KIND_STOPWATCH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val toggle = action(2201, ACTION_TOGGLE)
        val lap = action(2202, ACTION_LAP)
        val reset = action(2203, ACTION_RESET)
        val dismissed = action(2204, ACTION_NOTIFICATION_DISMISSED)
        val builder = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID_STOPWATCH)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("碼錶")
            .setContentText(if (running) "計時中" else "已暫停 · ${format(elapsed)}")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setWhen(System.currentTimeMillis() - elapsed)
            .setUsesChronometer(running)
            .setShowWhen(running)
            .setDeleteIntent(dismissed)
            .addAction(0, if (running) "暫停" else "繼續", toggle)
            .apply { if (running) addAction(0, "分圈", lap) }
            .addAction(0, "停止", reset)

        LiveUpdateNotificationBridge.applyLiveUpdateSafely(
            builder = builder,
            request = LiveUpdateNotificationBridge.LiveUpdateRequest(
                kind = LiveUpdateNotificationBridge.Kind.STOPWATCH,
                isOngoing = true,
                requestPromoted = true,
                shortCriticalText = chipText,
                progressPercent = null,
            ),
        )
        return builder.build()
    }

    private fun action(requestCode: Int, action: String) = PendingIntent.getService(
        this,
        requestCode,
        Intent(this, StopwatchLiveActivityService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun broadcastState() {
        sendBroadcast(
            Intent(TimeActivityContract.ACTION_STATE_CHANGED)
                .setPackage(packageName)
                .putExtra(TimeActivityContract.EXTRA_KIND, TimeActivityContract.KIND_STOPWATCH),
        )
    }

    private fun format(ms: Long): String {
        val totalSeconds = ms / 1000L
        return "%02d:%02d:%02d".format(totalSeconds / 3600, (totalSeconds / 60) % 60, totalSeconds % 60)
    }

    override fun onDestroy() {
        chipTickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
