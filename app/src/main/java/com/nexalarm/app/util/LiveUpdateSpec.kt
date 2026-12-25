package com.nexalarm.app.util

import java.util.Locale

/**
 * Android 16 Live Updates（Promoted Ongoing Notifications）純 Kotlin 規格與狀態計算。
 * 不依賴 Android Framework 或 org.json，可直接由 JVM 單元測試完整驗證。
 */
object LiveUpdateSpec {

    const val MAX_CHIP_TEXT_LENGTH = 7
    const val PROGRESS_MAX = 100
    const val FAST_PROGRESS_TICK_INTERVAL_MS = 2_000L
    const val NORMAL_PROGRESS_TICK_INTERVAL_MS = 5_000L
    const val RUNNING_CHIP_INTERACTIVE_TICK_INTERVAL_MS = 1_000L
    const val RUNNING_CHIP_SCREEN_OFF_TICK_INTERVAL_MS = 5_000L
    const val FAST_TICK_THRESHOLD_SECONDS = 60
    const val DIAGNOSTIC_QUERY_DELAY_MS = 350L

    private const val MAX_SHORT_ALARM_TITLE_LENGTH = 4
    private const val MEETING_MODE_CHIP_TEXT = "靜音"
    private val EXPLICIT_RUNNING_CHIP_OEMS = setOf("xiaomi", "redmi", "poco")

    /**
     * 判斷目前裝置 OEM 是否需要在運行中明確填入 `shortCriticalText`：
     * - 小米 HyperOS 超級島在 `shortCriticalText == null` 時不會將 Chronometer 渲染於膠囊內，
     *   而是退回顯示通知標題（「計時器」／「碼錶」），因此需要由 App 主動提供短文字。
     * - Pixel / AOSP 等原生 Android 16 裝置可交由系統原生 Chronometer 在膠囊中每秒跳動，無須額外更新。
     */
    fun requiresExplicitRunningChipText(manufacturer: String?, brand: String?): Boolean {
        val mfr = manufacturer?.trim()?.lowercase(Locale.US).orEmpty()
        val brd = brand?.trim()?.lowercase(Locale.US).orEmpty()
        return mfr in EXPLICIT_RUNNING_CHIP_OEMS || brd in EXPLICIT_RUNNING_CHIP_OEMS
    }

    /**
     * 決定鬧鐘響鈴上島時狀態列膠囊（shortCriticalText）顯示文字：
     * - 會議模式靜音：顯示「靜音」
     * - 具備超短標題（1..4 字，且不含群組括號後綴）：優先顯示該短標題
     * - 其餘情境：顯示響鈴時間（如 07:30），確保一眼辨識
     * - 最終長度嚴格裁切於 [MAX_CHIP_TEXT_LENGTH]（7 字元）內
     */
    fun resolveAlarmChipText(
        timeText: String,
        customLabel: String?,
        meetingModeActive: Boolean,
    ): String {
        if (meetingModeActive) {
            return MEETING_MODE_CHIP_TEXT
        }

        val cleanLabel = customLabel?.trim().orEmpty()
        val isShortPlainTitle = cleanLabel.isNotEmpty() &&
            cleanLabel.length <= MAX_SHORT_ALARM_TITLE_LENGTH &&
            !cleanLabel.contains('(') &&
            !cleanLabel.contains(')') &&
            !cleanLabel.contains('（') &&
            !cleanLabel.contains('）')

        val chosen = if (isShortPlainTitle) {
            cleanLabel
        } else {
            timeText.trim().ifEmpty { cleanLabel.ifEmpty { "鬧鐘" } }
        }
        return chosen.take(MAX_CHIP_TEXT_LENGTH)
    }

    /**
     * 決定計時器狀態列膠囊短文字：
     * - 原生裝置運行中回傳 null，讓系統原生 Chronometer 自動每秒倒數，避免固定文字覆蓋倒數
     * - 需明確膠囊文字之 OEM（如小米 HyperOS）運行中回傳格式化剩餘時間（≤ 7 字元）
     * - 暫停中且仍有剩餘秒數時，回傳格式化剩餘時間（≤ 7 字元）
     * - 已完成或歸零時回傳 null
     */
    fun resolveTimerChipText(
        remainingSeconds: Int,
        running: Boolean,
        showChipWhenRunning: Boolean = false,
    ): String? {
        if (remainingSeconds <= 0) return null
        if (running && !showChipWhenRunning) return null
        return formatChipDurationSeconds(remainingSeconds)
    }

