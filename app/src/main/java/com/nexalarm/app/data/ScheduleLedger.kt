package com.nexalarm.app.data

import android.content.Context
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FolderScheduleController
import org.json.JSONObject

/** Durable evidence of actual scheduler calls; never infer success from an enabled flag. */
class ScheduleLedger(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val prefs = appContext.getSharedPreferences("alarm_schedule_ledger", Context.MODE_PRIVATE)
    private val settings = SettingsManager(appContext)

    fun record(
        alarm: AlarmEntity,
        result: AlarmScheduler.ScheduleResult,
        effectiveVersion: Long = alarm.updatedAt,
        isSnooze: Boolean = false,
    ) {
        val entry = ScheduleSyncPolicy.buildLedgerEntry(
            clientId = alarm.clientId,
            effectiveVersion = effectiveVersion,
            result = result,
            timezoneId = FolderScheduleController.resolveTimeZoneId(settings),
            reportedAt = System.currentTimeMillis(),
            isSnooze = isSnooze,
        )
        check(prefs.edit().putString(alarm.clientId, entry.toString()).commit())
    }

    fun latest(alarm: AlarmEntity): JSONObject? = prefs.getString(alarm.clientId, null)?.let {
        runCatching { JSONObject(it) }.getOrNull()
    }

    fun snapshot(alarm: AlarmEntity): ScheduleSyncPolicy.LedgerSnapshot? =
        ScheduleSyncPolicy.parseSnapshot(latest(alarm))

    fun current(alarm: AlarmEntity, effectiveVersion: Long = alarm.updatedAt): JSONObject? =
        latest(alarm)?.takeIf { entry -> entry.optLong("version") == effectiveVersion }

    fun report(alarm: AlarmEntity, effectiveVersion: Long = alarm.updatedAt): JSONObject {
        val existing = current(alarm, effectiveVersion)
        if (existing != null) return ScheduleSyncPolicy.toWireReport(existing)
        return JSONObject()
            .put("client_id", alarm.clientId).put("version", effectiveVersion).put("status", "unknown")
            .put("trigger_at", JSONObject.NULL).put("timezone", FolderScheduleController.resolveTimeZoneId(settings))
            .put("reported_at", System.currentTimeMillis())
    }
}
