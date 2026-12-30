package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class AlarmCoalescingPolicyTest {

    private val taipei = ZoneId.of("Asia/Taipei")

    @Test
    fun restartsAudioWithIncomingParamsWhenAudibleAlarmCoalescesVibrateOnlyAlarm() {
        val vibrateOnlyA = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 1L,
            vibrateOnly = true,
            volume = 20,
            ringtoneUri = "",
        )
        val audibleB = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 2L,
            vibrateOnly = false,
            volume = 95,
            ringtoneUri = "content://media/internal/audio/media/42",
        )

        val decision = AlarmCoalescingPolicy.decideIncomingAlarm(
            isCurrentlyRinging = true,
            previousAlarm = vibrateOnlyA,
            incomingAlarm = audibleB,
            focusModeActive = false,
        )

        assertTrue(decision.isCoalescing)
        assertEquals(1L, decision.displacedAlarmId)
        assertTrue(decision.shouldStopPreviousAudio)
        assertTrue(decision.shouldRestartAudio)
        assertTrue(decision.nextAudioPlan.shouldPlayRingtone)
        assertTrue(decision.nextAudioPlan.shouldVibrate)
        assertEquals(95, decision.effectiveVolume)
        assertEquals("content://media/internal/audio/media/42", decision.effectiveRingtoneUri)
    }

    @Test
    fun restartsAudioWhenAudibleAlarmCoalescesSilentOrFocusSilencedAlarm() {
        val silentA = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 10L,
            vibrateOnly = false,
            volume = 80,
            ringtoneUri = "__silent__",
        )
        val audibleB = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 11L,
            vibrateOnly = false,
            volume = 120,
            ringtoneUri = "",
        )

        val decisionAfterFocusEnded = AlarmCoalescingPolicy.decideIncomingAlarm(
            isCurrentlyRinging = true,
            previousAlarm = silentA,
            incomingAlarm = audibleB,
            focusModeActive = false,
        )

        assertTrue(decisionAfterFocusEnded.isCoalescing)
        assertEquals(10L, decisionAfterFocusEnded.displacedAlarmId)
        assertTrue(decisionAfterFocusEnded.shouldStopPreviousAudio)
        assertTrue(decisionAfterFocusEnded.shouldRestartAudio)
        assertTrue(decisionAfterFocusEnded.nextAudioPlan.shouldPlayRingtone)
        assertTrue(decisionAfterFocusEnded.nextAudioPlan.shouldVibrate)
        assertEquals(100, decisionAfterFocusEnded.effectiveVolume)
        assertEquals("", decisionAfterFocusEnded.effectiveRingtoneUri)
    }

    @Test
    fun silencesIncomingAlarmWhenFocusModeIsActiveDuringCoalescing() {
        val audibleA = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 1L,
            vibrateOnly = false,
            volume = 80,
            ringtoneUri = "",
        )
        val audibleB = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 2L,
            vibrateOnly = false,
            volume = 90,
            ringtoneUri = "",
        )

        val decision = AlarmCoalescingPolicy.decideIncomingAlarm(
            isCurrentlyRinging = true,
            previousAlarm = audibleA,
            incomingAlarm = audibleB,
            focusModeActive = true,
        )

        assertTrue(decision.isCoalescing)
        assertEquals(1L, decision.displacedAlarmId)
        assertTrue(decision.shouldStopPreviousAudio)
        assertTrue(decision.shouldRestartAudio)
        assertFalse(decision.nextAudioPlan.shouldPlayRingtone)
        assertFalse(decision.nextAudioPlan.shouldVibrate)
    }

    @Test
    fun doesNotCoalesceWhenSameAlarmOrNotCurrentlyRinging() {
        val alarmA = AlarmCoalescingPolicy.AlarmAudioParams(
            alarmId = 5L,
            vibrateOnly = false,
            volume = 70,
            ringtoneUri = "",
        )

        val sameIdDecision = AlarmCoalescingPolicy.decideIncomingAlarm(
            isCurrentlyRinging = true,
            previousAlarm = alarmA,
            incomingAlarm = alarmA.copy(volume = 50),
            focusModeActive = false,
        )
        assertFalse(sameIdDecision.isCoalescing)
        assertNull(sameIdDecision.displacedAlarmId)
        assertTrue(sameIdDecision.shouldStopPreviousAudio)
        assertTrue(sameIdDecision.shouldRestartAudio)
        assertEquals(50, sameIdDecision.effectiveVolume)

        val freshStartDecision = AlarmCoalescingPolicy.decideIncomingAlarm(
            isCurrentlyRinging = false,
            previousAlarm = null,
            incomingAlarm = alarmA,
            focusModeActive = false,
        )
        assertFalse(freshStartDecision.isCoalescing)
        assertNull(freshStartDecision.displacedAlarmId)
    }

    @Test
    fun disablesDisplacedOneTimeAlarmWhenKeepAfterRingingIsTrue() {
        val alarm = AlarmEntity(
            id = 101L,
            hour = 7,
            minute = 0,
            isEnabled = true,
            isRecurring = false,
            keepAfterRinging = true,
            updatedAt = 1_000L,
        )

        val disposition = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = alarm,
            folderEnabled = true,
            folderUpdatedAt = 0L,
            nextScheduledDate = null,
            nowMs = 5_000L,
            hasAuthToken = false,
        )

        assertTrue(disposition is AlarmCoalescingPolicy.PostRingDisposition.DisableAndCancel)
        val disable = disposition as AlarmCoalescingPolicy.PostRingDisposition.DisableAndCancel
        assertFalse(disable.updatedAlarm.isEnabled)
        assertEquals(5_000L, disable.updatedAlarm.updatedAt)
        assertEquals(5_000L, disable.effectiveVersion)
        assertFalse(disable.syncFolders)
    }

    @Test
    fun deletesDisplacedOneTimeAlarmWhenKeepAfterRingingIsFalse() {
        val alarm = AlarmEntity(
            id = 102L,
            hour = 7,
            minute = 0,
            isEnabled = true,
            isRecurring = false,
            keepAfterRinging = false,
            updatedAt = 2_000L,
        )

        val loggedInDisposition = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = alarm,
            folderEnabled = true,
            folderUpdatedAt = 0L,
            nextScheduledDate = null,
            nowMs = 6_000L,
            hasAuthToken = true,
        )
        assertTrue(loggedInDisposition is AlarmCoalescingPolicy.PostRingDisposition.SoftDeleteAndCancel)
        val softDelete = loggedInDisposition as AlarmCoalescingPolicy.PostRingDisposition.SoftDeleteAndCancel
        assertFalse(softDelete.deletedAlarm.isEnabled)
        assertTrue(softDelete.deletedAlarm.isDeleted)
        assertEquals(6_000L, softDelete.deletedAlarm.updatedAt)
        assertEquals(6_000L, softDelete.effectiveVersion)

        val offlineDisposition = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = alarm,
            folderEnabled = true,
            folderUpdatedAt = 0L,
            nextScheduledDate = null,
            nowMs = 6_000L,
            hasAuthToken = false,
        )
        assertTrue(offlineDisposition is AlarmCoalescingPolicy.PostRingDisposition.HardDeleteAndCancel)
        val hardDelete = offlineDisposition as AlarmCoalescingPolicy.PostRingDisposition.HardDeleteAndCancel
        assertEquals(2_000L, hardDelete.effectiveVersion)
    }

    @Test
    fun advancesDisplacedMultiDateAlarmOrDisablesWhenDatesExhausted() {
        val multiDateAlarm = AlarmEntity(
            id = 201L,
            hour = 8,
            minute = 30,
            scheduledDate = "2026-12-30",
            scheduledDates = listOf("2026-12-30", "2027-01-02"),
            isEnabled = true,
            isRecurring = false,
            keepAfterRinging = true,
            updatedAt = 3_000L,
        )

        val duringFirstDate = LocalDate.of(2026, 12, 30)
            .atTime(8, 30)
            .atZone(taipei)
            .toInstant()
        val advance = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = multiDateAlarm,
            folderEnabled = true,
            folderUpdatedAt = 4_000L,
            now = duringFirstDate,
            zone = taipei,
            hasAuthToken = true,
        )
        assertTrue(advance is AlarmCoalescingPolicy.PostRingDisposition.AdvanceScheduledDate)
        val advanceAction = advance as AlarmCoalescingPolicy.PostRingDisposition.AdvanceScheduledDate
        assertEquals(LocalDate.of(2027, 1, 2), advanceAction.nextDate)
        assertEquals("2027-01-02", advanceAction.updatedAlarm.scheduledDate)
        assertEquals(listOf("2026-12-30", "2027-01-02"), advanceAction.updatedAlarm.scheduledDates)
        assertTrue(advanceAction.updatedAlarm.isEnabled)
        assertTrue(advanceAction.folderEnabled)
        assertEquals(4_000L, advanceAction.folderUpdatedAt)

        val afterLastDate = LocalDate.of(2027, 1, 2)
            .atTime(8, 30)
            .atZone(taipei)
            .toInstant()
        val completed = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = multiDateAlarm,
            folderEnabled = true,
            folderUpdatedAt = 4_000L,
            now = afterLastDate,
            zone = taipei,
            hasAuthToken = true,
        )
        assertTrue(completed is AlarmCoalescingPolicy.PostRingDisposition.DisableAndCancel)
        val disable = completed as AlarmCoalescingPolicy.PostRingDisposition.DisableAndCancel
        assertFalse(disable.updatedAlarm.isEnabled)
        assertTrue(disable.syncFolders)
    }

    @Test
    fun cancelsDisplacedAlarmInDisabledGroupWithEffectiveVersion() {
        val groupAlarm = AlarmEntity(
            id = 301L,
            hour = 9,
            minute = 0,
            isEnabled = true,
            isRecurring = true,
            repeatDays = listOf(1, 2, 3, 4, 5),
            folderId = 10L,
            updatedAt = 2_000L,
        )

        val disposition = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = groupAlarm,
            folderEnabled = false,
            folderUpdatedAt = 9_500L,
            nextScheduledDate = null,
            nowMs = 10_000L,
            hasAuthToken = true,
        )

        assertTrue(disposition is AlarmCoalescingPolicy.PostRingDisposition.CancelDisabledGroup)
        val cancel = disposition as AlarmCoalescingPolicy.PostRingDisposition.CancelDisabledGroup
        assertEquals(9_500L, cancel.effectiveVersion)
        assertEquals(AlarmCoalescingPolicy.REASON_GROUP_DISABLED, cancel.reason)
    }

    @Test
    fun reschedulesDisplacedRecurringAlarmInEnabledGroupWithFolderMetadata() {
        val groupAlarm = AlarmEntity(
            id = 401L,
            hour = 6,
            minute = 30,
            isEnabled = true,
            isRecurring = true,
            repeatDays = listOf(1, 3, 5),
            folderId = 12L,
            updatedAt = 2_000L,
        )

        val disposition = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = groupAlarm,
            folderEnabled = true,
            folderUpdatedAt = 8_800L,
            nextScheduledDate = null,
            nowMs = 9_000L,
            hasAuthToken = false,
        )

        assertTrue(disposition is AlarmCoalescingPolicy.PostRingDisposition.Reschedule)
        val reschedule = disposition as AlarmCoalescingPolicy.PostRingDisposition.Reschedule
        assertTrue(reschedule.alarmToSchedule.isEnabled)
        assertTrue(reschedule.folderEnabled)
        assertEquals(8_800L, reschedule.folderUpdatedAt)
    }

    @Test
    fun doesNotResurrectOneTimeAlarmInLegacySystemFolder() {
        val legacySingleAlarm = AlarmEntity(
            id = 501L,
            hour = 7,
            minute = 15,
            isEnabled = true,
            isRecurring = false,
            folderId = 1L,
            keepAfterRinging = true,
            updatedAt = 1_500L,
        )

        val disposition = AlarmCoalescingPolicy.decidePostRingDisposition(
            alarm = legacySingleAlarm,
            folderEnabled = true,
            folderUpdatedAt = 0L,
            isSystemFolder = true,
            now = Instant.ofEpochMilli(7_000L),
            zone = taipei,
            hasAuthToken = false,
        )

        assertTrue(disposition is AlarmCoalescingPolicy.PostRingDisposition.DisableAndCancel)
    }
}
