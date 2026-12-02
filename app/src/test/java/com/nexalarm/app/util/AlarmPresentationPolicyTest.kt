package com.nexalarm.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPresentationPolicyTest {

    @Test
    fun autoLaunchesFullScreenWhenScreenIsNonInteractiveAndUnlocked() {
        assertTrue(
            AlarmPresentationPolicy.shouldAutoLaunchFullScreen(
                isInteractive = false,
                isKeyguardLocked = false,
            )
        )
    }

    @Test
    fun autoLaunchesFullScreenWhenScreenIsNonInteractiveAndLocked() {
        assertTrue(
            AlarmPresentationPolicy.shouldAutoLaunchFullScreen(
                isInteractive = false,
                isKeyguardLocked = true,
            )
        )
    }

    @Test
    fun autoLaunchesFullScreenWhenScreenIsInteractiveAndKeyguardLocked() {
        assertTrue(
            AlarmPresentationPolicy.shouldAutoLaunchFullScreen(
                isInteractive = true,
                isKeyguardLocked = true,
            )
        )
    }

    @Test
    fun showsNotificationInsteadOfFullScreenWhenScreenIsInteractiveAndUnlocked() {
        assertFalse(
            AlarmPresentationPolicy.shouldAutoLaunchFullScreen(
                isInteractive = true,
                isKeyguardLocked = false,
                canShowHeadsUpNotification = true,
                isAppVisible = false,
            )
        )
    }

    @Test
    fun fallsBackToFullScreenWhenUnlockedButHeadsUpNotificationCannotShow() {
        assertTrue(
            AlarmPresentationPolicy.shouldAutoLaunchFullScreen(
                isInteractive = true,
                isKeyguardLocked = false,
                canShowHeadsUpNotification = false,
                isAppVisible = false,
            )
        )
    }

    @Test
    fun autoLaunchesFullScreenWhenAppIsVisibleInForeground() {
        assertTrue(
            AlarmPresentationPolicy.shouldAutoLaunchFullScreen(
                isInteractive = true,
                isKeyguardLocked = false,
                canShowHeadsUpNotification = true,
                isAppVisible = true,
            )
        )
    }

    @Test
    fun meetingModeSilencesBothRingtoneAndVibration() {
        val normalAlarmPlan = AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = false,
            meetingModeActive = true,
            ringtoneUri = "",
        )
        assertFalse(normalAlarmPlan.shouldPlayRingtone)
        assertFalse(normalAlarmPlan.shouldVibrate)

        val vibrateOnlyPlan = AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = true,
            meetingModeActive = true,
            ringtoneUri = "",
        )
        assertFalse(vibrateOnlyPlan.shouldPlayRingtone)
        assertFalse(vibrateOnlyPlan.shouldVibrate)
    }

    @Test
    fun nonMeetingModeRespectsVibrateOnlyAndSilentRingtone() {
        val normalPlan = AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = false,
            meetingModeActive = false,
            ringtoneUri = "",
        )
        assertTrue(normalPlan.shouldPlayRingtone)
        assertTrue(normalPlan.shouldVibrate)

        val vibrateOnlyPlan = AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = true,
            meetingModeActive = false,
            ringtoneUri = "",
        )
        assertFalse(vibrateOnlyPlan.shouldPlayRingtone)
        assertTrue(vibrateOnlyPlan.shouldVibrate)

        val silentRingtonePlan = AlarmPresentationPolicy.resolveAudioHapticPlan(
            vibrateOnly = false,
            meetingModeActive = false,
            ringtoneUri = "__silent__",
        )
        assertFalse(silentRingtonePlan.shouldPlayRingtone)
        assertTrue(silentRingtonePlan.shouldVibrate)
    }

    @Test
    fun detectsWhetherAnyDismissSurfaceIsVisible() {
        assertTrue(
            AlarmPresentationPolicy.hasDismissSurface(
                hasActiveNotification = true,
                isRingingActivityVisible = false,
                isAppVisible = false,
            )
        )
        assertTrue(
            AlarmPresentationPolicy.hasDismissSurface(
                hasActiveNotification = false,
                isRingingActivityVisible = true,
                isAppVisible = false,
            )
        )
        assertTrue(
            AlarmPresentationPolicy.hasDismissSurface(
                hasActiveNotification = false,
                isRingingActivityVisible = false,
                isAppVisible = true,
            )
        )
        assertFalse(
            AlarmPresentationPolicy.hasDismissSurface(
                hasActiveNotification = false,
                isRingingActivityVisible = false,
                isAppVisible = false,
            )
        )
    }

    @Test
    fun interceptsBackGestureOnlyWhenKeyguardIsLocked() {
        assertTrue(AlarmPresentationPolicy.shouldInterceptBackOnRingingScreen(isKeyguardLocked = true))
        assertFalse(AlarmPresentationPolicy.shouldInterceptBackOnRingingScreen(isKeyguardLocked = false))
    }

    @Test
    fun dismissesOnNotificationSwipeOnlyWhenMatchingActiveRingingAlarm() {
        assertTrue(
            AlarmPresentationPolicy.shouldDismissOnNotificationSwipe(
                activeRingingAlarmId = 42L,
                swipedAlarmId = 42L,
            )
        )
        assertFalse(
            AlarmPresentationPolicy.shouldDismissOnNotificationSwipe(
                activeRingingAlarmId = null,
                swipedAlarmId = 42L,
            )
        )
        assertFalse(
            AlarmPresentationPolicy.shouldDismissOnNotificationSwipe(
                activeRingingAlarmId = 99L,
                swipedAlarmId = 42L,
            )
        )
        assertFalse(
            AlarmPresentationPolicy.shouldDismissOnNotificationSwipe(
                activeRingingAlarmId = -1L,
                swipedAlarmId = -1L,
            )
        )
    }

    @Test
    fun resolvesTimeWhenNeitherTitleNorScheduleGroupIsSet() {
        assertNull(AlarmPresentationPolicy.resolveCustomTitleOrGroup(alarmTitle = "", folderName = null))
        assertEquals(
            "18:05",
            AlarmPresentationPolicy.resolveRingingDisplayLabel(
                alarmTitle = "   ",
                folderName = null,
                timeText = "18:05",
            )
        )
    }

    @Test
    fun resolvesTitleOrScheduleGroupNameWhenPresent() {
        assertEquals(
            "吃藥",
            AlarmPresentationPolicy.resolveRingingDisplayLabel(
                alarmTitle = "吃藥",
                folderName = null,
                timeText = "18:05",
            )
        )
        assertEquals(
            "早班",
            AlarmPresentationPolicy.resolveRingingDisplayLabel(
                alarmTitle = "",
                folderName = "早班",
                timeText = "18:05",
            )
        )
        assertEquals(
            "打卡 (早班)",
            AlarmPresentationPolicy.resolveRingingDisplayLabel(
                alarmTitle = "打卡",
                folderName = "早班",
                timeText = "18:05",
            )
        )
        assertEquals(
            "早班",
            AlarmPresentationPolicy.resolveRingingDisplayLabel(
                alarmTitle = "早班",
                folderName = "早班",
                timeText = "18:05",
            )
        )
    }

    @Test
    fun returnsSnoozeAndDismissActionsWhenSnoozeIsEnabled() {
        assertEquals(
            listOf(AlarmNotificationAction.SNOOZE, AlarmNotificationAction.DISMISS),
            AlarmPresentationPolicy.notificationActions(snoozeEnabled = true),
        )
    }

    @Test
    fun returnsOnlyDismissActionWhenSnoozeIsDisabled() {
        assertEquals(
            listOf(AlarmNotificationAction.DISMISS),
            AlarmPresentationPolicy.notificationActions(snoozeEnabled = false),
        )
    }
}