    /**
     * 決定碼錶狀態列膠囊短文字：
     * - 原生裝置運行中回傳 null，讓系統原生 Chronometer 自動正計時
     * - 需明確膠囊文字之 OEM（如小米 HyperOS）運行中回傳格式化累計時間（≤ 7 字元，0 秒起算）
     * - 暫停中且已累計時間 > 0 時，回傳格式化累計時間（≤ 7 字元）
     */
    fun resolveStopwatchChipText(
        elapsedMillis: Long,
        running: Boolean,
        showChipWhenRunning: Boolean = false,
    ): String? {
        if (running) {
            if (!showChipWhenRunning) return null
            val totalSeconds = (elapsedMillis.coerceAtLeast(0L) / 1000L).toInt()
            return formatChipDurationSeconds(totalSeconds)
        }
        if (elapsedMillis <= 0L) return null
        val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(1L).toInt()
        return formatChipDurationSeconds(totalSeconds)
    }

    /**
     * 計算計時器 ProgressStyle 進度值（0..100）。
     */
    fun computeTimerProgress(totalSeconds: Int, remainingSeconds: Int): Int {
        if (totalSeconds <= 0) return PROGRESS_MAX
        val clampedRemaining = remainingSeconds.coerceIn(0, totalSeconds)
        val elapsed = totalSeconds - clampedRemaining
        return ((elapsed * PROGRESS_MAX.toLong()) / totalSeconds).toInt().coerceIn(0, PROGRESS_MAX)
    }

    /**
     * 計算計時器進度條節流更新間隔：
     * - 總時長 ≤ 60 秒：每 2 秒檢查一次
     * - 總時長 > 60 秒：每 5 秒檢查一次
     */
    fun computeTimerProgressTickIntervalMs(totalSeconds: Int): Long =
        if (totalSeconds <= FAST_TICK_THRESHOLD_SECONDS) {
            FAST_PROGRESS_TICK_INTERVAL_MS
        } else {
            NORMAL_PROGRESS_TICK_INTERVAL_MS
        }

    /**
     * 僅當進度數值實際變化時才發送進度條更新，避免觸發系統通知限流。
     */
    fun shouldPostProgressUpdate(lastPostedProgress: Int?, currentProgress: Int): Boolean =
        lastPostedProgress == null || lastPostedProgress != currentProgress

    /**
     * 計算需主動更新運行中膠囊文字的節流間隔：
     * - 亮屏互動中：每 1 秒更新，維持平滑即時跳動
     * - 滅屏／待機中：放寬至每 5 秒更新，兼顧 AOD 顯示與省電
     */
    fun computeRunningChipTickIntervalMs(isInteractive: Boolean): Long =
        if (isInteractive) {
            RUNNING_CHIP_INTERACTIVE_TICK_INTERVAL_MS
        } else {
            RUNNING_CHIP_SCREEN_OFF_TICK_INTERVAL_MS
        }

    /**
     * 僅當進度值或膠囊短文字任一實際變化時才發送通知更新，避免無效 notify 觸發系統限流。
     */
    fun shouldPostLiveUpdate(
        lastPostedProgress: Int?,
        currentProgress: Int?,
        lastPostedChipText: String?,
        currentChipText: String?,
    ): Boolean = lastPostedProgress != currentProgress || lastPostedChipText != currentChipText

    /**
     * 將 API 36+ `Build.VERSION.SDK_INT_FULL` 轉為可讀版本（如 3600000 -> "36.0"、3600001 -> "36.1"）。
     */
    fun formatSdkIntFull(sdkInt: Int, sdkIntFull: Int?): String {
        if (sdkInt < 36 || sdkIntFull == null || sdkIntFull <= 0) return "n/a"
        val major = sdkIntFull / 100_000
        val minor = sdkIntFull % 100_000
        return "$major.$minor"
    }

    internal fun formatChipDurationSeconds(totalSeconds: Int): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0)
        val hours = safeSeconds / 3600
        val minutes = (safeSeconds % 3600) / 60
        val seconds = safeSeconds % 60
        val formatted = if (hours > 0) {
            if (hours <= 9) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%dh%02dm", hours, minutes)
            }
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        return formatted.take(MAX_CHIP_TEXT_LENGTH)
    }
}
