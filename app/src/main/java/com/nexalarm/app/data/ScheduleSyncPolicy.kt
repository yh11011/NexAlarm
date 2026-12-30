package com.nexalarm.app.data

import com.nexalarm.app.util.AlarmScheduler
import org.json.JSONObject

/**
 * 排程同步與貪睡隔離的純 Kotlin 決策單一真相。
 * 統一管理：
 * - 帳本有效版號（alarm.updatedAt 與 folderUpdatedAt 取大值）
 * - 常規排程與貪睡 PendingIntent requestCode 隔離及連帶取消清單
 * - 雲端回報 uploadSchedules 的未到期貪睡保護與過期／升版補排策略
 */
object ScheduleSyncPolicy {
    private const val SNOOZE_REQUEST_CODE_MASK = 0x4000_0000
    internal const val KEY_IS_SNOOZE = "is_snooze"
    const val ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED =
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    private const val ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED"
    private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    private val DEVICE_REBOOT_ACTIONS = setOf(
        ACTION_BOOT_COMPLETED,
        ACTION_QUICKBOOT_POWERON,
    )
    private val ACTIVE_STATUSES = setOf("scheduled", "fallback")

    enum class UploadScheduleAction {
        KEEP_EXISTING,
        PRESERVE_SNOOZE,
        SCHEDULE,
        CANCEL,
    }

    enum class BootRescheduleAction {
        RESCHEDULE_CLEAR_SNOOZE,
        PRESERVE_SNOOZE,
        CANCEL,
    }

    data class LedgerSnapshot(
        val version: Long,
        val status: String,
        val triggerAt: Long?,
        val isSnooze: Boolean,
    )

    fun effectiveVersion(alarmUpdatedAt: Long, folderUpdatedAt: Long = 0L): Long =
        maxOf(alarmUpdatedAt, folderUpdatedAt)

    fun isDeviceRebootAction(action: String?): Boolean = action in DEVICE_REBOOT_ACTIONS

    fun regularRequestCode(alarmId: Long): Int = alarmId.toInt()

    fun snoozeRequestCode(alarmId: Long): Int = alarmId.toInt() xor SNOOZE_REQUEST_CODE_MASK

    fun cancelRequestCodes(alarmId: Long): List<Int> =
        listOf(regularRequestCode(alarmId), snoozeRequestCode(alarmId))

    fun buildLedgerEntry(
        clientId: String,
        effectiveVersion: Long,
        result: AlarmScheduler.ScheduleResult,
        timezoneId: String,
        reportedAt: Long,
        isSnooze: Boolean = false,
    ): JSONObject = JSONObject()
        .put("client_id", clientId)
        .put("version", effectiveVersion)
        .put("status", result.status)
        .put("trigger_at", result.triggerAt ?: JSONObject.NULL)
        .put("timezone", timezoneId)
        .put("reason", result.reason ?: JSONObject.NULL)
        .put("reported_at", reportedAt)
        .put(KEY_IS_SNOOZE, isSnooze)

    fun toWireReport(entry: JSONObject): JSONObject = JSONObject().apply {
        put("client_id", entry.optString("client_id"))
        put("version", entry.optLong("version"))
        put("status", entry.optString("status"))
        put("trigger_at", if (entry.isNull("trigger_at")) JSONObject.NULL else entry.optLong("trigger_at"))
        put("timezone", entry.optString("timezone"))
        put("reason", if (entry.isNull("reason")) JSONObject.NULL else entry.optString("reason"))
        put("reported_at", entry.optLong("reported_at"))
    }

    fun parseSnapshot(entry: JSONObject?): LedgerSnapshot? {
        if (entry == null) return null
        val triggerAt = if (entry.isNull("trigger_at")) null else entry.optLong("trigger_at")
        return LedgerSnapshot(
            version = entry.optLong("version"),
            status = entry.optString("status"),
            triggerAt = triggerAt,
            isSnooze = entry.optBoolean(KEY_IS_SNOOZE, false),
        )
    }

    fun hasUnexpiredSnooze(
        snapshot: LedgerSnapshot?,
        effectiveVersion: Long,
        nowMs: Long,
    ): Boolean {
        if (snapshot == null) return false
        if (snapshot.version != effectiveVersion) return false
        if (!snapshot.isSnooze) return false
        if (snapshot.status !in ACTIVE_STATUSES) return false
        val triggerAt = snapshot.triggerAt ?: return false
        return triggerAt > nowMs
    }

    fun decideBootRescheduleAction(
        isDeviceReboot: Boolean,
        isEnabled: Boolean,
        folderEnabled: Boolean,
        effectiveVersion: Long,
        ledgerEntry: LedgerSnapshot?,
        nowMs: Long,
    ): BootRescheduleAction {
        if (!isEnabled || !folderEnabled) {
            return BootRescheduleAction.CANCEL
        }
        if (!isDeviceReboot && hasUnexpiredSnooze(ledgerEntry, effectiveVersion, nowMs)) {
            return BootRescheduleAction.PRESERVE_SNOOZE
        }
        return BootRescheduleAction.RESCHEDULE_CLEAR_SNOOZE
    }

    fun shouldUpgradeFallbackAlarm(
        isDeleted: Boolean,
        isEnabled: Boolean,
        folderEnabled: Boolean,
        ledgerEntry: LedgerSnapshot?,
        canScheduleExactAlarms: Boolean,
    ): Boolean {
        if (!canScheduleExactAlarms || isDeleted || !isEnabled || !folderEnabled) return false
        if (ledgerEntry == null || ledgerEntry.isSnooze) return false
        return ledgerEntry.status == "fallback"
    }

    fun decideUploadAction(
        isDeleted: Boolean,
        isEnabled: Boolean,
        folderEnabled: Boolean,
        effectiveVersion: Long,
        ledgerEntry: LedgerSnapshot?,
        nowMs: Long,
        canScheduleExactAlarms: Boolean = true,
    ): UploadScheduleAction {
        if (isDeleted || !isEnabled || !folderEnabled) {
            return if (
                ledgerEntry != null &&
                ledgerEntry.version == effectiveVersion &&
                ledgerEntry.status == "cancelled"
            ) {
                UploadScheduleAction.KEEP_EXISTING
            } else {
                UploadScheduleAction.CANCEL
            }
        }

        if (ledgerEntry == null || ledgerEntry.version != effectiveVersion) {
            return UploadScheduleAction.SCHEDULE
        }

        if (ledgerEntry.isSnooze) {
            return if (hasUnexpiredSnooze(ledgerEntry, effectiveVersion, nowMs)) {
                UploadScheduleAction.PRESERVE_SNOOZE
            } else {
                UploadScheduleAction.SCHEDULE
            }
        }

        if (shouldUpgradeFallbackAlarm(
                isDeleted = isDeleted,
                isEnabled = isEnabled,
                folderEnabled = folderEnabled,
                ledgerEntry = ledgerEntry,
                canScheduleExactAlarms = canScheduleExactAlarms,
            )
        ) {
            return UploadScheduleAction.SCHEDULE
        }

        return UploadScheduleAction.KEEP_EXISTING
    }
}
