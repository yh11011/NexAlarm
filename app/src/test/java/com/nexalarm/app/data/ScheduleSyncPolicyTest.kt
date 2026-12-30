package com.nexalarm.app.data

import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.DeepLinkHandler
import com.nexalarm.app.widget.WidgetSnapshotMath
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime
import java.time.ZoneId
import java.util.TimeZone

class ScheduleSyncPolicyTest {

    @Test
    fun preservesUnexpiredSnoozeWhenFolderUpdatedAtExceedsAlarmUpdatedAt() {
        val alarmUpdatedAt = 1_000L
        val folderUpdatedAt = 5_000L
        val nowMs = 10_000L
        val snoozeTriggerAt = nowMs + 10 * 60_000L

        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt, folderUpdatedAt)
        assertEquals(folderUpdatedAt, effectiveVersion)

        val storedEntry = ScheduleSyncPolicy.buildLedgerEntry(
            clientId = "group-alarm-1",
            effectiveVersion = effectiveVersion,
            result = AlarmScheduler.ScheduleResult("scheduled", triggerAt = snoozeTriggerAt),
            timezoneId = "Asia/Taipei",
            reportedAt = nowMs,
            isSnooze = true,
        )
        val snapshot = ScheduleSyncPolicy.parseSnapshot(storedEntry)

        val action = ScheduleSyncPolicy.decideUploadAction(
            isDeleted = false,
            isEnabled = true,
            folderEnabled = true,
            effectiveVersion = effectiveVersion,
            ledgerEntry = snapshot,
            nowMs = nowMs + 60_000L,
        )

        assertEquals(ScheduleSyncPolicy.UploadScheduleAction.PRESERVE_SNOOZE, action)

