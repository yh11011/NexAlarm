package com.nexalarm.app.data

import com.nexalarm.app.util.AlarmScheduler
import org.junit.Assert.*
import org.junit.Test

class GroupSyncPolicyTest {

    @Test
    fun emptyBundleReportsSynced() {
        val result = AlarmSyncApplier.aggregateBundleResults(emptyList())
        assertEquals("synced", result.status)
        assertNull(result.triggerAt)
    }

    @Test
    fun mixedScheduledAndCancelledReportsScheduledWithEarliestTrigger() {
        val result = AlarmSyncApplier.aggregateBundleResults(
            listOf(
                AlarmScheduler.ScheduleResult("cancelled", reason = "Group disabled"),
                AlarmScheduler.ScheduleResult("scheduled", triggerAt = 2000L),
                AlarmScheduler.ScheduleResult("scheduled", triggerAt = 1500L),
            )
        )
        assertEquals("scheduled", result.status)
        assertEquals(1500L, result.triggerAt)
    }

    @Test
    fun fallbackOverridesExactScheduled() {
        val result = AlarmSyncApplier.aggregateBundleResults(
            listOf(
                AlarmScheduler.ScheduleResult("scheduled", triggerAt = 1200L),
                AlarmScheduler.ScheduleResult("fallback", triggerAt = 1800L, reason = "Inexact"),
            )
        )
        assertEquals("fallback", result.status)
        assertEquals(1200L, result.triggerAt)
    }

    @Test
    fun failureTakesPrecedenceOverEverything() {
        val result = AlarmSyncApplier.aggregateBundleResults(
            listOf(
                AlarmScheduler.ScheduleResult("scheduled", triggerAt = 1200L),
                AlarmScheduler.ScheduleResult("failed", reason = "Requested date/time has passed"),
            )
        )
        assertEquals("failed", result.status)
        assertEquals("Requested date/time has passed", result.reason)
    }

    @Test
    fun allCancelledReportsCancelledWithReason() {
        val result = AlarmSyncApplier.aggregateBundleResults(
            listOf(
                AlarmScheduler.ScheduleResult("cancelled", reason = "Group disabled"),
                AlarmScheduler.ScheduleResult("cancelled"),
            )
        )
        assertEquals("cancelled", result.status)
        assertEquals("Group disabled", result.reason)
    }

    @Test
    fun allSupersededReportsSuperseded() {
        val result = AlarmSyncApplier.aggregateBundleResults(
            listOf(AlarmScheduler.ScheduleResult("superseded", reason = "Newer local version exists"))
        )
        assertEquals("superseded", result.status)
    }
}
