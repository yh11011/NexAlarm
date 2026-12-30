package com.nexalarm.app.util

import com.nexalarm.app.data.ScheduleSyncPolicy
import com.nexalarm.app.data.model.AlarmEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 重疊鬧鐘（Coalescing）與響後處置狀態機的純 Kotlin 單一真相。
 * 統一管理：
 * - 響鈴中收到不同 alarmId 時的音訊／震動重啟與新參數套用（含即時專注模式狀態）
 * - 被取代鬧鐘與使用者關閉鬧鐘的響後處置（單次停用／軟刪、多日期推進、停用群組取消、啟用群組與重複重排）
 */
object AlarmCoalescingPolicy {

    const val REASON_GROUP_DISABLED = "Group disabled"

    data class AlarmAudioParams(
        val alarmId: Long,
        val vibrateOnly: Boolean,
        val volume: Int,
        val ringtoneUri: String,
    )

    data class IncomingAlarmDecision(
        val isCoalescing: Boolean,
        val displacedAlarmId: Long?,
        val shouldStopPreviousAudio: Boolean,
        val shouldRestartAudio: Boolean,
        val nextAudioPlan: AlarmAudioHapticPlan,
        val effectiveVolume: Int,
        val effectiveRingtoneUri: String,
    )

    sealed interface PostRingDisposition {
        /** 所屬群組已停用：僅記錄取消（含 effectiveVersion），絕不重排 */
        data class CancelDisabledGroup(
            val effectiveVersion: Long,
            val reason: String = REASON_GROUP_DISABLED,
        ) : PostRingDisposition

        /** 鬧鐘已標記刪除：僅記錄取消，絕不重排 */
        data class CancelDeleted(
            val effectiveVersion: Long,
        ) : PostRingDisposition

        /** 多日期鬧鐘尚有未來日期：推進至下一個未來日期並重排 */
        data class AdvanceScheduledDate(
            val nextDate: LocalDate,
            val updatedAlarm: AlarmEntity,
            val folderEnabled: Boolean,
            val folderUpdatedAt: Long,
        ) : PostRingDisposition

        /** 重複鬧鐘或啟用中行程群組鬧鐘：清除殘留貪睡後重排，並帶入 folderEnabled 與 folderUpdatedAt */
        data class Reschedule(
            val alarmToSchedule: AlarmEntity,
            val folderEnabled: Boolean,
            val folderUpdatedAt: Long,
        ) : PostRingDisposition

        /** 單次（或已響完之指定日期）鬧鐘且 keepAfterRinging = true：停用並取消，絕不順延到明天 */
        data class DisableAndCancel(
            val updatedAlarm: AlarmEntity,
            val effectiveVersion: Long,
            val syncFolders: Boolean,
        ) : PostRingDisposition

        /** 單次（或已響完之指定日期）鬧鐘且 keepAfterRinging = false、已登入雲端：軟刪除並取消 */
        data class SoftDeleteAndCancel(
            val deletedAlarm: AlarmEntity,
            val effectiveVersion: Long,
        ) : PostRingDisposition

        /** 單次（或已響完之指定日期）鬧鐘且 keepAfterRinging = false、未登入雲端：硬刪除並取消 */
        data class HardDeleteAndCancel(
            val effectiveVersion: Long,
        ) : PostRingDisposition
    }

    /**
     * 響鈴中或新啟動時收到鬧鐘事件的音訊／震動與取代決策。
     * 無論先前的鬧鐘 A 為靜音、僅震動或處於專注模式，收到新鬧鐘 B 皆須先停止舊音訊／震動，
     * 再依 B 的參數與即時專注模式狀態重新啟動，杜絕靜音鬧鐘覆蓋有聲鬧鐘。
     */
    fun decideIncomingAlarm(
        isCurrentlyRinging: Boolean,
        previousAlarm: AlarmAudioParams?,
        incomingAlarm: AlarmAudioParams,
        focusModeActive: Boolean,
    ): IncomingAlarmDecision {
        val prevId = previousAlarm?.alarmId ?: -1L
        val isCoalescing = isCurrentlyRinging &&
            prevId != -1L &&
            incomingAlarm.alarmId != -1L &&
            prevId != incomingAlarm.alarmId

        val nextPlan = AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = incomingAlarm.vibrateOnly,
            meetingModeActive = focusModeActive,
            ringtoneUri = incomingAlarm.ringtoneUri,
        )

