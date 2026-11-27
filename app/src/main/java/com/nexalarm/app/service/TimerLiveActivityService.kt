package com.nexalarm.app.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.nexalarm.app.MainActivity
import com.nexalarm.app.R
import com.nexalarm.app.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TimerLiveActivityService : Service() {

    companion object {
        const val ACTION_SYNC = "com.nexalarm.app.timer.SYNC"
        const val ACTION_TOGGLE = "com.nexalarm.app.timer.TOGGLE"
        const val ACTION_ADD_MINUTE = "com.nexalarm.app.timer.ADD_MINUTE"
        const val ACTION_RESET = "com.nexalarm.app.timer.RESET"
        private const val NOTIFICATION_ID = 2101

        fun sync(context: Context) {
            context.startForegroundService(Intent(context, TimerLiveActivityService::class.java).setAction(ACTION_SYNC))
        }
    }

    private val prefs by lazy { getSharedPreferences("timer_state", Context.MODE_PRIVATE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var finishJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> toggle()
            ACTION_ADD_MINUTE -> addMinute()
            ACTION_RESET -> resetAndStop()
        }
        if (intent?.action != ACTION_RESET) refresh()
        return START_STICKY
    }

    private fun currentRemaining(): Int {
        val saved = prefs.getInt("remainingSec", prefs.getInt("totalSec", 300))
        if (!prefs.getBoolean("isRunning", false)) return saved
        val startedAt = prefs.getLong("startedAt", 0L)
        return TimeActivityMath.remainingSeconds(saved, startedAt, System.currentTimeMillis())
    }

    private fun toggle() {
        val remaining = currentRemaining()
        val running = prefs.getBoolean("isRunning", false)
        prefs.edit()
            .putBoolean("isRunning", !running && remaining > 0)
            .putBoolean("isFinished", false)
            .putInt("remainingSec", remaining)
            .putLong("startedAt", if (!running && remaining > 0) System.currentTimeMillis() else 0L)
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

    private fun refresh() {
        finishJob?.cancel()
        val remaining = currentRemaining()
        val running = prefs.getBoolean("isRunning", false) && remaining > 0
        if (!running && remaining <= 0) {
            finish()
            return
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(remaining, running),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else 0,
        )
        if (running) {
            finishJob = scope.launch {
                delay(remaining * 1000L + 250L)
                finish()
            }
        }
    }

    private fun finish() {
        prefs.edit()
            .putBoolean("isRunning", false)
            .putBoolean("isFinished", true)
            .putInt("remainingSec", 0)
            .putLong("startedAt", 0L)
            .apply()
        if (
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification(0, false))
        }
        broadcastState()
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun resetAndStop() {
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

    private fun notification(remaining: Int, running: Boolean): Notification {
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
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID_TIMER)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(if (remaining == 0) "計時完成" else "計時器")
            .setContentText(if (running) "剩餘時間" else if (remaining == 0) "時間到" else "已暫停")
            .setContentIntent(open)
            .setOngoing(remaining > 0)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setWhen(if (running) System.currentTimeMillis() + remaining * 1000L else System.currentTimeMillis())
            .setUsesChronometer(running)
            .setChronometerCountDown(running)
            .setShowWhen(running)
            .setRequestPromotedOngoing(remaining > 0)
            .apply {
                if (remaining > 0) {
                    addAction(0, if (running) "暫停" else "繼續", toggle)
                    addAction(0, "+1 分鐘", add)
                    addAction(0, "停止", reset)
                }
            }
            .build()
    }

    private fun broadcastState() {
        sendBroadcast(
            Intent(TimeActivityContract.ACTION_STATE_CHANGED)
                .setPackage(packageName)
                .putExtra(TimeActivityContract.EXTRA_KIND, TimeActivityContract.KIND_TIMER),
        )
    }

    override fun onDestroy() {
        finishJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
