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
        const val EXTRA_STARTED_AS_FOREGROUND = "com.nexalarm.app.stopwatch.STARTED_AS_FOREGROUND"
        private const val NOTIFICATION_ID = 2201

        fun createForegroundIntent(context: Context, action: String): Intent =
            Intent(context, StopwatchLiveActivityService::class.java)
                .setAction(action)
                .putExtra(EXTRA_STARTED_AS_FOREGROUND, true)

        fun sync(context: Context) {
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences("stopwatch_state", Context.MODE_PRIVATE)
            val accumulated = prefs.getLong("accumulatedTime", 0L)
            val startedAt = prefs.getLong("startedAt", 0L)
            val isRunning = prefs.getBoolean("isRunning", false)
            val elapsed = if (isRunning && startedAt > 0L) {
                TimeActivityMath.elapsedMillis(accumulated, startedAt, System.currentTimeMillis())
            } else {
                accumulated
            }
            when (
                LiveActivityForegroundPolicy.decideStopwatchLaunch(
                    action = ACTION_SYNC,
                    elapsedMillis = elapsed,
                    isRunning = isRunning,
                )
            ) {
                LiveActivityForegroundPolicy.LaunchMode.START_FOREGROUND_SERVICE -> {
                    appContext.startForegroundService(createForegroundIntent(appContext, ACTION_SYNC))
                }
                LiveActivityForegroundPolicy.LaunchMode.FINISH_WITHOUT_FGS,
                LiveActivityForegroundPolicy.LaunchMode.STOP_WITHOUT_FGS -> {
                    NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
                    appContext.stopService(Intent(appContext, StopwatchLiveActivityService::class.java))
                }
            }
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
        val startedAsForeground = intent?.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false) ?: false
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
                val handling = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
                    action = ACTION_RESET,
                    elapsedMillis = 0L,
                    isRunning = false,
                    notificationDismissedByUser = notificationDismissedByUser,
                    startedAsForeground = startedAsForeground,
                ) as LiveActivityForegroundPolicy.StopwatchServiceHandling.ResetAndStop
                resetAndStop(handling.foregroundContract)
                return START_NOT_STICKY
            }
            ACTION_NOTIFICATION_DISMISSED -> {
                val handling = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
                    action = ACTION_NOTIFICATION_DISMISSED,
                    elapsedMillis = elapsed(),
                    isRunning = prefs.getBoolean("isRunning", false),
                    notificationDismissedByUser = notificationDismissedByUser,
                    startedAsForeground = startedAsForeground,
                ) as LiveActivityForegroundPolicy.StopwatchServiceHandling.DismissNotificationOnly
                handleNotificationDismissed(handling.mustFulfillForegroundContractFirst)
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
        refresh(startedAsForeground = startedAsForeground)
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
            startForegroundWithNotification(
                notification(
                    elapsed = elapsed(),
                    running = prefs.getBoolean("isRunning", false),
                    chipText = null,
                )
            )
        }
        notificationDismissedByUser = true
        chipTickerJob?.cancel()
        chipTickerJob = null
        lastPostedChipText = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
    }

    private fun resetAndStop(
        foregroundContract: LiveActivityForegroundPolicy.ForegroundExitAction =
            LiveActivityForegroundPolicy.ForegroundExitAction.NONE,
    ) {
        chipTickerJob?.cancel()
        chipTickerJob = null
        lastPostedChipText = null
        notificationDismissedByUser = false
        lastObservedStartedAt = 0L
        prefs.edit().clear().apply()
        if (foregroundContract == LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_REMOVE) {
            startForegroundWithNotification(notification(elapsed = 0L, running = false, chipText = null))
        }
        broadcastState()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun isDeviceInteractive(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true

    private fun refresh(startedAsForeground: Boolean = false) {
        chipTickerJob?.cancel()
        val value = elapsed()
        val running = prefs.getBoolean("isRunning", false)
        lastObservedStartedAt = prefs.getLong("startedAt", 0L)

        when (
            val handling = LiveActivityForegroundPolicy.decideStopwatchServiceHandling(
                action = null,
                elapsedMillis = value,
                isRunning = running,
                notificationDismissedByUser = notificationDismissedByUser,
                startedAsForeground = startedAsForeground,
            )
        ) {
            is LiveActivityForegroundPolicy.StopwatchServiceHandling.StopIdle -> {
                notificationDismissedByUser = false
                lastPostedChipText = null
                if (handling.foregroundContract == LiveActivityForegroundPolicy.ForegroundExitAction.START_FOREGROUND_THEN_REMOVE) {
                    startForegroundWithNotification(notification(elapsed = 0L, running = false, chipText = null))
                    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                }
                stopSelf()
                return
            }
            is LiveActivityForegroundPolicy.StopwatchServiceHandling.ResetAndStop -> {
                resetAndStop(handling.foregroundContract)
                return
            }
            is LiveActivityForegroundPolicy.StopwatchServiceHandling.DismissNotificationOnly -> {
                handleNotificationDismissed(handling.mustFulfillForegroundContractFirst)
                return
            }
            is LiveActivityForegroundPolicy.StopwatchServiceHandling.RunForeground -> {
                if (!handling.postForegroundNotification) return
                notificationDismissedByUser = false
                val showChipWhenRunning = LiveUpdateNotificationBridge.requiresExplicitRunningChipText()
                val chipText = LiveUpdateSpec.resolveStopwatchChipText(
                    elapsedMillis = value,
                    running = running,
                    showChipWhenRunning = showChipWhenRunning,
                )
                lastPostedChipText = chipText
                val notif = notification(value, running, chipText)
                startForegroundWithNotification(notif)
                LiveUpdateNotificationBridge.scheduleDiagnostics(
                    scope = scope,
                    context = this,
                    kind = LiveUpdateNotificationBridge.Kind.STOPWATCH,
                    notificationId = NOTIFICATION_ID,
                    notification = notif,
                    channelId = NotificationHelper.CHANNEL_ID_STOPWATCH,
                    shortCriticalText = chipText,
                )

                if (handling.startChipTicker && showChipWhenRunning) {
                    startChipTicker()
                }
            }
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