        // MCP wire report stays schema-compatible and hides internal snooze metadata
        val wireReport = ScheduleSyncPolicy.toWireReport(storedEntry)
        assertFalse(wireReport.has(ScheduleSyncPolicy.KEY_IS_SNOOZE))
        assertEquals("group-alarm-1", wireReport.getString("client_id"))
        assertEquals(folderUpdatedAt, wireReport.getLong("version"))
        assertEquals("scheduled", wireReport.getString("status"))
        assertEquals(snoozeTriggerAt, wireReport.getLong("trigger_at"))
    }

    @Test
    fun preservesUnexpiredFallbackSnoozeWhenExactPermissionUnavailable() {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 2_000L, folderUpdatedAt = 3_000L)
        val nowMs = 20_000L
        val snapshot = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "fallback",
            triggerAt = nowMs + 300_000L,
            isSnooze = true,
        )

        val action = ScheduleSyncPolicy.decideUploadAction(
            isDeleted = false,
            isEnabled = true,
            folderEnabled = true,
            effectiveVersion = effectiveVersion,
            ledgerEntry = snapshot,
            nowMs = nowMs,
        )

        assertEquals(ScheduleSyncPolicy.UploadScheduleAction.PRESERVE_SNOOZE, action)
    }

    @Test
    fun regularAndSnoozeRequestCodesNeverCollideAndCancelCoversBoth() {
        val sampleIds = listOf(0L, 1L, 42L, 999_999L, Int.MAX_VALUE.toLong(), Int.MIN_VALUE.toLong(), -30_000L)
        val regularCodes = mutableSetOf<Int>()
        val snoozeCodes = mutableSetOf<Int>()

        for (alarmId in sampleIds) {
            val regular = ScheduleSyncPolicy.regularRequestCode(alarmId)
            val snooze = ScheduleSyncPolicy.snoozeRequestCode(alarmId)
            val cancelCodes = ScheduleSyncPolicy.cancelRequestCodes(alarmId)

            assertNotEquals("regular and snooze codes must differ for id=$alarmId", regular, snooze)
            assertEquals(listOf(regular, snooze), cancelCodes)

            if (alarmId in 1L..999_999L) {
                regularCodes += regular
                snoozeCodes += snooze
                assertNotEquals(-30_000, snooze)
            }
        }

        // Disjoint namespaces across realistic Room auto-generated IDs
        assertTrue(regularCodes.intersect(snoozeCodes).isEmpty())
    }

    @Test
    fun reschedulesWhenSnoozeHasExpired() {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 1_000L, folderUpdatedAt = 5_000L)
        val snoozeTriggerAt = 50_000L
        val snapshot = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "scheduled",
            triggerAt = snoozeTriggerAt,
            isSnooze = true,
        )

        val actionAtExpiry = ScheduleSyncPolicy.decideUploadAction(
            isDeleted = false,
            isEnabled = true,
            folderEnabled = true,
            effectiveVersion = effectiveVersion,
            ledgerEntry = snapshot,
            nowMs = snoozeTriggerAt,
        )
        val actionAfterExpiry = ScheduleSyncPolicy.decideUploadAction(
            isDeleted = false,
            isEnabled = true,
            folderEnabled = true,
            effectiveVersion = effectiveVersion,
            ledgerEntry = snapshot,
            nowMs = snoozeTriggerAt + 60_000L,
        )

        assertEquals(ScheduleSyncPolicy.UploadScheduleAction.SCHEDULE, actionAtExpiry)
        assertEquals(ScheduleSyncPolicy.UploadScheduleAction.SCHEDULE, actionAfterExpiry)
    }

    @Test
    fun reschedulesWhenActualAlarmOrFolderVersionAdvances() {
        val oldVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 1_000L, folderUpdatedAt = 5_000L)
        val newVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 6_000L, folderUpdatedAt = 5_000L)
        val nowMs = 10_000L
        val unexpiredSnooze = ScheduleSyncPolicy.LedgerSnapshot(
            version = oldVersion,
            status = "scheduled",
            triggerAt = nowMs + 600_000L,
            isSnooze = true,
        )

        val action = ScheduleSyncPolicy.decideUploadAction(
            isDeleted = false,
            isEnabled = true,
            folderEnabled = true,
            effectiveVersion = newVersion,
            ledgerEntry = unexpiredSnooze,
            nowMs = nowMs,
        )

        assertEquals(ScheduleSyncPolicy.UploadScheduleAction.SCHEDULE, action)
    }

    @Test
    fun cancelsActiveSnoozeWhenAlarmDisabledDeletedOrGroupDisabled() {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 1_000L, folderUpdatedAt = 5_000L)
        val nowMs = 10_000L
        val unexpiredSnooze = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "scheduled",
            triggerAt = nowMs + 600_000L,
            isSnooze = true,
        )

        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.CANCEL,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = false,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = unexpiredSnooze,
                nowMs = nowMs,
            ),
        )
        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.CANCEL,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = true,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = unexpiredSnooze,
                nowMs = nowMs,
            ),
        )
        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.CANCEL,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = false,
                effectiveVersion = effectiveVersion,
                ledgerEntry = unexpiredSnooze,
                nowMs = nowMs,
            ),
        )
    }

    @Test
    fun keepsExistingWhenRegularScheduleOrCancellationMatchesEffectiveVersion() {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 3_000L, folderUpdatedAt = 2_000L)
        val regularSnapshot = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "scheduled",
            triggerAt = 99_000L,
            isSnooze = false,
        )
        val cancelledSnapshot = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "cancelled",
            triggerAt = null,
            isSnooze = false,
        )

        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.KEEP_EXISTING,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = regularSnapshot,
                nowMs = 10_000L,
            ),
        )
        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.KEEP_EXISTING,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = false,
                effectiveVersion = effectiveVersion,
                ledgerEntry = cancelledSnapshot,
                nowMs = 10_000L,
            ),
        )
    }

    @Test
    fun parseSnapshotDefaultsIsSnoozeToFalseForLegacyLedgerJson() {
        assertNull(ScheduleSyncPolicy.parseSnapshot(null))

        val legacyScheduled = JSONObject()
            .put("client_id", "legacy-alarm-1")
            .put("version", 4_200L)
            .put("status", "scheduled")
            .put("trigger_at", 90_000L)
            .put("timezone", "Asia/Taipei")
            .put("reason", JSONObject.NULL)
            .put("reported_at", 4_250L)

        val snapshot = ScheduleSyncPolicy.parseSnapshot(legacyScheduled)!!
        assertEquals(4_200L, snapshot.version)
        assertEquals("scheduled", snapshot.status)
        assertEquals(90_000L, snapshot.triggerAt)
        assertFalse(snapshot.isSnooze)

        val legacyCancelled = JSONObject()
            .put("client_id", "legacy-alarm-2")
            .put("version", 4_300L)
            .put("status", "cancelled")
            .put("trigger_at", JSONObject.NULL)
            .put("timezone", "Asia/Taipei")
            .put("reported_at", 4_350L)

        val cancelledSnapshot = ScheduleSyncPolicy.parseSnapshot(legacyCancelled)!!
        assertEquals(4_300L, cancelledSnapshot.version)
        assertEquals("cancelled", cancelledSnapshot.status)
        assertNull(cancelledSnapshot.triggerAt)
        assertFalse(cancelledSnapshot.isSnooze)
    }

    @Test
    fun toWireReportMaintainsSevenFieldMcpContractAcrossNullAndNonNullFields() {
        val expectedKeys = setOf(
            "client_id",
            "version",
            "status",
            "trigger_at",
            "timezone",
            "reason",
            "reported_at",
        )

        val withNullTriggerAndNullReason = ScheduleSyncPolicy.buildLedgerEntry(
            clientId = "alarm-null-both",
            effectiveVersion = 10_000L,
            result = AlarmScheduler.ScheduleResult("cancelled", triggerAt = null, reason = null),
            timezoneId = "Asia/Taipei",
            reportedAt = 10_500L,
            isSnooze = false,
        )
        val wireNullBoth = ScheduleSyncPolicy.toWireReport(withNullTriggerAndNullReason)
        assertEquals(expectedKeys, wireNullBoth.keys().asSequence().toSet())
        assertTrue(wireNullBoth.isNull("trigger_at"))
        assertTrue(wireNullBoth.isNull("reason"))
        assertFalse(wireNullBoth.has(ScheduleSyncPolicy.KEY_IS_SNOOZE))

        val withNullTriggerAndNonNullReason = ScheduleSyncPolicy.buildLedgerEntry(
            clientId = "alarm-with-reason",
            effectiveVersion = 11_000L,
            result = AlarmScheduler.ScheduleResult("cancelled", triggerAt = null, reason = "Group disabled"),
            timezoneId = "Asia/Taipei",
            reportedAt = 11_500L,
            isSnooze = true,
        )
        val wireWithReason = ScheduleSyncPolicy.toWireReport(withNullTriggerAndNonNullReason)
        assertEquals(expectedKeys, wireWithReason.keys().asSequence().toSet())
        assertTrue(wireWithReason.isNull("trigger_at"))
        assertFalse(wireWithReason.isNull("reason"))
        assertEquals("Group disabled", wireWithReason.getString("reason"))
        assertFalse(wireWithReason.has(ScheduleSyncPolicy.KEY_IS_SNOOZE))

        val withTriggerAndNullReason = ScheduleSyncPolicy.buildLedgerEntry(
            clientId = "alarm-scheduled",
            effectiveVersion = 12_000L,
            result = AlarmScheduler.ScheduleResult("scheduled", triggerAt = 99_999L, reason = null),
            timezoneId = "Asia/Taipei",
            reportedAt = 12_500L,
            isSnooze = true,
        )
        val wireScheduled = ScheduleSyncPolicy.toWireReport(withTriggerAndNullReason)
        assertEquals(expectedKeys, wireScheduled.keys().asSequence().toSet())
        assertEquals(99_999L, wireScheduled.getLong("trigger_at"))
        assertTrue(wireScheduled.isNull("reason"))
        assertFalse(wireScheduled.has(ScheduleSyncPolicy.KEY_IS_SNOOZE))
    }

    @Test
    fun reschedulesWhenSnoozeLedgerEntryFailed() {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 2_000L, folderUpdatedAt = 5_000L)
        val nowMs = 10_000L
        val failedSnooze = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "failed",
            triggerAt = nowMs + 600_000L,
            isSnooze = true,
        )

        val action = ScheduleSyncPolicy.decideUploadAction(
            isDeleted = false,
            isEnabled = true,
            folderEnabled = true,
            effectiveVersion = effectiveVersion,
            ledgerEntry = failedSnooze,
            nowMs = nowMs,
        )

        assertEquals(ScheduleSyncPolicy.UploadScheduleAction.SCHEDULE, action)
        assertFalse(ScheduleSyncPolicy.hasUnexpiredSnooze(failedSnooze, effectiveVersion, nowMs))
    }

    @Test
    fun bootRescheduleClearsSnoozeOnRebootButPreservesUnexpiredSnoozeOnNonRebootBroadcasts() {
        assertTrue(ScheduleSyncPolicy.isDeviceRebootAction("android.intent.action.BOOT_COMPLETED"))
        assertTrue(ScheduleSyncPolicy.isDeviceRebootAction("android.intent.action.QUICKBOOT_POWERON"))
        assertFalse(ScheduleSyncPolicy.isDeviceRebootAction("android.intent.action.TIME_CHANGED"))
        assertFalse(ScheduleSyncPolicy.isDeviceRebootAction("android.intent.action.TIMEZONE_CHANGED"))
        assertFalse(ScheduleSyncPolicy.isDeviceRebootAction("android.intent.action.MY_PACKAGE_REPLACED"))
        assertFalse(ScheduleSyncPolicy.isDeviceRebootAction(null))

        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 1_000L, folderUpdatedAt = 5_000L)
        val nowMs = 10_000L
        val activeSnooze = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "scheduled",
            triggerAt = nowMs + 300_000L,
            isSnooze = true,
        )
        val expiredSnooze = activeSnooze.copy(triggerAt = nowMs - 1_000L)

        // Real reboot wipes AlarmManager, so reschedule regular alarm and clear stale snooze state
        assertEquals(
            ScheduleSyncPolicy.BootRescheduleAction.RESCHEDULE_CLEAR_SNOOZE,
            ScheduleSyncPolicy.decideBootRescheduleAction(
                isDeviceReboot = true,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = activeSnooze,
                nowMs = nowMs,
            ),
        )

        // Non-reboot broadcast (time/timezone/package replace) preserves live unexpired snooze
        assertEquals(
            ScheduleSyncPolicy.BootRescheduleAction.PRESERVE_SNOOZE,
            ScheduleSyncPolicy.decideBootRescheduleAction(
                isDeviceReboot = false,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = activeSnooze,
                nowMs = nowMs,
            ),
        )

        // Non-reboot broadcast still reschedules once snooze has expired
        assertEquals(
            ScheduleSyncPolicy.BootRescheduleAction.RESCHEDULE_CLEAR_SNOOZE,
            ScheduleSyncPolicy.decideBootRescheduleAction(
                isDeviceReboot = false,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = expiredSnooze,
                nowMs = nowMs,
            ),
        )

        // Disabled group forces cancel even on non-reboot broadcast with unexpired snooze
        assertEquals(
            ScheduleSyncPolicy.BootRescheduleAction.CANCEL,
            ScheduleSyncPolicy.decideBootRescheduleAction(
                isDeviceReboot = false,
                isEnabled = true,
                folderEnabled = false,
                effectiveVersion = effectiveVersion,
                ledgerEntry = activeSnooze,
                nowMs = nowMs,
            ),
        )
    }

    @Test
    fun upgradesFallbackRegularAlarmWhenExactPermissionRestoredAndKeepsOtherwise() {
        val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarmUpdatedAt = 5_000L, folderUpdatedAt = 2_000L)
        val nowMs = 20_000L
        val fallbackRegular = ScheduleSyncPolicy.LedgerSnapshot(
            version = effectiveVersion,
            status = "fallback",
            triggerAt = nowMs + 3_600_000L,
            isSnooze = false,
        )
        val fallbackSnooze = fallbackRegular.copy(isSnooze = true)
        val exactRegular = fallbackRegular.copy(status = "scheduled")

        // Exact permission granted -> fallback regular alarm must upgrade to exact schedule
        assertTrue(
            ScheduleSyncPolicy.shouldUpgradeFallbackAlarm(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                ledgerEntry = fallbackRegular,
                canScheduleExactAlarms = true,
            ),
        )
        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.SCHEDULE,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = fallbackRegular,
                nowMs = nowMs,
                canScheduleExactAlarms = true,
            ),
        )

        // Without exact permission -> keep existing fallback entry instead of churn-rescheduling
        assertFalse(
            ScheduleSyncPolicy.shouldUpgradeFallbackAlarm(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                ledgerEntry = fallbackRegular,
                canScheduleExactAlarms = false,
            ),
        )
        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.KEEP_EXISTING,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = fallbackRegular,
                nowMs = nowMs,
                canScheduleExactAlarms = false,
            ),
        )

        // Unexpired snooze in fallback status is preserved so active snooze is not wiped out
        assertFalse(
            ScheduleSyncPolicy.shouldUpgradeFallbackAlarm(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                ledgerEntry = fallbackSnooze,
                canScheduleExactAlarms = true,
            ),
        )
        assertEquals(
            ScheduleSyncPolicy.UploadScheduleAction.PRESERVE_SNOOZE,
            ScheduleSyncPolicy.decideUploadAction(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                effectiveVersion = effectiveVersion,
                ledgerEntry = fallbackSnooze,
                nowMs = nowMs,
                canScheduleExactAlarms = true,
            ),
        )

        // Already exact or disabled group should not upgrade
        assertFalse(
            ScheduleSyncPolicy.shouldUpgradeFallbackAlarm(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = true,
                ledgerEntry = exactRegular,
                canScheduleExactAlarms = true,
            ),
        )
        assertFalse(
            ScheduleSyncPolicy.shouldUpgradeFallbackAlarm(
                isDeleted = false,
                isEnabled = true,
                folderEnabled = false,
                ledgerEntry = fallbackRegular,
                canScheduleExactAlarms = true,
            ),
        )

        // Exact alarm permission change broadcast is not a device reboot
        assertFalse(
            ScheduleSyncPolicy.isDeviceRebootAction(
                ScheduleSyncPolicy.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
            ),
        )
    }

    @Test
    fun napAlarmUsesCustomAppTimeZoneInsteadOfSystemTimeZone() {
        // 2026-12-29 14:50 UTC == 2026-12-29 23:50 Asia/Tokyo (+09:00) == 2026-12-29 09:50 America/New_York (-05:00)
        val nowMs = ZonedDateTime.of(2026, 12, 29, 14, 50, 0, 0, ZoneId.of("UTC"))
            .toInstant()
            .toEpochMilli()

        // +20 min crosses midnight in Asia/Tokyo (00:10), while UTC is 15:10 and New York is 10:10
        assertEquals(
            0 to 10,
            WidgetSnapshotMath.computeNapAlarmHourMinute(
                nowMs = nowMs,
                minutesFromNow = 20,
                timeZone = TimeZone.getTimeZone("Asia/Tokyo"),
            ),
        )
        assertEquals(
            15 to 10,
            WidgetSnapshotMath.computeNapAlarmHourMinute(
                nowMs = nowMs,
                minutesFromNow = 20,
                timeZone = TimeZone.getTimeZone("UTC"),
            ),
        )
        assertEquals(
            10 to 10,
            WidgetSnapshotMath.computeNapAlarmHourMinute(
                nowMs = nowMs,
                minutesFromNow = 20,
                timeZone = TimeZone.getTimeZone("America/New_York"),
            ),
        )
    }

    @Test
    fun deepLinkAddWithoutTimeOpensEditorWhileAddWithTimeUsesQuickCreate() {
        assertTrue(DeepLinkHandler.shouldOpenAddAlarmEditor("nexalarm", "add", "", null))
        assertTrue(DeepLinkHandler.shouldOpenAddAlarmEditor("nexalarm", "add", "", ""))
        assertTrue(DeepLinkHandler.shouldOpenAddAlarmEditor("nexalarm", null, "/add", null))
        assertFalse(DeepLinkHandler.shouldOpenAddAlarmEditor("nexalarm", "add", "", "0730"))
        assertFalse(DeepLinkHandler.shouldOpenAddAlarmEditor("nexalarm", "delete", "", null))
        assertFalse(DeepLinkHandler.shouldOpenAddAlarmEditor("https", "add", "", null))
    }
}
