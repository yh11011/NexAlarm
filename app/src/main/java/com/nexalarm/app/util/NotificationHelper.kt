package com.nexalarm.app.util

import android.Manifest
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat

/**
 * 通知管理工具
 * 負責建立通知頻道、檢查通知與全螢幕權限，以及提供背景啟動選項
 */
object NotificationHelper {

    private const val LEGACY_CHANNEL_ID_ALARM = "alarm_channel"

    // 通知頻道 ID
    const val CHANNEL_ID_ALARM = "alarm_ringing_channel"
    const val CHANNEL_ID_REMINDER = "reminder_channel"
    const val CHANNEL_ID_STOPWATCH = "stopwatch_channel"
    const val CHANNEL_ID_TIMER = "timer_channel"

    /**
     * 建立所有通知頻道
     */
    fun createNotificationChannels(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager

        runCatching { notificationManager.deleteNotificationChannel(LEGACY_CHANNEL_ID_ALARM) }

        // 鬧鐘頻道
        val alarmChannel = NotificationChannel(
            CHANNEL_ID_ALARM,
            "鬧鐘",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "鬧鐘響鈴通知"
            setSound(null, null) // 使用自訂音效
            enableVibration(false) // 使用自訂震動
            setBypassDnd(true) // 可繞過勿擾模式
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        // 提醒頻道
        val reminderChannel = NotificationChannel(
            CHANNEL_ID_REMINDER,
            "提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "一般提醒通知"
        }

        // 碼錶前台服務頻道
        val stopwatchChannel = NotificationChannel(
            CHANNEL_ID_STOPWATCH,
            "碼錶",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "碼錶運行中"
            setShowBadge(false)
        }

        // 計時器前台服務頻道
        val timerChannel = NotificationChannel(
            CHANNEL_ID_TIMER,
            "計時器",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "計時器運行中"
            setShowBadge(false)
        }

        notificationManager.createNotificationChannels(
            listOf(alarmChannel, reminderChannel, stopwatchChannel, timerChannel)
        )
    }

    /**
     * 檢查通知權限與應用程式通知總開關
     */
    fun hasNotificationPermission(context: Context): Boolean {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        if (!notificationManager.areNotificationsEnabled()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    /**
     * 確保鬧鐘通知頻道已建立並回傳該頻道
     */
    private fun getOrCreateAlarmChannel(context: Context): NotificationChannel? {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        var channel = notificationManager.getNotificationChannel(CHANNEL_ID_ALARM)
        if (channel == null) {
            createNotificationChannels(context)
            channel = notificationManager.getNotificationChannel(CHANNEL_ID_ALARM)
        }
        return channel
    }

    /**
     * 檢查鬧鐘通知頻道是否未被停用
     */
    fun isAlarmChannelEnabled(context: Context): Boolean {
        val channel = getOrCreateAlarmChannel(context)
        return channel != null && channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * 檢查鬧鐘通知頻道是否維持高重要性（可彈出橫幅）
     */
    fun isAlarmChannelHighImportance(context: Context): Boolean {
        val channel = getOrCreateAlarmChannel(context)
        return channel != null && channel.importance >= NotificationManager.IMPORTANCE_HIGH
    }

    /**
     * 檢查目前是否可正常發出鬧鐘通知
     */
    fun canPostAlarmNotification(context: Context): Boolean =
        hasNotificationPermission(context) && isAlarmChannelEnabled(context)

    /**
     * 檢查目前是否可保證彈出頂部橫幅通知（HUN）：
     * 需同時具備通知權限、高重要性鬧鐘頻道、全螢幕通知權限（避免系統剝離 fullScreenIntent 導致靜音頻道不彈出），
     * 以及未被勿擾模式攔截。
     */
    fun canShowHeadsUpAlarmNotification(context: Context): Boolean {
        if (!canPostAlarmNotification(context)) return false
        if (!isAlarmChannelHighImportance(context)) return false
        if (!hasFullScreenIntentPermission(context)) return false

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        val channel = getOrCreateAlarmChannel(context) ?: return false
        val dndAllowsNotification =
            notificationManager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL ||
                channel.canBypassDnd()
        return dndAllowsNotification
    }

    /**
     * 檢查指定 ID 的鬧鐘通知目前是否確實存在於系統通知欄中
     */
    fun hasActiveAlarmNotification(context: Context, notificationId: Int): Boolean {
        if (!canPostAlarmNotification(context)) return false
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        return runCatching {
            notificationManager.activeNotifications.any { it.id == notificationId }
        }.getOrDefault(false)
    }

    /**
     * 檢查全螢幕通知權限
     * Android 14+ 需要額外權限
     */
    fun hasFullScreenIntentPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            return notificationManager.canUseFullScreenIntent()
        }
        return true
    }

    /**
     * 建立 PendingIntent 時使用的背景啟動 Activity 授權選項（Android 14+）
     */
    fun creatorBackgroundActivityOptions(): Bundle? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA -> {
            ActivityOptions.makeBasic()
                .setPendingIntentCreatorBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                )
                .toBundle()
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            @Suppress("DEPRECATION")
            ActivityOptions.makeBasic()
                .setPendingIntentCreatorBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
        }
        else -> null
    }

    /**
     * 呼叫 PendingIntent.send() 時使用的背景啟動 Activity 授權選項（Android 14+）
     */
    fun senderBackgroundActivityOptions(): Bundle? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA -> {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                )
                .toBundle()
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            @Suppress("DEPRECATION")
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
        }
        else -> null
    }
}

