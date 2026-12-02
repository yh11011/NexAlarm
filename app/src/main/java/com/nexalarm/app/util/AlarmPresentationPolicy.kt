package com.nexalarm.app.util

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import com.nexalarm.app.NexAlarmApp

enum class AlarmNotificationAction {
    SNOOZE,
    DISMISS,
}

data class AlarmAudioHapticPlan(
    val shouldPlayRingtone: Boolean,
    val shouldVibrate: Boolean,
)

object AlarmPresentationPolicy {

    /**
     * 決定鬧鐘響鈴時的音效與震動行為：
     * - 會議模式啟用時完全靜音（不播放鈴聲、也不震動），僅保留視覺通知或全螢幕畫面
     * - 非會議模式時，依單一鬧鐘是否僅震動／靜音鈴聲決定音效，並維持震動提醒
     */
    fun resolveAudioHapticPlan(
        vibrateOnly: Boolean,
        meetingModeActive: Boolean,
        ringtoneUri: String,
    ): AlarmAudioHapticPlan {
        if (meetingModeActive) {
            return AlarmAudioHapticPlan(
                shouldPlayRingtone = false,
                shouldVibrate = false,
            )
        }
        return AlarmAudioHapticPlan(
            shouldPlayRingtone = !vibrateOnly && ringtoneUri != "__silent__",
            shouldVibrate = true,
        )
    }

    /**
     * 在以下任一情境自動啟動全螢幕響鈴介面：
     * - 螢幕關閉（非互動狀態）或處於鎖定畫面
     * - 無法保證頂部橫幅通知（HUN）可正常彈出（通知權限未授權、頻道被靜音／降級、缺少全螢幕通知權限或受勿擾模式阻擋）
     * - 使用者正開啟 NexAlarm 前景畫面
     *
     * 僅當手機已解鎖亮屏、處於其他 App，且系統確認可正常彈出頂部橫幅通知時，
     * 才以頂部橫幅通知呈現，確保任何時候響鈴皆有通知或全螢幕可供關閉。
     */
    fun shouldAutoLaunchFullScreen(
        isInteractive: Boolean,
        isKeyguardLocked: Boolean,
        canShowHeadsUpNotification: Boolean = true,
        isAppVisible: Boolean = false,
    ): Boolean = !isInteractive || isKeyguardLocked || !canShowHeadsUpNotification || isAppVisible

    fun shouldAutoLaunchFullScreen(context: Context): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        val isInteractive = powerManager?.isInteractive ?: true
        val isKeyguardLocked = keyguardManager?.isKeyguardLocked ?: false
        return shouldAutoLaunchFullScreen(
            isInteractive = isInteractive,
            isKeyguardLocked = isKeyguardLocked,
            canShowHeadsUpNotification = NotificationHelper.canShowHeadsUpAlarmNotification(context),
            isAppVisible = NexAlarmApp.isAppVisible,
        )
    }

    /**
     * 確認目前是否至少存在一種可供使用者關閉鬧鐘的介面（有效通知、全螢幕響鈴頁、或前景 App 橫幅）。
     */
    fun hasDismissSurface(
        hasActiveNotification: Boolean,
        isRingingActivityVisible: Boolean,
        isAppVisible: Boolean,
    ): Boolean = hasActiveNotification || isRingingActivityVisible || isAppVisible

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
