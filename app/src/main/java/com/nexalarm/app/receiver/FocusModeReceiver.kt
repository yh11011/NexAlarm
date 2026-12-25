package com.nexalarm.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nexalarm.app.util.FocusModeScheduler

/**
 * 專注模式自動排程切換接收器
 * 在排定的開始或結束時間點自動切換專注模式，並排程下一個切換時間點。
 */
class FocusModeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FocusModeScheduler.ACTION_FOCUS_MODE_TRANSITION) return
        val expectedTriggerMs = intent.getLongExtra(FocusModeScheduler.EXTRA_EXPECTED_TRIGGER_MS, 0L)
        val active = FocusModeScheduler.handleScheduledTransition(context, expectedTriggerMs)
        com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(context)
        Log.d("FocusModeReceiver", "Focus mode transition handled; expected=$expectedTriggerMs active=$active")
    }
}
