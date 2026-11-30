package com.nexalarm.app.util

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager

enum class AlarmNotificationAction {
    SNOOZE,
    DISMISS,
}

object AlarmPresentationPolicy {

    /**
     * 僅在螢幕關閉（非互動狀態）或處於鎖定畫面時自動啟動全螢幕響鈴介面；
     * 手機已解鎖亮屏時改彈出頂部橫幅通知，避免打斷使用者當前操作。
     */
    fun shouldAutoLaunchFullScreen(
        isInteractive: Boolean,
        isKeyguardLocked: Boolean,
    ): Boolean = !isInteractive || isKeyguardLocked

    fun shouldAutoLaunchFullScreen(context: Context): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        val isInteractive = powerManager?.isInteractive ?: true
        val isKeyguardLocked = keyguardManager?.isKeyguardLocked ?: false
        return shouldAutoLaunchFullScreen(
            isInteractive = isInteractive,
            isKeyguardLocked = isKeyguardLocked,
        )
    }

    /**
     * 鎖定畫面下攔截全螢幕響鈴介面的返回手勢，避免手誤滑掉畫面卻未關閉鬧鐘；
     * 已解鎖狀態允許返回退回橫幅通知模式。
     */
    fun shouldInterceptBackOnRingingScreen(isKeyguardLocked: Boolean): Boolean =
        isKeyguardLocked

    /**
     * 使用者在通知欄滑掉通知（Android 14+ deleteIntent）時，
     * 僅當該鬧鐘仍為當前正在響鈴的鬧鐘才執行關閉，避免按下「延後」移除通知時重複觸發。
     */
    fun shouldDismissOnNotificationSwipe(
        activeRingingAlarmId: Long?,
        swipedAlarmId: Long,
    ): Boolean = activeRingingAlarmId != null &&
        swipedAlarmId != -1L &&
        activeRingingAlarmId == swipedAlarmId

    /**
     * 解析鬧鐘的自訂名稱（標題與行程群組名稱）；若皆無則回傳 null。
     */
    fun resolveCustomTitleOrGroup(
        alarmTitle: String?,
        folderName: String?,
    ): String? {
        val cleanTitle = alarmTitle?.trim().orEmpty()
        val cleanFolder = folderName?.trim().orEmpty()
        return when {
            cleanTitle.isNotEmpty() && cleanFolder.isNotEmpty() -> {
                if (cleanTitle == cleanFolder) cleanTitle else "$cleanTitle ($cleanFolder)"
            }
            cleanTitle.isNotEmpty() -> cleanTitle
            cleanFolder.isNotEmpty() -> cleanFolder
            else -> null
        }
    }

    /**
     * 決定通知與橫幅左側顯示內容：
     * 有標題或行程群組名稱時顯示該名稱；皆無時顯示時間（HH:mm），不顯示多餘提示字。
     */
    fun resolveRingingDisplayLabel(
        alarmTitle: String?,
        folderName: String?,
        timeText: String,
    ): String = resolveCustomTitleOrGroup(alarmTitle, folderName) ?: timeText

    /**
     * 決定橫幅通知上要顯示的操作按鈕順序。
     */
    fun notificationActions(snoozeEnabled: Boolean): List<AlarmNotificationAction> =
        if (snoozeEnabled) {
            listOf(AlarmNotificationAction.SNOOZE, AlarmNotificationAction.DISMISS)
        } else {
            listOf(AlarmNotificationAction.DISMISS)
        }
}
