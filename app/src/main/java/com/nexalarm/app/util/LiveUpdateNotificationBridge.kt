package com.nexalarm.app.util

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 統一管理 Android 16 Live Updates（Promoted Ongoing Notifications）設定、例外隔離與延遲診斷日誌。
 */
object LiveUpdateNotificationBridge {

    const val LOG_TAG = "NexAlarmIsland"

    /**
     * 判斷目前執行裝置是否需在運行中主動填入 `shortCriticalText`（如小米 HyperOS 超級島）。
     */
    fun requiresExplicitRunningChipText(): Boolean =
        LiveUpdateSpec.requiresExplicitRunningChipText(Build.MANUFACTURER, Build.BRAND)

    enum class Kind(val wireName: String) {
        ALARM_RINGING("ALARM_RINGING"),
        TIMER("TIMER"),
        STOPWATCH("STOPWATCH"),
    }

    data class LiveUpdateRequest(
        val kind: Kind,
        val isOngoing: Boolean,
        val requestPromoted: Boolean,
        val shortCriticalText: String? = null,
        val progressPercent: Int? = null,
    )

    /**
     * 安全執行上島增強邏輯：捕獲任何 Throwable（包含 NoSuchMethodError / LinkageError / RuntimeException），
     * 確保上島程式碼異常時絕不中斷 startForeground()、鬧鐘響鈴或全螢幕顯示。
     */
    fun runSafely(
        operation: String,
        onError: ((Throwable) -> Unit)? = null,
        block: () -> Unit,
    ): Boolean = try {
        block()
        true
    } catch (t: Throwable) {
        if (onError != null) {
            onError(t)
        } else {
            runCatching { Log.w(LOG_TAG, "ISLAND_SAFE_FALLBACK|op=$operation|err=${t.javaClass.simpleName}:${t.message}") }
        }
        false
    }

    /**
     * 將 Live Update 屬性安全套用至已建立基礎欄位的 NotificationCompat.Builder。
     */
    fun applyLiveUpdateSafely(
        builder: NotificationCompat.Builder,
        request: LiveUpdateRequest,
    ) {
        runSafely("apply_${request.kind.wireName}") {
            builder.setRequestPromotedOngoing(request.requestPromoted)

            val chipText = request.shortCriticalText
            if (request.requestPromoted && !chipText.isNullOrEmpty()) {
                builder.setShortCriticalText(chipText)
            }

            val progress = request.progressPercent
            if (
                request.requestPromoted &&
                progress != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
            ) {
                val clamped = progress.coerceIn(0, LiveUpdateSpec.PROGRESS_MAX)
                val style = NotificationCompat.ProgressStyle()
                    .setProgress(clamped)
                    .setStyledByProgress(true)
                builder.setStyle(style)
            }
        }
    }

    /**
     * 於 notify() / startForeground() 後延遲查詢系統實際上島狀態，並輸出單行結構化診斷日誌。
     * - API < 36（Android 15 以下）之 Live Update 狀態統一記錄為 `unsupported`。
     * - 同時記錄 SDK_INT 與 SDK_INT_FULL（區分 36.0 / 36.1）。
     */
    fun scheduleDiagnostics(
        scope: CoroutineScope?,
        context: Context,
        kind: Kind,
        notificationId: Int,
        notification: Notification,
        channelId: String,
        shortCriticalText: String?,
        delayMs: Long = LiveUpdateSpec.DIAGNOSTIC_QUERY_DELAY_MS,
    ) {
        val appContext = context.applicationContext
        scope?.launch {
            delay(delayMs)
            logDiagnosticsNow(
                context = appContext,
                kind = kind,
                notificationId = notificationId,
                notification = notification,
                channelId = channelId,
                shortCriticalText = shortCriticalText,
            )
        }
    }

    private fun logDiagnosticsNow(
        context: Context,
        kind: Kind,
        notificationId: Int,
        notification: Notification,
        channelId: String,
        shortCriticalText: String?,
    ) {
        runSafely("diag_${kind.wireName}") {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelImportance = nm.getNotificationChannel(channelId)?.importance ?: -1
            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val sdkInt = Build.VERSION.SDK_INT
            val sdkFull: String
            val canPostPromoted: String
            val promotable: String
            val promotedActive: String
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                val api36 = collectApi36Diagnostics(nm, notificationId, notification)
                sdkFull = api36.sdkFull
                canPostPromoted = api36.canPostPromoted
                promotable = api36.promotable
                promotedActive = api36.promotedActive
            } else {
                sdkFull = LiveUpdateSpec.formatSdkIntFull(sdkInt, null)
                canPostPromoted = "unsupported"
                promotable = "unsupported"
                promotedActive = "unsupported"
            }

            Log.i(
                LOG_TAG,
                "ISLAND_POST|kind=${kind.wireName}|id=$notificationId" +
                    "|sdk=$sdkInt|sdkFull=$sdkFull|release=${Build.VERSION.RELEASE}" +
                    "|mfr=${Build.MANUFACTURER}|model=${Build.MODEL}" +
                    "|channel=$channelId|imp=$channelImportance|ongoing=$isOngoing" +
                    "|chip=${shortCriticalText ?: "null"}" +
                    "|canPostPromoted=$canPostPromoted|promotable=$promotable|promotedActive=$promotedActive",
            )
        }
    }

    private data class Api36Diagnostics(
        val sdkFull: String,
        val canPostPromoted: String,
        val promotable: String,
        val promotedActive: String,
    )

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun collectApi36Diagnostics(
        nm: NotificationManager,
        notificationId: Int,
        notification: Notification,
    ): Api36Diagnostics {
        val sdkFull = LiveUpdateSpec.formatSdkIntFull(Build.VERSION.SDK_INT, Build.VERSION.SDK_INT_FULL)
        val canPostPromoted = nm.canPostPromotedNotifications().toString()
        val promotable = notification.hasPromotableCharacteristics().toString()
        val activeFlags = runCatching {
            nm.activeNotifications.firstOrNull { it.id == notificationId }?.notification?.flags
        }.getOrNull()
        val promotedActive = if (activeFlags == null) {
            "not_active"
        } else {
            ((activeFlags and Notification.FLAG_PROMOTED_ONGOING) != 0).toString()
        }
        return Api36Diagnostics(
            sdkFull = sdkFull,
            canPostPromoted = canPostPromoted,
            promotable = promotable,
            promotedActive = promotedActive,
        )
    }
}