        return IncomingAlarmDecision(
            isCoalescing = isCoalescing,
            displacedAlarmId = if (isCoalescing) prevId else null,
            shouldStopPreviousAudio = true,
            shouldRestartAudio = true,
            nextAudioPlan = nextPlan,
            effectiveVolume = incomingAlarm.volume.coerceIn(0, 100),
            effectiveRingtoneUri = incomingAlarm.ringtoneUri,
        )
    }

    /**
     * 統一決定鬧鐘響後（被取代或手動關閉）的持久化與排程處置。
     */
    fun decidePostRingDisposition(
        alarm: AlarmEntity,
        folderEnabled: Boolean = true,
        folderUpdatedAt: Long = 0L,
        isSystemFolder: Boolean = false,
        nextScheduledDate: LocalDate?,
        nowMs: Long,
        hasAuthToken: Boolean,
    ): PostRingDisposition {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folderUpdatedAt)
        if (!folderEnabled) {
            return PostRingDisposition.CancelDisabledGroup(
                effectiveVersion = effectiveVersion,
                reason = REASON_GROUP_DISABLED,
            )
        }
        if (alarm.isDeleted) {
            return PostRingDisposition.CancelDeleted(
                effectiveVersion = effectiveVersion,
            )
        }

        val hasDates = alarm.hasScheduledDates()
        if (hasDates && nextScheduledDate != null) {
            val updated = alarm.copy(
                scheduledDate = nextScheduledDate.toString(),
                scheduledDates = alarm.effectiveScheduledDates(),
                isEnabled = true,
                updatedAt = nowMs,
            )
            return PostRingDisposition.AdvanceScheduledDate(
                nextDate = nextScheduledDate,
                updatedAlarm = updated,
                folderEnabled = folderEnabled,
                folderUpdatedAt = folderUpdatedAt,
            )
        }

        if (hasDates) {
            return terminalDisposition(
                alarm = alarm,
                folderUpdatedAt = folderUpdatedAt,
                nowMs = nowMs,
                hasAuthToken = hasAuthToken,
                syncFolders = true,
            )
        }

        if (alarm.folderId != null && !isSystemFolder) {
            return PostRingDisposition.Reschedule(
                alarmToSchedule = alarm.copy(isEnabled = true),
                folderEnabled = folderEnabled,
                folderUpdatedAt = folderUpdatedAt,
            )
        }

        if (alarm.isRecurring) {
            return PostRingDisposition.Reschedule(
                alarmToSchedule = alarm,
                folderEnabled = folderEnabled,
                folderUpdatedAt = folderUpdatedAt,
            )
        }

        return terminalDisposition(
            alarm = alarm,
            folderUpdatedAt = folderUpdatedAt,
            nowMs = nowMs,
            hasAuthToken = hasAuthToken,
            syncFolders = false,
        )
    }

    /**
     * 便利多載：以指定時刻與時區計算剩餘指定日期後回傳響後處置。
     */
    fun decidePostRingDisposition(
        alarm: AlarmEntity,
        folderEnabled: Boolean = true,
        folderUpdatedAt: Long = 0L,
        isSystemFolder: Boolean = false,
        now: Instant,
        zone: ZoneId,
        hasAuthToken: Boolean,
    ): PostRingDisposition {
        val nextDate = if (alarm.hasScheduledDates()) {
            AlarmTimeCalculator.nextScheduledDate(alarm, now = now, zone = zone)
        } else {
            null
        }
        return decidePostRingDisposition(
            alarm = alarm,
            folderEnabled = folderEnabled,
            folderUpdatedAt = folderUpdatedAt,
            isSystemFolder = isSystemFolder,
            nextScheduledDate = nextDate,
            nowMs = now.toEpochMilli(),
            hasAuthToken = hasAuthToken,
        )
    }

    private fun terminalDisposition(
        alarm: AlarmEntity,
        folderUpdatedAt: Long,
        nowMs: Long,
        hasAuthToken: Boolean,
        syncFolders: Boolean,
    ): PostRingDisposition {
        if (alarm.keepAfterRinging) {
            val updated = alarm.copy(isEnabled = false, updatedAt = nowMs)
            return PostRingDisposition.DisableAndCancel(
                updatedAlarm = updated,
                effectiveVersion = ScheduleSyncPolicy.effectiveVersion(nowMs, folderUpdatedAt),
                syncFolders = syncFolders,
            )
        }
        if (hasAuthToken) {
            val deleted = alarm.copy(isEnabled = false, isDeleted = true, updatedAt = nowMs)
            return PostRingDisposition.SoftDeleteAndCancel(
                deletedAlarm = deleted,
                effectiveVersion = ScheduleSyncPolicy.effectiveVersion(nowMs, folderUpdatedAt),
            )
        }
        return PostRingDisposition.HardDeleteAndCancel(
            effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folderUpdatedAt),
        )
    }
}
